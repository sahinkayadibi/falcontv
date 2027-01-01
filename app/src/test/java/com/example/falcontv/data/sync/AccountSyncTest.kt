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
        assertTrue(merged.userM3uPlaylists.first().enabled)
    }

    @Test
    fun syncMerger_mergesSavedRepositoriesAndFiltersDeviceLocalFiles() {
        val xtreamUrl = "http://iptv.example.com:8080/get.php?username=demo&password=123&type=m3u_plus&output=ts"
        val m3uRepo = com.example.falcontv.data.model.SavedRepo(
            id = "repo_xtream_1",
            title = "Xtream IPTV",
            url = xtreamUrl
        )
        val localOnlyFileRepo = com.example.falcontv.data.model.SavedRepo(
            id = "repo_file_1",
            title = "Yerel M3U",
            url = "file:///data/user/0/com.example.falcontv/files/local_m3u_1.m3u"
        )
        val deletedRepo = com.example.falcontv.data.model.SavedRepo(
            id = "repo_old_1",
            title = "Silinen Depo",
            url = "https://example.com/old_list.m3u"
        )

        val phoneSnap = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 9_000L,
            savedRepositories = listOf(m3uRepo, localOnlyFileRepo),
            savedRepositoriesAddedAt = mapOf(SyncMerger.canonicalSavedRepoKey(xtreamUrl) to 8_500L),
            savedRepositoriesDeletedAt = mapOf("https://example.com/old_list.m3u" to 8_000L),
            activeRepositoryUrl = xtreamUrl
        )
        val tvSnap = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 4_000L,
            savedRepositories = listOf(deletedRepo),
            savedRepositoriesAddedAt = mapOf("https://example.com/old_list.m3u" to 3_500L),
            activeRepositoryUrl = "https://example.com/old_list.m3u"
        )

        val mergedOnTv = SyncMerger.merge(local = tvSnap, remote = phoneSnap, localDeviceId = "dev_tv")
        assertEquals(listOf("Xtream IPTV"), mergedOnTv.savedRepositories.map { it.title })
        assertEquals(xtreamUrl, mergedOnTv.activeRepositoryUrl)
        assertTrue(com.example.falcontv.data.parser.M3uPlaylistParser.isLikelyM3uUrl(xtreamUrl))
        assertEquals(
            xtreamUrl,
            com.example.falcontv.data.scraper.SiteDomainHelper.normalizeSiteUrl(xtreamUrl)
        )
    }

    @Test
    fun compactM3uSerialization_preservesLocalFileChannelsAndHeadersAcrossDeviceSync() {
        val localChannels = listOf(
            com.example.falcontv.data.model.LiveTvChannel(
                id = "ch_1",
                name = "TRT 1 HD",
                category = "Ulusal",
                logoUrl = "https://img.example/trt1.png",
                streamUrl = "https://live.example/trt1/master.m3u8",
                userAgent = "FalconPlayer/1.0",
                referer = "https://trt.net.tr/",
                playlistId = "pl_local_1",
                playlistName = "Telefon Dosya Listem"
            ),
            com.example.falcontv.data.model.LiveTvChannel(
                id = "ch_2",
                name = "Spor Kanalı",
                category = "Spor",
                logoUrl = "",
                streamUrl = "https://live.example/spor/index.m3u8",
                headers = mapOf("X-Token" to "abc123"),
                playlistId = "pl_local_1",
                playlistName = "Telefon Dosya Listem"
            )
        )

        val compactPayload = com.example.falcontv.data.parser.M3uPlaylistParser.serializeCompactM3u(localChannels)
        assertTrue(compactPayload.startsWith("#EXTM3U\n"))

        val phoneLocalPlaylist = com.example.falcontv.data.model.UserM3uPlaylist(
            id = "pl_local_1",
            name = "Telefon Dosya Listem",
            sourceUrl = "",
            rawContent = compactPayload,
            channelCount = localChannels.size,
            enabled = true,
            addedAt = 7_000L,
            lastUpdatedAt = 7_000L
        )

        val mergedOnFirestick = SyncMerger.merge(
            local = SyncSnapshot(deviceId = "dev_fire", updatedAt = 1_000L),
            remote = SyncSnapshot(
                deviceId = "dev_phone",
                updatedAt = 7_000L,
                userM3uPlaylists = listOf(phoneLocalPlaylist)
            ),
            localDeviceId = "dev_fire"
        )

        assertEquals(1, mergedOnFirestick.userM3uPlaylists.size)
        val syncedPlaylist = mergedOnFirestick.userM3uPlaylists.first()
        assertTrue(syncedPlaylist.enabled)
        assertTrue(syncedPlaylist.rawContent.isNotBlank())

        val restoredChannels = com.example.falcontv.data.parser.M3uPlaylistParser.parse(
            rawText = syncedPlaylist.rawContent,
            playlistId = syncedPlaylist.id,
            playlistName = syncedPlaylist.name
        )
        assertEquals(2, restoredChannels.size)
        assertEquals("TRT 1 HD", restoredChannels[0].name)
        assertEquals("Ulusal", restoredChannels[0].category)
        assertEquals("https://img.example/trt1.png", restoredChannels[0].logoUrl)
        assertEquals("https://live.example/trt1/master.m3u8", restoredChannels[0].streamUrl)
        assertEquals("FalconPlayer/1.0", restoredChannels[0].userAgent)
        assertEquals("https://trt.net.tr/", restoredChannels[0].referer)
        assertEquals("abc123", restoredChannels[1].headers["X-Token"])
    }

    @Test
    fun orderLiveTvChannelsFavoritesFirst_preservesLiveTvOrderWithFavoritesAtTop() {
        val ch1 = com.example.falcontv.data.model.LiveTvChannel(
            id = "c1",
            name = "Kanal 1",
            category = "Ulusal",
            logoUrl = "",
            streamUrl = "https://live.example/c1.m3u8"
        )
        val ch2 = com.example.falcontv.data.model.LiveTvChannel(
            id = "c2",
            name = "Favori Spor",
            category = "Spor",
            logoUrl = "",
            streamUrl = "https://live.example/c2.m3u8"
        )
        val ch3 = com.example.falcontv.data.model.LiveTvChannel(
            id = "c3",
            name = "Favori Haber",
            category = "Haber",
            logoUrl = "",
            streamUrl = "https://live.example/c3.m3u8"
        )

        // Simulate Live TV list where custom/favorite order placed ch3 then ch2 inside their categories
        val liveTvOrdered = com.example.falcontv.data.model.DiscoveryCatalogs.applyLiveTvChannelOrder(
            channels = listOf(ch1, ch2, ch3),
            categoryOrderMap = emptyMap(),
            favoriteOrderedKeys = listOf(
                com.example.falcontv.data.model.DiscoveryCatalogs.liveTvFavoriteKey(ch3.streamUrl),
                com.example.falcontv.data.model.DiscoveryCatalogs.liveTvFavoriteKey(ch2.streamUrl)
            )
        )
        val favSet = setOf(
            com.example.falcontv.data.model.DiscoveryCatalogs.liveTvFavoriteKey(ch2.streamUrl),
            com.example.falcontv.data.model.DiscoveryCatalogs.liveTvFavoriteKey(ch3.streamUrl)
        )
        val showcaseOrdered = com.example.falcontv.data.model.DiscoveryCatalogs.orderLiveTvChannelsFavoritesFirst(
            channels = liveTvOrdered,
            favoriteKeySet = favSet
        )
        assertEquals(listOf("c3", "c2", "c1"), showcaseOrdered.map { it.id })
    }

    @Test
    fun pairingSnapshot_carriesInitiatorSharedChannelHandoffAcrossEncryptedEnvelope() {
        val emailChannel = SyncCrypto.deriveEmailChannelId("user@example.com", "pass1234")
        val emailKeyB64 = SyncCrypto.encodeKeyBase64(SyncCrypto.deriveEmailKey("user@example.com", "pass1234"))
        val fireTvCode = "FTV-842"
        val pairKey = SyncCrypto.derivePairingCodeKey(fireTvCode)

        val initiatorSnap = SyncSnapshot(
            deviceId = "phone_1",
            deviceName = "Telefon",
            updatedAt = 12_000L,
            sharedAccountEmail = "user@example.com",
            sharedAccountDisplayName = "Şahin",
            sharedChannelId = emailChannel,
            sharedSecretKeyBase64 = emailKeyB64
        )
        val (iv, cipher) = SyncCrypto.encrypt(gson.toJson(initiatorSnap), pairKey)
        val decrypted = gson.fromJson(SyncCrypto.decrypt(iv, cipher, pairKey), SyncSnapshot::class.java)

        assertEquals(emailChannel, decrypted.sharedChannelId)
        assertEquals(emailKeyB64, decrypted.sharedSecretKeyBase64)
        assertEquals("user@example.com", decrypted.sharedAccountEmail)
        assertNotNull(SyncCrypto.decodeKeyBase64(decrypted.sharedSecretKeyBase64))
    }

    @Test
    fun syncMerger_freshInstallDefaultsNeverOverwriteCloudSubtitleSettings() {
        val cloudCustomSubtitles = com.example.falcontv.data.model.PlaybackSettings(
            preferredSubtitleLanguage = com.example.falcontv.data.model.SubtitleLanguagePreference.ORIGINAL,
            subtitleTextSizeScale = 1.60f,
            subtitleBold = true,
            subtitleTextColorHex = 0xFFFFEB3BL,
            subtitleBackgroundStyle = com.example.falcontv.data.model.SubtitleBackgroundStyle.SOLID_BLACK,
            subtitleEdgeStyle = com.example.falcontv.data.model.SubtitleEdgeStyle.OUTLINE
        )

        // Fresh install: updatedAt == 0L, playbackSettingsUpdatedAt == 0L, default PlaybackSettings
        val freshLocal = SyncSnapshot(
            deviceId = "dev_new_stable",
            deviceName = "Amazon AFTMM",
            deviceType = "Fire TV",
            updatedAt = 0L,
            playbackSettings = com.example.falcontv.data.model.PlaybackSettings(),
            playbackSettingsUpdatedAt = 0L
        )
        // Legacy cloud record: playbackSettingsUpdatedAt == 0L, customized subtitles
        val legacyCloud = SyncSnapshot(
            deviceId = "dev_old_uuid",
            deviceName = "Amazon AFTMM",
            deviceType = "Fire TV",
            updatedAt = 9_000L,
            playbackSettings = cloudCustomSubtitles,
            playbackSettingsUpdatedAt = 0L
        )

        val merged = SyncMerger.merge(
            local = freshLocal,
            remote = legacyCloud,
            localDeviceId = "dev_new_stable",
            retiredLocalDeviceIds = setOf("dev_old_uuid")
        )

        assertEquals(cloudCustomSubtitles.normalized(), merged.playbackSettings?.normalized())
        assertTrue(merged.playbackSettingsUpdatedAt > 0L)
    }

    @Test
    fun syncMerger_newerPlaybackSettingsTimestampAlwaysWinsRegardlessOfGeneralUpdatedAt() {
        val localUpdatedSubtitles = com.example.falcontv.data.model.PlaybackSettings(
            subtitleTextSizeScale = 1.75f,
            subtitleTextColorHex = 0xFF80D8FFL,
            subtitleBold = true
        )
        val olderCloudSubtitles = com.example.falcontv.data.model.PlaybackSettings(
            subtitleTextSizeScale = 0.85f
        )

        val local = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 5_000L,
            playbackSettings = localUpdatedSubtitles,
            playbackSettingsUpdatedAt = 20_000L
        )
        val remote = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 50_000L, // Other data (e.g. favorites) updated more recently on TV
            playbackSettings = olderCloudSubtitles,
            playbackSettingsUpdatedAt = 10_000L
        )

        val merged = SyncMerger.merge(local = local, remote = remote, localDeviceId = "dev_phone")
        assertEquals(localUpdatedSubtitles.normalized(), merged.playbackSettings?.normalized())
        assertEquals(20_000L, merged.playbackSettingsUpdatedAt)
    }

    @Test
    fun syncMerger_deduplicatesPairedDevicesByRetiredIdAndNormalizedModelName() {
        val local = SyncSnapshot(
            deviceId = "dev_stable_firetv",
            deviceName = "Amazon AFTMM",
            deviceType = "Fire TV",
            pairedDevices = listOf(
                PairedDevice(
                    id = "dev_stable_firetv",
                    name = "Amazon AFTMM",
                    deviceType = "Fire TV",
                    isCurrentDevice = true,
                    lastSyncedAt = 15_000L
                )
            )
        )
        val remote = SyncSnapshot(
            deviceId = "dev_phone_new",
            deviceName = "Samsung SM-S918B",
            deviceType = "Android",
            pairedDevices = listOf(
                // Old retired UUID for the exact same Fire TV
                PairedDevice(
                    id = "dev_old_random_uuid",
                    name = "Amazon AFTMM",
                    deviceType = "Fire TV",
                    isCurrentDevice = false,
                    lastSyncedAt = 12_000L
                ),
                // Another duplicate Fire TV entry with slightly different casing
                PairedDevice(
                    id = "dev_other_duplicate_tv",
                    name = "amazon  aftmm",
                    deviceType = "Fire TV",
                    isCurrentDevice = false,
                    lastSyncedAt = 10_000L
                ),
                // Two duplicate entries for the same phone model (keep newest)
                PairedDevice(
                    id = "dev_phone_old",
                    name = "Samsung SM-S918B",
                    deviceType = "Android",
                    lastSyncedAt = 8_000L
                ),
                PairedDevice(
                    id = "dev_phone_new",
                    name = "Samsung SM-S918B",
                    deviceType = "Android",
                    lastSyncedAt = 18_000L,
                    lastHost = "192.168.1.44"
                )
            )
        )

        val merged = SyncMerger.merge(
            local = local,
            remote = remote,
            localDeviceId = "dev_stable_firetv",
            retiredLocalDeviceIds = setOf("dev_old_random_uuid")
        )

        assertEquals(2, merged.pairedDevices.size)
        val currentFireTv = merged.pairedDevices.first()
        assertEquals("dev_stable_firetv", currentFireTv.id)
        assertTrue(currentFireTv.isCurrentDevice)

        val phone = merged.pairedDevices[1]
        assertEquals("dev_phone_new", phone.id)
        assertEquals("192.168.1.44", phone.lastHost)
        assertFalse(phone.isCurrentDevice)
    }

    @Test
    fun syncMerger_preservesNewerLocalThemeEvenWhenRemoteGeneralUpdatedAtIsNewer() {
        val localCinema = com.example.falcontv.data.model.AppSettings(
            themeMode = com.example.falcontv.data.model.AppThemeMode.CINEMA
        )
        val remoteDark = com.example.falcontv.data.model.AppSettings(
            themeMode = com.example.falcontv.data.model.AppThemeMode.DARK
        )

        val local = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 5_000L,
            appSettings = localCinema,
            appSettingsUpdatedAt = 25_000L
        )
        val remote = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 50_000L, // Other data updated later on TV, but theme is older
            appSettings = remoteDark,
            appSettingsUpdatedAt = 10_000L
        )

        val merged = SyncMerger.merge(local = local, remote = remote, localDeviceId = "dev_phone")
        assertEquals(com.example.falcontv.data.model.AppThemeMode.CINEMA, merged.appSettings?.themeMode)
        assertEquals(25_000L, merged.appSettingsUpdatedAt)

        // Fresh install (default DARK, appSettingsUpdatedAt == 0L) must never overwrite cloud CINEMA theme
        val freshLocal = SyncSnapshot(
            deviceId = "dev_new",
            updatedAt = 0L,
            appSettings = com.example.falcontv.data.model.AppSettings(),
            appSettingsUpdatedAt = 0L
        )
        val cloudLegacy = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 12_000L,
            appSettings = localCinema,
            appSettingsUpdatedAt = 0L
        )
        val mergedFresh = SyncMerger.merge(local = freshLocal, remote = cloudLegacy, localDeviceId = "dev_new")
        assertEquals(com.example.falcontv.data.model.AppThemeMode.CINEMA, mergedFresh.appSettings?.themeMode)
    }

    @Test
    fun syncMerger_mergesLiveTvChannelDeletionsTombstonesAndLatestChannelOrder() {
        val local = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 10_000L,
            m3uExclusions = mapOf(
                "m3u_1" to com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions(
                    excludedChannelIds = setOf("ch_deleted_1"),
                    excludedChannelDeletedAt = mapOf("ch_deleted_1" to 22_000L)
                )
            ),
            hiddenDefaultLiveChannelKeys = setOf("tv_trt1"),
            hiddenDefaultLiveChannelDeletedAt = mapOf("tv_trt1" to 22_000L),
            liveTvChannelOrderMap = mapOf(
                "spor" to listOf("ch_s3", "ch_s1", "ch_s2")
            ),
            liveTvChannelOrderUpdatedAt = 30_000L,
            liveTvChannelOrderCategoryUpdatedAt = mapOf("spor" to 30_000L)
        )

        val remote = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 60_000L, // Newer general snapshot without local deletions
            m3uExclusions = emptyMap(),
            hiddenDefaultLiveChannelKeys = emptySet(),
            liveTvChannelOrderMap = mapOf(
                "spor" to listOf("ch_s1", "ch_s2", "ch_s3"),
                "ulusal" to listOf("ch_u2", "ch_u1")
            ),
            liveTvChannelOrderUpdatedAt = 20_000L,
            liveTvChannelOrderCategoryUpdatedAt = mapOf(
                "spor" to 15_000L,
                "ulusal" to 20_000L
            )
        )

        val merged = SyncMerger.merge(local = local, remote = remote, localDeviceId = "dev_tv")

        // Deleted M3U channel and hidden default channel must NOT come back on cloud merge
        assertTrue(merged.m3uExclusions["m3u_1"]?.excludedChannelIds?.contains("ch_deleted_1") == true)
        assertTrue("tv_trt1" in merged.hiddenDefaultLiveChannelKeys)

        // Newer per-category order wins ("spor" from local t=30k, "ulusal" preserved from remote t=20k)
        assertEquals(listOf("ch_s3", "ch_s1", "ch_s2"), merged.liveTvChannelOrderMap["spor"])
        assertEquals(listOf("ch_u2", "ch_u1"), merged.liveTvChannelOrderMap["ulusal"])
        assertEquals(30_000L, merged.liveTvChannelOrderUpdatedAt)

        // Explicit restore with a newer timestamp clears the older deletion tombstone
        val restoredRemote = merged.copy(
            deviceId = "dev_phone",
            m3uExclusions = emptyMap(),
            m3uExclusionsRestoredAt = 40_000L,
            hiddenDefaultLiveChannelKeys = emptySet(),
            hiddenDefaultLiveChannelDeletedAt = emptyMap(),
            hiddenDefaultLiveChannelRestoredAt = 40_000L
        )
        val afterRestore = SyncMerger.merge(local = merged, remote = restoredRemote, localDeviceId = "dev_tv")
        assertTrue(afterRestore.m3uExclusions["m3u_1"]?.excludedChannelIds.orEmpty().isEmpty())
        assertTrue(afterRestore.hiddenDefaultLiveChannelKeys.isEmpty())
    }

    @Test
    fun syncMerger_remapsM3uExclusionsAndPreservesChannelOrderAcrossDifferentInitialPlaylistIdsAndRemoteConfigZeroAddedAt() {
        val sharedUrl = "https://example.com/live/tr_channels.m3u8"
        val canonicalId = com.example.falcontv.data.parser.M3uPlaylistParser.canonicalM3uPlaylistId(sharedUrl)
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 group-title="Ulusal",TRT 1
            https://stream.example.com/trt1.m3u8
            #EXTINF:-1 group-title="Ulusal",Kanal Silinen
            https://stream.example.com/deleted.m3u8
            #EXTINF:-1 group-title="Ulusal",Star TV
            https://stream.example.com/star.m3u8
        """.trimIndent()

        // Two devices parse the exact same URL using completely different initial playlistIds
        val phoneChannels = com.example.falcontv.data.parser.M3uPlaylistParser.parse(
            rawText = sampleM3u,
            playlistId = "phone_legacy_uuid_1234",
            playlistName = "Telefon IPTV",
            sourceUrl = sharedUrl
        )
        val tvChannels = com.example.falcontv.data.parser.M3uPlaylistParser.parse(
            rawText = sampleM3u,
            playlistId = canonicalId,
            playlistName = "Varsayılan Liste",
            sourceUrl = sharedUrl
        )
        assertEquals(phoneChannels.map { it.id }, tvChannels.map { it.id })

        val ch1 = phoneChannels[0]
        val chDeleted = phoneChannels[1]
        val ch3 = phoneChannels[2]

        val phoneSnap = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 20_000L,
            userM3uPlaylists = listOf(
                com.example.falcontv.data.model.UserM3uPlaylist(
                    id = "phone_legacy_uuid_1234",
                    name = "Telefon IPTV",
                    sourceUrl = sharedUrl,
                    channelCount = 3,
                    enabled = true,
                    addedAt = 15_000L,
                    lastUpdatedAt = 15_000L,
                    isRemoteDefault = false
                )
            ),
            m3uExclusions = mapOf(
                "phone_legacy_uuid_1234" to com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions(
                    excludedChannelIds = setOf(chDeleted.id),
                    excludedChannelDeletedAt = mapOf(chDeleted.id to 16_000L)
                )
            ),
            liveTvChannelOrderMap = mapOf(
                "ulusal" to listOf(ch3.id, ch1.id)
            ),
            liveTvChannelOrderUpdatedAt = 18_000L,
            liveTvChannelOrderCategoryUpdatedAt = mapOf("ulusal" to 18_000L)
        )

        val tvRemoteConfigSnap = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 5_000L,
            userM3uPlaylists = listOf(
                com.example.falcontv.data.model.UserM3uPlaylist(
                    id = canonicalId,
                    name = "Varsayılan Liste",
                    sourceUrl = sharedUrl,
                    channelCount = 3,
                    enabled = true,
                    addedAt = 0L,
                    lastUpdatedAt = 0L,
                    isRemoteDefault = true
                )
            ),
            m3uExclusions = mapOf(
                canonicalId to com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions(
                    excludedCategories = setOf("reklam"),
                    excludedCategoryDeletedAt = mapOf("reklam" to 14_000L)
                )
            )
        )

        val merged = SyncMerger.merge(
            local = tvRemoteConfigSnap,
            remote = phoneSnap,
            localDeviceId = "dev_tv"
        )

        assertEquals(1, merged.userM3uPlaylists.size)
        val mergedPlaylist = merged.userM3uPlaylists.first()
        assertEquals(canonicalId, mergedPlaylist.id)
        assertEquals("Telefon IPTV", mergedPlaylist.name)
        assertEquals(15_000L, mergedPlaylist.addedAt)

        // Exclusions from the losing legacy playlistId must be remapped to the canonical playlistId
        assertFalse(merged.m3uExclusions.containsKey("phone_legacy_uuid_1234"))
        val mergedExclusions = merged.m3uExclusions[canonicalId]
        assertNotNull(mergedExclusions)
        assertTrue(chDeleted.id in mergedExclusions!!.excludedChannelIds)
        assertTrue("reklam" in mergedExclusions.excludedCategories)

        // Channel order must be preserved and align with TV's independently parsed channel IDs
        assertEquals(listOf(ch3.id, ch1.id), merged.liveTvChannelOrderMap["ulusal"])
        val remainingOnTv = com.example.falcontv.data.repository.MediaRepository.filterExcludedM3uChannels(
            channels = tvChannels,
            exclusions = mergedExclusions
        )
        assertEquals(listOf(ch1.id, ch3.id), remainingOnTv.map { it.id })
    }

    @Test
    fun syncMerger_mergesEpgSourcesWithTimestampsAndTombstones() {
        val activeUrl = "https://epg.example.com/tr.xml.gz"
        val deletedUrl = "https://epg.example.com/old.xml"
        val readdedUrl = "https://epg.example.com/readded.xml"

        val localTv = SyncSnapshot(
            deviceId = "dev_tv",
            updatedAt = 30_000L,
            epgSources = listOf(
                com.example.falcontv.data.parser.EpgSource(
                    id = "epg_tv_1",
                    name = "TR EPG",
                    url = activeUrl,
                    enabled = true,
                    addedAt = 5_000L,
                    lastUpdatedAt = 25_000L, // Background refresh newer than edit must NOT override newer toggle
                    editedAt = 5_000L
                ),
                com.example.falcontv.data.parser.EpgSource(
                    id = "epg_tv_old",
                    name = "Eski EPG",
                    url = deletedUrl,
                    enabled = true,
                    addedAt = 3_000L,
                    editedAt = 3_000L
                )
            ),
            epgSourcesDeletedAt = mapOf(
                "url:$readdedUrl" to 12_000L
            )
        )

        val remotePhone = SyncSnapshot(
            deviceId = "dev_phone",
            updatedAt = 28_000L,
            epgSources = listOf(
                com.example.falcontv.data.parser.EpgSource(
                    id = "epg_phone_1",
                    name = "TR EPG (Pasif)",
                    url = activeUrl,
                    enabled = false,
                    addedAt = 5_000L,
                    editedAt = 15_000L
                ),
                com.example.falcontv.data.parser.EpgSource(
                    id = "epg_phone_readded",
                    name = "Yeniden Eklenen EPG",
                    url = readdedUrl,
                    enabled = true,
                    addedAt = 22_000L,
                    editedAt = 22_000L
                )
            ),
            epgSourcesDeletedAt = mapOf(
                "url:$deletedUrl" to 20_000L
            )
        )

        val merged = SyncMerger.merge(
            local = localTv,
            remote = remotePhone,
            localDeviceId = "dev_tv"
        )

        assertEquals(2, merged.epgSources.size)
        val mergedByUrl = merged.epgSources.associateBy { it.url }
        assertFalse(mergedByUrl.containsKey(deletedUrl))
        assertEquals(false, mergedByUrl[activeUrl]?.enabled)
        assertEquals("TR EPG (Pasif)", mergedByUrl[activeUrl]?.name)
        assertEquals(true, mergedByUrl[readdedUrl]?.enabled)
        assertEquals(20_000L, merged.epgSourcesDeletedAt["url:$deletedUrl"])
    }

    @Test
    fun m3uUrlDeleteTombstone_filtersDeletedPlaylistsInSyncMergerAndRepository() {
        val deletedUrl = "https://example.com/DeletedList.m3u8"
        val normUrl = com.example.falcontv.data.parser.M3uPlaylistParser.normalizeM3uUrlKey(deletedUrl)
        val keptUrl = "https://example.com/kept.m3u8"

        val remoteDefaultDeleted = com.example.falcontv.data.model.UserM3uPlaylist(
            id = com.example.falcontv.data.parser.M3uPlaylistParser.canonicalM3uPlaylistId(deletedUrl),
            name = "Remote Default Silinen",
            sourceUrl = deletedUrl,
            addedAt = 0L,
            lastUpdatedAt = 0L,
            isRemoteDefault = true
        )
        val localOldDeleted = com.example.falcontv.data.model.UserM3uPlaylist(
            id = "different_local_id",
            name = "Yerel Eski Kopya",
            sourceUrl = deletedUrl,
            addedAt = 5_000L,
            lastUpdatedAt = 5_000L
        )
        val keptPlaylist = com.example.falcontv.data.model.UserM3uPlaylist(
            id = com.example.falcontv.data.parser.M3uPlaylistParser.canonicalM3uPlaylistId(keptUrl),
            name = "Aktif Liste",
            sourceUrl = keptUrl,
            addedAt = 6_000L,
            lastUpdatedAt = 6_000L
        )

        val deletedMap = mapOf("url:$normUrl" to 10_000L)

        // 1) MediaRepository filter must respect "url:$normUrl" tombstones (regression test for escaped \$normUrl bug)
        val repoFiltered = com.example.falcontv.data.repository.MediaRepository.filterDeletedAndDeduplicateM3uPlaylists(
            localLists = listOf(localOldDeleted, keptPlaylist),
            remoteLists = listOf(remoteDefaultDeleted),
            deletedMap = deletedMap
        )
        assertEquals(listOf("Aktif Liste"), repoFiltered.map { it.name })

        // Re-adding the same URL with a timestamp newer than the tombstone must be allowed
        val readdedNewer = localOldDeleted.copy(name = "Yeniden Eklenen", addedAt = 15_000L, lastUpdatedAt = 15_000L)
        val repoAfterReadd = com.example.falcontv.data.repository.MediaRepository.filterDeletedAndDeduplicateM3uPlaylists(
            localLists = listOf(readdedNewer, keptPlaylist),
            remoteLists = listOf(remoteDefaultDeleted),
            deletedMap = deletedMap
        )
        assertEquals(setOf("Yeniden Eklenen", "Aktif Liste"), repoAfterReadd.map { it.name }.toSet())

        // 2) SyncMerger must also suppress the URL-tombstoned RemoteConfig playlist across devices
        val merged = SyncMerger.merge(
            local = SyncSnapshot(
                deviceId = "dev_tv",
                updatedAt = 2_000L,
                userM3uPlaylists = listOf(remoteDefaultDeleted, keptPlaylist)
            ),
            remote = SyncSnapshot(
                deviceId = "dev_phone",
                updatedAt = 12_000L,
                userM3uPlaylists = listOf(keptPlaylist),
                userM3uPlaylistsDeletedAt = deletedMap
            ),
            localDeviceId = "dev_tv"
        )
        assertEquals(listOf("Aktif Liste"), merged.userM3uPlaylists.map { it.name })
        assertEquals(10_000L, merged.userM3uPlaylistsDeletedAt["url:$normUrl"])
    }
}


