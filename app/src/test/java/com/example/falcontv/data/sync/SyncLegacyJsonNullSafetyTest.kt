package com.example.falcontv.data.sync

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.parser.EpgSource
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncLegacyJsonNullSafetyTest {

    private val gson = Gson()

    @Test
    fun legacyContentItemWithoutAgeRating_mergesAndPrefersRicherWithoutNpe() {
        val legacyItemJson = """
            {
              "id": "legacy-1",
              "title": "Gassal",
              "posterUrl": "",
              "detailUrl": "tmdb://tv/278901?title=Gassal"
            }
        """.trimIndent()

        val legacyItem = gson.fromJson(legacyItemJson, ContentItem::class.java)
        assertNull(legacyItem.ageRating)
        assertEquals("", legacyItem.safeAgeRating)

        val richerFallback = ContentItem(
            id = "rich-1",
            title = "Gassal",
            posterUrl = "https://image.tmdb.org/t/p/w500/gassal.jpg",
            detailUrl = "tmdb://tv/278901?title=Gassal",
            category = "Komedi • Dram",
            providerName = "Tabii",
            year = "2024",
            rating = "8.4",
            genreIds = listOf(35, 18),
            platforms = listOf("tabii"),
            ageRating = "13+"
        )

        val preferred = SyncMerger.preferRicherContentItem(legacyItem, richerFallback)
        assertEquals("https://image.tmdb.org/t/p/w500/gassal.jpg", preferred.posterUrl)
        assertEquals("2024", preferred.year)
        assertEquals("Tabii", preferred.providerName)
        assertEquals("13+", preferred.ageRating)
        assertEquals("13+", preferred.safeAgeRating)
        assertEquals(listOf(35, 18), preferred.genreIds)
        assertFalse(KidsContentFilter.isAllowedContentItem(preferred))

        val bothLegacy = SyncMerger.preferRicherContentItem(legacyItem, legacyItem)
        assertEquals("", bothLegacy.safeAgeRating)
        assertTrue(KidsContentFilter.isAllowedContentItem(bothLegacy))

        val legacyRemoteSnapshotJson = """
            {
              "schemaVersion": 1,
              "deviceId": "dev_remote_old",
              "deviceName": "Fire TV Old",
              "updatedAt": 20000,
              "favorites": [$legacyItemJson],
              "favoriteAddedAt": { "tmdb://tv/278901": 20000 },
              "appSettings": {
                "themeMode": "DARK",
                "language": "TURKISH"
              },
              "playbackSettings": {
                "subtitleBold": true
              }
            }
        """.trimIndent()

        val remoteLegacy = gson.fromJson(legacyRemoteSnapshotJson, SyncSnapshot::class.java)
        val localSnapshot = SyncSnapshot(
            deviceId = "dev_local",
            deviceName = "Pixel Phone",
            deviceType = "Android",
            updatedAt = 10_000L,
            favorites = listOf(richerFallback),
            favoriteAddedAt = mapOf("tmdb://tv/278901" to 10_000L)
        )

        val merged = SyncMerger.merge(
            local = localSnapshot,
            remote = remoteLegacy,
            localDeviceId = "dev_local"
        )

        assertEquals(1, merged.favorites.size)
        val mergedItem = merged.favorites.first()
        assertEquals("Gassal", mergedItem.title)
        assertEquals("13+", mergedItem.safeAgeRating)
        assertEquals("https://image.tmdb.org/t/p/w500/gassal.jpg", mergedItem.posterUrl)
        assertNotNull(merged.appSettings)
        assertTrue(merged.appSettings!!.safeHiddenHomeCategoryIds.isEmpty())
        assertNotNull(merged.playbackSettings)
        assertTrue(merged.playbackSettings!!.subtitleBold)
    }

    @Test
    fun accountSyncManager_sanitizesLegacySnapshotProfileAndEpgSourceWithoutNpe() {
        val partialSnapshotJson = """
            {
              "schemaVersion": 1,
              "updatedAt": 5000,
              "favorites": [
                { "title": "Legacy Film", "detailUrl": "tmdb://movie/550" }
              ],
              "m3uExclusions": {
                "pl1": {}
              }
            }
        """.trimIndent()

        val rawSnapshot = gson.fromJson(partialSnapshotJson, SyncSnapshot::class.java)
        val cleanSnapshot = AccountSyncManager.sanitizeDeserializedSnapshot(rawSnapshot)
        assertEquals(1, cleanSnapshot.favorites.size)
        assertEquals("", cleanSnapshot.favorites.first().safeAgeRating)
        assertTrue(cleanSnapshot.m3uExclusions["pl1"]?.excludedCategories?.isEmpty() == true)
        assertTrue(cleanSnapshot.m3uExclusions["pl1"]?.excludedChannelIds?.isEmpty() == true)
        assertTrue(cleanSnapshot.epgSources.isEmpty())
        assertTrue(cleanSnapshot.epgSourcesDeletedAt.isEmpty())

        val legacyProfile = gson.fromJson("""{"isKids":true}""", UserProfile::class.java)
        val cleanProfile = AccountSyncManager.sanitizeUserProfile(legacyProfile)
        assertTrue(cleanProfile.id.isNotBlank())
        assertEquals("Çocuk", cleanProfile.name)
        assertEquals("kids_star", cleanProfile.avatarPresetId)

        val legacyEpg = gson.fromJson("""{"url":"https://example.com/epg.xml"}""", EpgSource::class.java)
        val cleanEpg = AccountSyncManager.sanitizeEpgSource(legacyEpg)
        assertTrue(cleanEpg.id.isNotBlank())
        assertEquals("https://example.com/epg.xml", cleanEpg.url)
        assertEquals("https://example.com/epg.xml", cleanEpg.name)
    }
}
