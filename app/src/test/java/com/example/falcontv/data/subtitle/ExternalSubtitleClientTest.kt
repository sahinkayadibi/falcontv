package com.example.falcontv.data.subtitle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExternalSubtitleClientTest {

    @Test
    fun buildOpenSubtitlesRestSearchUrl_sortsParametersAlphabetically() {
        val seriesUrl = ExternalSubtitleClient.buildOpenSubtitlesRestSearchUrl(
            imdbId = "tt0903747",
            query = null,
            season = 1,
            episode = 2,
            language = SubtitleSearchLanguage.TURKISH
        )
        assertEquals(
            "https://rest.opensubtitles.org/search/episode-2/imdbid-0903747/season-1/sublanguageid-tur",
            seriesUrl
        )

        val queryAllLangUrl = ExternalSubtitleClient.buildOpenSubtitlesRestSearchUrl(
            imdbId = null,
            query = "The Dark Knight",
            season = null,
            episode = null,
            language = SubtitleSearchLanguage.ALL
        )
        assertEquals(
            "https://rest.opensubtitles.org/search/query-the%20dark%20knight",
            queryAllLangUrl
        )
    }

    @Test
    fun parseOpenSubtitlesRestJson_parsesValidSubtitlesAndSkipsInvalidEntries() {
        val sampleJson = """
            [
              {
                "IDSubtitleFile": "1953841111",
                "SubFileName": "Inception.2010.1080p.BluRay.tr.srt",
                "SubFormat": "srt",
                "ISO639": "tr",
                "SubLanguageID": "tur",
                "LanguageName": "Turkish",
                "SubDownloadsCnt": "24810",
                "SubEncoding": "CP1254",
                "SubDownloadLink": "https://dl.opensubtitles.org/en/download/src-api/vrf-abc/filead/1953841111.gz"
              },
              {
                "IDSubtitleFile": "999",
                "SubFileName": "Unsupported.idx",
                "SubFormat": "idx",
                "ISO639": "en",
                "SubLanguageID": "eng",
                "SubDownloadLink": "https://dl.opensubtitles.org/en/download/999.gz"
              },
              {
                "IDSubtitleFile": "1953842222",
                "SubFileName": "Inception.2010.en.vtt",
                "SubFormat": "vtt",
                "ISO639": "en",
                "SubLanguageID": "eng",
                "LanguageName": "English",
                "SubDownloadsCnt": "5100",
                "SubEncoding": "UTF-8",
                "SubDownloadLink": "https://dl.opensubtitles.org/en/download/1953842222.gz"
              }
            ]
        """.trimIndent()

        val parsed = ExternalSubtitleClient.parseOpenSubtitlesRestJson(sampleJson)
        assertEquals(2, parsed.size)
        assertEquals("Inception.2010.1080p.BluRay.tr.srt", parsed[0].fileName)
        assertEquals("Türkçe", parsed[0].languageName)
        assertEquals("tr", parsed[0].languageIso2)
        assertEquals(24810, parsed[0].downloadCount)
        assertEquals("CP1254", parsed[0].encoding)
        assertEquals("İngilizce", parsed[1].languageName)
        assertEquals("vtt", parsed[1].format)
    }

    @Test
    fun normalizeExternalSubtitleUrl_convertsOpenSubtitlesWebPageLinks() {
        assertEquals(
            "https://dl.opensubtitles.org/en/download/sub/9876543",
            ExternalSubtitleClient.normalizeExternalSubtitleUrl(
                "https://www.opensubtitles.org/tr/subtitles/9876543/inception-tr"
            )
        )
        assertEquals(
            "https://dl.opensubtitles.org/en/download/sub/4455667",
            ExternalSubtitleClient.normalizeExternalSubtitleUrl(
                "https://www.opensubtitles.org/en/subtitleserve/sub/4455667"
            )
        )
        assertEquals(
            "https://cdn.example.com/subs/movie.srt",
            ExternalSubtitleClient.normalizeExternalSubtitleUrl(
                "https://cdn.example.com/subs/movie.srt"
            )
        )
        assertNull(ExternalSubtitleClient.normalizeExternalSubtitleUrl("   "))
    }

    @Test
    fun decodeSubtitleBytesToUtf8_decodesTurkishCp1254AndUtf8BomCleanly() {
        val turkishText = "1\n00:00:01,000 --> 00:00:04,000\nÇağrı: Şehir içi öğle üzümü ve Işık İstanbul'da!\n"
        val cp1254Bytes = turkishText.toByteArray(Charset.forName("windows-1254"))

        val decodedFromCp1254 = ExternalSubtitleClient.decodeSubtitleBytesToUtf8(
            bytes = cp1254Bytes,
            languageIso2 = "tr",
            encodingHint = "CP1254"
        )
        assertEquals(turkishText, decodedFromCp1254)

        val utf8BomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            turkishText.toByteArray(Charsets.UTF_8)
        val decodedFromBom = ExternalSubtitleClient.decodeSubtitleBytesToUtf8(utf8BomBytes, "tr")
        assertEquals(turkishText, decodedFromBom)
    }

    @Test
    fun extractCompressedSubtitleBytes_handlesGzipAndZipArchives() {
        val rawSrt = "1\n00:00:02,000 --> 00:00:05,000\nMerhaba dünya\n"

        // GZIP
        val gzOut = ByteArrayOutputStream()
        GZIPOutputStream(gzOut).use { it.write(rawSrt.toByteArray(Charsets.UTF_8)) }
        val extractedGz = ExternalSubtitleClient.extractCompressedSubtitleBytes(gzOut.toByteArray())
        assertEquals(rawSrt, String(extractedGz, Charsets.UTF_8))

        // ZIP with a non-subtitle readme + actual .srt
        val zipOut = ByteArrayOutputStream()
        ZipOutputStream(zipOut).use { zos ->
            zos.putNextEntry(ZipEntry("readme.nfo"))
            zos.write("Downloaded from OpenSubtitles".toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("movie.tr.srt"))
            zos.write(rawSrt.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        val extractedZip = ExternalSubtitleClient.extractCompressedSubtitleBytes(zipOut.toByteArray())
        assertEquals(rawSrt, String(extractedZip, Charsets.UTF_8))
    }

    @Test
    fun extractSeasonEpisodeHint_parsesCommonTurkishAndEnglishFormats() {
        assertEquals(2 to 3, ExternalSubtitleClient.extractSeasonEpisodeHint("S02E03"))
        assertEquals(1 to 2, ExternalSubtitleClient.extractSeasonEpisodeHint("Kız Babası - S1 B2"))
        assertEquals(
            2 to 5,
            ExternalSubtitleClient.extractSeasonEpisodeHint("https://site.com/dizi/sezon-2/bolum-5")
        )
        assertEquals(1 to 4, ExternalSubtitleClient.extractSeasonEpisodeHint("4. Bölüm"))
        assertTrue(ExternalSubtitleClient.extractSeasonEpisodeHint("Inception (2010)").let {
            it.first == null && it.second == null
        })
    }
}
