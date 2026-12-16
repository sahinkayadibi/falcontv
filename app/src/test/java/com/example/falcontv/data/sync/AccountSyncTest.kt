package com.example.falcontv.data.sync

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.WatchProgress
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountSyncTest {

    private val gson = Gson()

    @Test
    fun syncCrypto_emailAndPairingDerivationAreDeterministic() {
        val ch1 = SyncCrypto.deriveEmailChannelId("Test@Example.com", "secret123")
        val ch2 = SyncCrypto.deriveEmailChannelId("  test@example.com ", "secret123")
        val chWrong = SyncCrypto.deriveEmailChannelId("test@example.com", "otherPass")
        assertEquals(ch1, ch2)
        assertNotEquals(ch1, chWrong)

        val pair1 = SyncCrypto.derivePairingCodeChannelId("abc-123")
        val pair2 = SyncCrypto.derivePairingCodeChannelId("ABC123")
        assertEquals(pair1, pair2)

        val key = SyncCrypto.deriveEmailKey("test@example.com", "secret123")
        val encoded = SyncCrypto.encodeKeyBase64(key)
        val decoded = SyncCrypto.decodeKeyBase64(encoded)
        assertNotNull(decoded)
        assertTrue(key.contentEquals(decoded!!))
    }

    @Test
    fun syncCrypto_pureKotlinPbkdf2MatchesAndroidApi26JcaByteForByte() {
        val cases = listOf(
            "secret123" to "falcon_tv_email_key_v1:test@example.com",
            "Şifre!2026_ğüöçİ" to "falcon_tv_email_key_v1:sahin@example.com",
            "FLC742" to "falcon_tv_pair_key_v1:FLC742"
        )
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        for ((secret, salt) in cases) {
            val expected = factory.generateSecret(
                javax.crypto.spec.PBEKeySpec(
                    secret.toCharArray(),
                    salt.toByteArray(java.nio.charset.StandardCharsets.UTF_8),
                    15_000,
                    256
                )
            ).encoded
            val actual = SyncCrypto.pbkdf2HmacSha256(secret, salt)
            assertTrue(
                "Pure-Kotlin PBKDF2 must match JCA PBKDF2WithHmacSHA256 byte-for-byte for '$secret'",
                expected.contentEquals(actual)
            )
        }
    }

    @Test
    fun accountHelper_normalizesPairingCodesWithSpacesAndTurkishI() {
        assertEquals("FLC742", com.example.falcontv.data.model.AccountHelper.normalizePairingCode(" flc - 742 "))
        assertEquals("ABC12I", com.example.falcontv.data.model.AccountHelper.normalizePairingCode("abc-12İ"))
        assertTrue(com.example.falcontv.data.model.AccountHelper.isValidPairingCode(" FLC 742 "))
    }

    @Test
    fun syncCrypto_aesGcmRoundTripAndWrongKeyRejection() {
        val key = SyncCrypto.derivePairingCodeKey("FAL-92K")
        val wrongKey = SyncCrypto.derivePairingCodeKey("ZZZ-999")
        val original = """{"title":"Gassal • İzlemeye Devam Et","count":42}"""

        val (iv, cipher) = SyncCrypto.encrypt(original, key)
        val decrypted = SyncCrypto.decrypt(iv, cipher, key)
        assertEquals(original, decrypted)

        val wrongResult = runCatching { SyncCrypto.decrypt(iv, cipher, wrongKey) }
        assertTrue("Decryption with wrong key must fail", wrongResult.isFailure)
    }

    @Test
    fun syncMerger_mergesFavoritesSavedWatchProgressAndCustomSites() {
        val gassal = ContentItem(
            title = "Gassal",
            posterUrl = "https://img.example/gassal.jpg",
            detailUrl = "tmdb://tv/279540",
            category = "Dizi",
            year = "2024"
        )
        val kurtlar = ContentItem(
            title = "Kurtlar Vadisi",
            posterUrl = "https://img.example/kv.jpg",
            detailUrl = "tmdb://tv/12345",
            category = "Dizi",
            year = "2003"
        )
        val removedShow = ContentItem(
            title = "Silinen Dizi",
            detailUrl = "tmdb://tv/99999"
        )

        val phoneProgress = WatchProgress(
            episodeKey = "tmdb://tv/279540?season=1&episode=2",
            contentKey = "tmdb://tv/279540",
            title = "Gassal",
            episodeCode = "S1E2",
            episodeUrl = "tmdb://tv/279540?season=1&episode=2",
            contentDetailUrl = "tmdb://tv/279540",
            posterUrl = "https://img.example/gassal.jpg",
            positionMs = 1_200_000L,
            durationMs = 2_400_000L,
            lastWatchedAt = 5_000L
        )
        val olderFirestickProgress = phoneProgress.copy(
            positionMs = 300_000L,
            lastWatchedAt = 2_000L
        )

        val dizipal = SiteProvider(
            name = "DizipalOrjinal",
            mainUrl = "https://dizipalorjinal31.com",
            isCustom = true
        )

        val phoneSnapshot = SyncSnapshot(
            deviceId = "dev_phone",
            deviceName = "Samsung S24",
            deviceType = "Android",
            updatedAt = 5_000L,
            favorites = listOf(gassal),
            favoriteAddedAt = mapOf("tmdb://tv/279540" to 4_000L),
            favoriteDeletedAt = mapOf("tmdb://tv/99999" to 4_500L),
            savedItems = listOf(gassal),
            savedAddedAt = mapOf("tmdb://tv/279540" to 4_000L),
            watchProgress = listOf(phoneProgress),
            customSiteProviders = listOf(dizipal),
            pairedDevices = listOf(
                PairedDevice(id = "dev_phone", name = "Samsung S24", deviceType = "Android", isCurrentDevice = true)
            )
        )

        val firestickSnapshot = SyncSnapshot(
            deviceId = "dev_firestick",
            deviceName = "Amazon AFTMM",
            deviceType = "Fire TV",
            updatedAt = 3_000L,
            favorites = listOf(kurtlar, removedShow),
            favoriteAddedAt = mapOf("tmdb://tv/12345" to 3_000L, "tmdb://tv/99999" to 2_000L),
            savedItems = listOf(kurtlar),
            savedAddedAt = mapOf("tmdb://tv/12345" to 3_000L),
            watchProgress = listOf(olderFirestickProgress),
            pairedDevices = listOf(
                PairedDevice(id = "dev_firestick", name = "Amazon AFTMM", deviceType = "Fire TV", isCurrentDevice = true)
            )
        )

        val mergedOnFirestick = SyncMerger.merge(
            local = firestickSnapshot,
            remote = phoneSnapshot,
            localDeviceId = "dev_firestick"
        )

        // Favorites: Gassal + Kurtlar Vadisi, while Silinen Dizi stays deleted (4500 > 2000)
        assertEquals(listOf("Gassal", "Kurtlar Vadisi"), mergedOnFirestick.favorites.map { it.title })
        assertEquals(listOf("Gassal", "Kurtlar Vadisi"), mergedOnFirestick.savedItems.map { it.title })
        // Watch progress: Phone's newer 1_200_000ms wins over Firestick's older 300_000ms
        assertEquals(1, mergedOnFirestick.watchProgress.size)
        assertEquals(1_200_000L, mergedOnFirestick.watchProgress.first().positionMs)
        // Custom site from phone is present on Firestick
        assertEquals(1, mergedOnFirestick.customSiteProviders.size)
        assertEquals("https://dizipalorjinal31.com", mergedOnFirestick.customSiteProviders.first().mainUrl)
        // Paired devices preserve local Fire TV as current device
        assertEquals(2, mergedOnFirestick.pairedDevices.size)
        assertTrue(mergedOnFirestick.pairedDevices.first { it.id == "dev_firestick" }.isCurrentDevice)
        assertFalse(mergedOnFirestick.pairedDevices.first { it.id == "dev_phone" }.isCurrentDevice)
    }

    @Test
    fun cloudSyncClient_buildsFirebaseRestEndpointsCorrectly() {
        val client = CloudSyncClient()
        assertEquals(
            CloudSyncClient.DEFAULT_CLOUD_SYNC_URL,
            client.resolveEffectiveCloudBaseUrl("")
        )
        assertEquals(
            "https://falcontv-e53b1-default-rtdb.europe-west1.firebasedatabase.app/falcontv_sync_v1/abc123.json",
            client.buildChannelEndpointUrl(
                client.resolveEffectiveCloudBaseUrl(""),
                "abc123"
            )
        )
        assertEquals(
            "https://my-app-default-rtdb.europe-west1.firebasedatabase.app/falcontv_sync_v1/abc123.json",
            client.buildChannelEndpointUrl(
                "https://my-app-default-rtdb.europe-west1.firebasedatabase.app/",
                "abc123"
            )
        )
        assertEquals(
            "https://my-app.firebaseio.com/falcontv_sync_v1/abc123.json?auth=tok99",
            client.buildChannelEndpointUrl(
                "my-app.firebaseio.com/?auth=tok99",
                "abc123"
            )
        )
    }

    @Test
    fun lanSyncTransport_twoWayEncryptedLoopbackExchangeBetweenPhoneAndFirestick() = runBlocking {
        val pairingCode = "FLC-742"
        val channelId = SyncCrypto.derivePairingCodeChannelId(pairingCode)
        val secretKey = SyncCrypto.derivePairingCodeKey(pairingCode)

        val phoneFavorite = ContentItem(
            title = "Gassal",
            detailUrl = "tmdb://tv/279540",
            category = "Dizi"
        )
        val firestickSaved = ContentItem(
            title = "Breaking Bad",
            detailUrl = "tmdb://tv/1396",
            category = "Dizi"
        )

        var phoneSnapshot = SyncSnapshot(
            deviceId = "dev_phone_1",
            deviceName = "Samsung Phone",
            deviceType = "Android",
            updatedAt = 10_000L,
            favorites = listOf(phoneFavorite),
            favoriteAddedAt = mapOf("tmdb://tv/279540" to 10_000L)
        )

        val phoneServer = LanSyncTransport(
            localDeviceId = "dev_phone_1",
            localDeviceName = "Samsung Phone",
            localDeviceType = "Android",
            activeChannelIdsProvider = { setOf(channelId) },
            onIncomingEnvelope = { incoming, _ ->
                if (incoming.channelId != channelId) return@LanSyncTransport null
                val plain = runCatching {
                    SyncCrypto.decrypt(incoming.ivBase64, incoming.cipherTextBase64, secretKey)
                }.getOrNull() ?: return@LanSyncTransport null
                val remoteSnap = gson.fromJson(plain, SyncSnapshot::class.java)
                phoneSnapshot = SyncMerger.merge(phoneSnapshot, remoteSnap, "dev_phone_1")
                val (iv, ct) = SyncCrypto.encrypt(gson.toJson(phoneSnapshot), secretKey)
                SyncEncryptedEnvelope(
                    channelId = channelId,
                    senderDeviceId = "dev_phone_1",
                    senderDeviceName = "Samsung Phone",
                    senderDeviceType = "Android",
                    senderPort = 0,
                    ivBase64 = iv,
                    cipherTextBase64 = ct
                )
            },
            preferredTcpPort = 0,
            discoveryUdpPort = 45971
        )

        val firestickClient = LanSyncTransport(
            localDeviceId = "dev_firestick_1",
            localDeviceName = "Amazon Firestick",
            localDeviceType = "Fire TV",
            activeChannelIdsProvider = { emptySet() },
            onIncomingEnvelope = { _, _ -> null },
            preferredTcpPort = 0,
            discoveryUdpPort = 45972
        )

        try {
            phoneServer.start()
            val port = phoneServer.listeningTcpPort
            assertTrue("Server should bind a valid TCP port", port > 0)

            val firestickSnapshot = SyncSnapshot(
                deviceId = "dev_firestick_1",
                deviceName = "Amazon Firestick",
                deviceType = "Fire TV",
                updatedAt = 11_000L,
                savedItems = listOf(firestickSaved),
                savedAddedAt = mapOf("tmdb://tv/1396" to 11_000L)
            )
            val (iv, ct) = SyncCrypto.encrypt(gson.toJson(firestickSnapshot), secretKey)
            val outgoing = SyncEncryptedEnvelope(
                channelId = channelId,
                senderDeviceId = "dev_firestick_1",
                senderDeviceName = "Amazon Firestick",
                senderDeviceType = "Fire TV",
                ivBase64 = iv,
                cipherTextBase64 = ct
            )

            // 1. Valid key exchange succeeds and merges both sides
            val res = firestickClient.exchangeWithPeer("127.0.0.1", port, outgoing)
            assertTrue("Expected LAN sync exchange to succeed: ${res.exceptionOrNull()}", res.isSuccess)

            val replyEnvelope = res.getOrThrow()
            val mergedJson = SyncCrypto.decrypt(replyEnvelope.ivBase64, replyEnvelope.cipherTextBase64, secretKey)
            val mergedOnFirestick = gson.fromJson(mergedJson, SyncSnapshot::class.java)

            assertEquals(listOf("Gassal"), mergedOnFirestick.favorites.map { it.title })
            assertEquals(listOf("Breaking Bad"), mergedOnFirestick.savedItems.map { it.title })
            assertEquals(listOf("Breaking Bad"), phoneSnapshot.savedItems.map { it.title })

            // 2. Wrong pairing code is rejected with failure (401)
            val wrongOutgoing = outgoing.copy(channelId = SyncCrypto.derivePairingCodeChannelId("WRG-999"))
            val wrongRes = firestickClient.exchangeWithPeer("127.0.0.1", port, wrongOutgoing)
            assertTrue("Wrong channel must be rejected", wrongRes.isFailure)

            // 3. Direct TCP /health probe detects matching vs mismatched channel cleanly
            val matchedHealth = firestickClient.probePeerHealth("127.0.0.1", port, channelId)
            assertNotNull("Expected /health probe to discover phone server", matchedHealth)
            assertTrue("Expected /health probe to report matching channel", matchedHealth!!.matchesChannel)
            assertEquals("Samsung Phone", matchedHealth.deviceName)

            val wrongHealth = firestickClient.probePeerHealth(
                "127.0.0.1",
                port,
                SyncCrypto.derivePairingCodeChannelId("WRG-999")
            )
            assertNotNull("Expected /health probe to still discover Falcon TV device on mismatched channel", wrongHealth)
            assertFalse("Expected /health probe to flag mismatched channel", wrongHealth!!.matchesChannel)
        } finally {
            phoneServer.stop()
            firestickClient.stop()
        }
    }

    @Test
    fun syncMerger_mergesAndDeletesUserM3uPlaylistsAcrossDevices() {
        val phoneList = com.example.falcontv.data.model.UserM3uPlaylist(
            id = "m3u_phone_1",
            name = "Ev IPTV",
            sourceUrl = "https://example.com/ev.m3u8",
            channelCount = 24,
            addedAt = 5_000L,
            lastUpdatedAt = 5_000L
        )
        val deletedList = com.example.falcontv.data.model.UserM3uPlaylist(
            id = "m3u_old_2",
            name = "Eski Liste",
            sourceUrl = "https://example.com/old.m3u",
            channelCount = 10,
            addedAt = 2_000L,
            lastUpdatedAt = 2_000L
        )
        val phoneSnap = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 6_000L,
            userM3uPlaylists = listOf(phoneList),
            userM3uPlaylistsDeletedAt = mapOf("m3u_old_2" to 5_500L)
        )
        val firestickSnap = SyncSnapshot(
            deviceId = "dev_fire",
            updatedAt = 3_000L,
            userM3uPlaylists = listOf(deletedList)
        )

        val merged = SyncMerger.merge(local = firestickSnap, remote = phoneSnap, localDeviceId = "dev_fire")
        assertEquals(listOf("Ev IPTV"), merged.userM3uPlaylists.map { it.name })
        assertEquals("https://example.com/ev.m3u8", merged.userM3uPlaylists.first().sourceUrl)
    }
}
