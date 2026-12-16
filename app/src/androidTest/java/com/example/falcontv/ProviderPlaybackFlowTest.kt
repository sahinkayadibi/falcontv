package com.example.falcontv

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.scraper.ProviderContentMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProviderPlaybackFlowTest {
    private val repositoryUrl = "https://repo.bigbullapp.com/repo.json"

    @Test
    fun diziboxCatalogDetailAndStream() = runBlocking(Dispatchers.IO) {
        exerciseProvider("Dizibox") { name ->
            name.equals("Dizibox", ignoreCase = true)
        }
    }

    @Test
    fun hdFilmCehennemiCatalogDetailAndStream() = runBlocking(Dispatchers.IO) {
        exerciseProvider("HDFilmCehennemi") { name ->
            name.equals("HDFilmCehennemi", ignoreCase = true)
        }
    }

    @Test
    fun hdFilmCehennemiTmdbSearchMatchesMovie(): Unit = runBlocking(Dispatchers.IO) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaRepository(context)
        val hdFilm = repository.getHdFilmCehennemiProvider()

        val searchResult = repository.searchProvider(hdFilm, "The Matrix")
        assertTrue(
            "HDFilmCehennemi live search failed: ${searchResult.exceptionOrNull()?.message}",
            searchResult.isSuccess
        )
        val results = searchResult.getOrThrow()
        assertFalse("HDFilmCehennemi live search returned no results", results.isEmpty())

        val matched = ProviderContentMatcher.findBestMatch(
            candidates = results,
            title = "Matrix",
            originalTitle = "The Matrix",
            year = "1999",
            expectSeries = false
        )
        assertNotNull("Expected The Matrix (1999) to match on HDFilmCehennemi", matched)
        assertTrue(
            "Matched URL should be on hdfilmcehennemi.nl: ${matched!!.detailUrl}",
            matched.detailUrl.contains("hdfilmcehennemi.nl", ignoreCase = true)
        )
        Log.i("ProviderPlaybackFlowTest", "TMDb -> HDFilmCehennemi direct match: ${matched.title} (${matched.year}) -> ${matched.detailUrl}")
        Unit
    }

    private suspend fun exerciseProvider(
        expectedName: String,
        matches: (String) -> Boolean
    ) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaRepository(context)

        val providersResult = repository.fetchProviders(repositoryUrl)
        assertTrue(
            "Could not load BigBull repo: ${providersResult.exceptionOrNull()?.message}",
            providersResult.isSuccess
        )
        val provider = providersResult.getOrThrow().firstOrNull { matches(it.name) }
        assertNotNull("$expectedName was not listed in repo.json", provider)
        provider!!

        val catalogResult = repository.fetchProviderCatalog(provider)
        if (catalogResult.isFailure) {
            val errorMsg = catalogResult.exceptionOrNull()?.message.orEmpty()
            if (errorMsg.startsWith("CLOUDFLARE_REQUIRED:")) {
                val challengeUrl = errorMsg.substringAfter("CLOUDFLARE_REQUIRED:")
                assertFalse(
                    "$expectedName Cloudflare challenge pointed to raw .cs3 plugin URL instead of site domain: $challengeUrl",
                    challengeUrl.endsWith(".cs3", ignoreCase = true) || challengeUrl.contains("githubusercontent.com")
                )
                assertTrue(
                    "$expectedName Cloudflare challenge URL is invalid: $challengeUrl",
                    challengeUrl.startsWith("https://")
                )
                Log.i("ProviderPlaybackFlowTest", "$expectedName gated by Cloudflare at resolved domain: $challengeUrl")
                return
            }
        }
        assertTrue(
            "$expectedName catalog failed: ${catalogResult.exceptionOrNull()?.message}",
            catalogResult.isSuccess
        )
        val catalog = catalogResult.getOrThrow()
        assertFalse("$expectedName catalog returned no items", catalog.isEmpty())
        Log.i("ProviderPlaybackFlowTest", "$expectedName catalog count=${catalog.size}, first=${catalog.first().title}")

        val searchQuery = catalog.first().title.substringBefore(" - ").trim()
        val searchResult = repository.searchProvider(provider, searchQuery)
        assertTrue(
            "$expectedName search failed: ${searchResult.exceptionOrNull()?.message}",
            searchResult.isSuccess
        )
        val searchItems = searchResult.getOrThrow()
        assertFalse("$expectedName search returned no results", searchItems.isEmpty())
        Log.i("ProviderPlaybackFlowTest", "$expectedName search '$searchQuery' count=${searchItems.size}")

        val item = searchItems.firstOrNull { it.detailUrl == catalog.first().detailUrl } ?: searchItems.first()
        val detailResult = repository.fetchContentDetail(item.detailUrl)
        if (detailResult.isFailure) {
            val errorMsg = detailResult.exceptionOrNull()?.message.orEmpty()
            if (errorMsg.startsWith("CLOUDFLARE_REQUIRED:")) {
                val challengeUrl = errorMsg.substringAfter("CLOUDFLARE_REQUIRED:")
                assertTrue(
                    "$expectedName detail Cloudflare URL is invalid: $challengeUrl",
                    challengeUrl.startsWith("https://") && !challengeUrl.endsWith(".cs3", ignoreCase = true)
                )
                Log.i("ProviderPlaybackFlowTest", "$expectedName catalog & search passed; detail gated by Cloudflare at: $challengeUrl")
                return
            }
        }
        assertTrue(
            "$expectedName detail failed: ${detailResult.exceptionOrNull()?.message}",
            detailResult.isSuccess
        )
        val detail = detailResult.getOrThrow()
        assertFalse("$expectedName detail has no playable page/episode", detail.episodes.isEmpty())
        Log.i("ProviderPlaybackFlowTest", "$expectedName detail=${detail.title}, episodes=${detail.episodes.size}")

        val episode = detail.episodes.first()
        val streamResult = withTimeout(90_000) {
            repository.extractEpisodeStream(episode.url)
        }
        assertTrue(
            "$expectedName stream extraction failed for ${episode.url}: ${streamResult.exceptionOrNull()?.message}",
            streamResult.isSuccess
        )
        val stream = streamResult.getOrThrow()
        assertTrue("$expectedName returned an invalid stream URL: ${stream.streamUrl}", stream.streamUrl.startsWith("http"))
        Log.i("ProviderPlaybackFlowTest", "$expectedName stream=${stream.streamUrl}")
    }
}
