package com.example.falcontv.data.sync

import com.example.falcontv.data.model.AccountHelper
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JVM/Android (API 24+) end-to-end encryption & deterministic channel derivation
 * for Falcon TV cross-device sync (Email+Password or Pairing Code).
 */
object SyncCrypto {

    private const val PBKDF2_ITERATIONS = 15_000
    private const val KEY_LENGTH_BITS = 256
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
        return pbkdf2(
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
        return pbkdf2(
            secret = norm,
            salt = "falcon_tv_pair_key_v1:$norm"
        )
    }

    fun encodeKeyBase64(keyBytes: ByteArray): String = keyBytes.toByteString().base64()

    fun decodeKeyBase64(base64: String): ByteArray? {
        if (base64.isBlank()) return null
        val decoded = base64.trim().decodeBase64()?.toByteArray() ?: return null
        return if (decoded.size == 32) decoded else null
    }

    fun encrypt(plainText: String, keyBytes: ByteArray): Pair<String, String> {
        require(keyBytes.size == 32) { "AES-256 key must be 32 bytes" }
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
        require(keyBytes.size == 32) { "AES-256 key must be 32 bytes" }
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

    private fun pbkdf2(secret: String, salt: String): ByteArray {
        val spec = PBEKeySpec(
            secret.toCharArray(),
            salt.toByteArray(StandardCharsets.UTF_8),
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback for any rare JVM without PBKDF2WithHmacSHA256
            sha256Bytes("$salt:$secret")
        } finally {
            spec.clearPassword()
        }
    }

    private fun sha256Bytes(input: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(StandardCharsets.UTF_8))
    }

    private fun sha256Hex(input: String): String {
        return sha256Bytes(input).joinToString("") { "%02x".format(it) }
    }
}
