package com.example.falcontv.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateHelperTest {

    @Test
    fun normalizeFeedUrlConvertsGitHubRepoLinksToReleasesApi() {
        assertEquals(
            AppUpdateHelper.DEFAULT_UPDATE_FEED_URL,
            AppUpdateHelper.normalizeFeedUrl("")
        )
        assertEquals(
            "https://api.github.com/repos/sahinkayadibi/falcontv/releases/latest",
            AppUpdateHelper.normalizeFeedUrl("https://github.com/sahinkayadibi/falcontv")
        )
        assertEquals(
            "https://api.github.com/repos/sahinkayadibi/falcontv/releases/latest",
            AppUpdateHelper.normalizeFeedUrl("github.com/sahinkayadibi/falcontv/releases")
        )
        assertEquals(
            "https://example.com/falcontv/update.json",
            AppUpdateHelper.normalizeFeedUrl("https://example.com/falcontv/update.json")
        )
    }

    @Test
    fun parseUpdateManifestParsesGitHubReleaseAndPrefersReleaseApk() {
        val ghJson = """
            {
              "tag_name": "v1.2.0",
              "name": "Falcon TV 1.2.0",
              "body": "Yeni oynatıcı kalite geçişi.\nversionCode: 3\n[ZORUNLU]",
              "published_at": "2026-12-13T18:00:00Z",
              "assets": [
                {
                  "name": "falcontv-debug.apk",
                  "size": 21000000,
                  "browser_download_url": "https://github.com/sahinkayadibi/falcontv/releases/download/v1.2.0/falcontv-debug.apk"
                },
                {
                  "name": "falcontv-release.apk",
                  "size": 19500000,
                  "browser_download_url": "https://github.com/sahinkayadibi/falcontv/releases/download/v1.2.0/falcontv-release.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdateHelper.parseUpdateManifest(ghJson)
        assertNotNull(info)
        assertEquals("1.2.0", info!!.versionName)
        assertEquals(3, info.versionCode)
        assertEquals(
            "https://github.com/sahinkayadibi/falcontv/releases/download/v1.2.0/falcontv-release.apk",
            info.apkUrl
        )
        assertEquals(19_500_000L, info.apkSizeBytes)
        assertTrue(info.mandatory)
    }

    @Test
    fun parseUpdateManifestParsesCustomJsonFeed() {
        val customJson = """
            {
              "versionCode": 4,
              "versionName": "1.3.1",
              "apkUrl": "https://cdn.example.com/falcontv-1.3.1.apk",
              "releaseNotes": "Hata düzeltmeleri ve yeni site desteği",
              "apkSizeBytes": 26214400,
              "mandatory": false
            }
        """.trimIndent()

        val info = AppUpdateHelper.parseUpdateManifest(customJson)
        assertNotNull(info)
        assertEquals("1.3.1", info!!.versionName)
        assertEquals(4, info.versionCode)
        assertEquals("https://cdn.example.com/falcontv-1.3.1.apk", info.apkUrl)
        assertEquals("Hata düzeltmeleri ve yeni site desteği", info.releaseNotes)
        assertFalse(info.mandatory)
        assertEquals("25.0 MB", AppUpdateHelper.formatByteSize(info.apkSizeBytes))
    }

    @Test
    fun isNewerVersionComparesVersionCodesAndSemanticVersionsCorrectly() {
        val v11 = AppUpdateInfo(versionName = "1.1.0", versionCode = null, apkUrl = "https://x/a.apk")
        assertTrue(AppUpdateHelper.isNewerVersion(1, "1.0", v11))
        assertFalse(AppUpdateHelper.isNewerVersion(1, "1.1.0", v11))
        assertFalse(AppUpdateHelper.isNewerVersion(1, "1.2.0", v11))

        val v110 = AppUpdateInfo(versionName = "1.10.0", versionCode = null, apkUrl = "https://x/b.apk")
        assertTrue(AppUpdateHelper.isNewerVersion(1, "1.2.0", v110))

        val higherCodeSameName = AppUpdateInfo(versionName = "1.0", versionCode = 2, apkUrl = "https://x/c.apk")
        assertTrue(AppUpdateHelper.isNewerVersion(1, "1.0", higherCodeSameName))

        val lowerCode = AppUpdateInfo(versionName = "2.0", versionCode = 1, apkUrl = "https://x/d.apk")
        assertFalse(AppUpdateHelper.isNewerVersion(2, "1.5", lowerCode))
    }

    @Test
    fun shouldNotifyForVersionDeduplicatesNotifiedAndDismissedVersions() {
        // Brand-new version should notify
        assertTrue(
            UpdateNotificationHelper.shouldNotifyForVersion(
                candidateVersionName = "v3.1.0",
                lastNotifiedVersion = "3.0.0",
                dismissedVersion = "",
                isMandatory = false
            )
        )

        // Same version already notified should NOT spam again (even with/without 'v' prefix)
        assertFalse(
            UpdateNotificationHelper.shouldNotifyForVersion(
                candidateVersionName = "v3.1.0",
                lastNotifiedVersion = "3.1.0",
                dismissedVersion = "",
                isMandatory = false
            )
        )

        // Dismissed non-mandatory version should NOT notify
        assertFalse(
            UpdateNotificationHelper.shouldNotifyForVersion(
                candidateVersionName = "3.1.0",
                lastNotifiedVersion = "",
                dismissedVersion = "v3.1.0",
                isMandatory = false
            )
        )

        // Mandatory update overrides dismissedVersion if not yet notified
        assertTrue(
            UpdateNotificationHelper.shouldNotifyForVersion(
                candidateVersionName = "3.1.0",
                lastNotifiedVersion = "",
                dismissedVersion = "3.1.0",
                isMandatory = true
            )
        )

        // Blank candidate should never notify
        assertFalse(
            UpdateNotificationHelper.shouldNotifyForVersion(
                candidateVersionName = "   ",
                lastNotifiedVersion = "",
                dismissedVersion = "",
                isMandatory = true
            )
        )
    }

    @Test
    fun buildNotificationTextsFormatVersionSizeAndReleaseNotes() {
        val info = AppUpdateInfo(
            versionName = "v3.2.0",
            versionCode = 4,
            apkUrl = "https://example.com/falcontv-3.2.0.apk",
            releaseNotes = "versionCode: 4\nYeni bildirim sistemi\nHata düzeltmeleri",
            apkSizeBytes = 20L * 1024L * 1024L
        )
        assertEquals(
            "v3.2.0 sürümü yayınlandı (20.0 MB). İndirmek için dokunun.",
            UpdateNotificationHelper.buildNotificationContentText(info)
        )
        val bigText = UpdateNotificationHelper.buildNotificationBigText(info)
        assertTrue(bigText.contains("v3.2.0 sürümü yayınlandı (20.0 MB)."))
        assertTrue(bigText.contains("Yeni bildirim sistemi"))
        assertFalse(bigText.contains("versionCode"))
    }

    @Test
    fun cleanReleaseNotesStripsMarkdownAndChangelogUrls() {
        val raw = """
            **Yenilikler:**
            • Oynatıcı geliştirildi
            • TV D-Pad desteği artırıldı
            versionCode: 10
            [ZORUNLU]
            **Full Changelog**: https://github.com/sahinkayadibi/falcontv/compare/v1.0...v1.1
        """.trimIndent()

        val cleaned = AppUpdateHelper.cleanReleaseNotes(raw)
        val expected = """
            Yenilikler:
            • Oynatıcı geliştirildi
            • TV D-Pad desteği artırıldı
        """.trimIndent()

        assertEquals(expected, cleaned)
    }
}
