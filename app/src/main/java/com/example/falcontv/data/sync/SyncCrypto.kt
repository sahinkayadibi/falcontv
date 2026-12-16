package com.example.falcontv.data.sync

import com.example.falcontv.data.model.AccountHelper
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JVM/Android (API 24+ / Fire OS 5+) end-to-end encryption & deterministic channel derivation
 * for Falcon TV cross-device sync (Email+Password or Pairing Code).
 *
 * Uses a self-contained RFC 2898 PBKDF2-HMAC-SHA256 implementation built on [Mac] ("HmacSHA256",
 * available since Android API 1) instead of `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")`
 * which is missing on Android 7.x / Amazon Fire OS 6 (API 24-25). Produces bit-for-bit identical
 * 256-bit keys across every Android, Fire TV, and JVM version.
 */
object SyncCrypto {

    private const val PBKDF2_ITERATIONS = 15_000
    private const val KEY_LENGTH_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun deriveEmailChannelId(email: String, password: String): String {
        val normEmail = email.trim().lowercase(Locale.ROOT)
        val normPass = password.trim()
        return sha256Hex("falcon_tv_email_channel_v1:$normEmail:$normPass").take(40)
    }

    fun deriveEmailKey(email: String, password: String): ByteArray {
        val normEmail = email.trim().lowercase(Locale.ROOT)
        val normPass = password.trim()
        return pbkdf2HmacSha256(
            secret = normPass,
            salt = "falcon_tv_email_key_v1:$normEmail"
        )
    }

    fun derivePairingCodeChannelId(rawCode: String): String {
        val norm = AccountHelper.normalizePairingCode(rawCode)
        return sha256Hex("falcon_tv_pair_channel_v1:$norm").take(40)
    }

    fun derivePairingCodeKey(rawCode: String): ByteArray {
        val norm = AccountHelper.normalizePairingCode(rawCode)
        return pbkdf2HmacSha256(
            secret = norm,
            salt = "falcon_tv_pair_key_v1:$norm"
        )
    }

    fun encodeKeyBase64(keyBytes: ByteArray): String = keyBytes.toByteString().base64()

    fun decodeKeyBase64(base64: String): ByteArray? {
        if (base64.isBlank()) return null
        val decoded = base64.trim().decodeBase64()?.toByteArray() ?: return null
        return if (decoded.size == KEY_LENGTH_BYTES) decoded else null
    }

    fun encrypt(plainText: String, keyBytes: ByteArray): Pair<String, String> {
        require(keyBytes.size == KEY_LENGTH_BYTES) { "AES-256 key must be 32 bytes" }
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return iv.toByteString().base64() to cipherBytes.toByteString().base64()
    }

    fun decrypt(ivBase64: String, cipherTextBase64: String, keyBytes: ByteArray): String {
        require(keyBytes.size == KEY_LENGTH_BYTES) { "AES-256 key must be 32 bytes" }
        val iv = ivBase64.trim().decodeBase64()?.toByteArray()
            ?: throw IllegalArgumentException("Invalid IV encoding")
        val cipherBytes = cipherTextBase64.trim().decodeBase64()?.toByteArray()
            ?: throw IllegalArgumentException("Invalid ciphertext encoding")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    /**
     * RFC 2898 PBKDF2-HMAC-SHA256 using JCA [Mac] ("HmacSHA256"), guaranteed identical on API 24+,
     * Amazon Fire OS 6 (API 25), and Android 8+ (API 26+).
     */
    internal fun pbkdf2HmacSha256(
        secret: String,
        salt: String,
        iterations: Int = PBKDF2_ITERATIONS,
        dkLenBytes: Int = KEY_LENGTH_BYTES
    ): ByteArray {
        val passwordBytes = secret.toByteArray(StandardCharsets.UTF_8)
        val saltBytes = salt.toByteArray(StandardCharsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA256")
        // JCA SecretKeySpec forbids empty byte arrays; RFC 2104 pads empty keys to zero-filled block.
        val keyMaterial = if (passwordBytes.isEmpty()) ByteArray(1) else passwordBytes
        mac.init(SecretKeySpec(keyMaterial, "HmacSHA256"))

        val hLen = mac.macLength
        val blockCount = (dkLenBytes + hLen - 1) / hLen
        val derivedKey = ByteArray(blockCount * hLen)
        val saltPlusIndex = ByteArray(saltBytes.size + 4)
        System.arraycopy(saltBytes, 0, saltPlusIndex, 0, saltBytes.size)

        for (block in 1..blockCount) {
            saltPlusIndex[saltBytes.size] = (block ushr 24).toByte()
            saltPlusIndex[saltBytes.size + 1] = (block ushr 16).toByte()
            saltPlusIndex[saltBytes.size + 2] = (block ushr 8).toByte()
            saltPlusIndex[saltBytes.size + 3] = block.toByte()

            var u = mac.doFinal(saltPlusIndex)
            val t = u.copyOf()
            repeat(iterations - 1) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(t, 0, derivedKey, (block - 1) * hLen, hLen)
        }
        return if (derivedKey.size == dkLenBytes) derivedKey else derivedKey.copyOf(dkLenBytes)
    }

    private fun sha256Bytes(input: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(StandardCharsets.UTF_8))
    }

    private fun sha256Hex(input: String): String {
        return sha256Bytes(input).joinToString("") { "%02x".format(it) }
    }
}
