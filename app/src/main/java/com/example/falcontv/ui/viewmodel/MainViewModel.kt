package com.example.falcontv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.tmdb.TmdbClient
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CatalogUiState {
    object Loading : CatalogUiState
    data class Success(val items: List<ContentItem>) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

data class ProviderPlaybackOption(
    val providerName: String,
    val pageUrl: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MediaRepository(application)
    private val tmdbClient = TmdbClient("b449f32abc0c4d9b7178470eb59fd20e")

    private val _savedRepositories = MutableStateFlow<List<SavedRepo>>(emptyList())
    val savedRepositories: StateFlow<List<SavedRepo>> = _savedRepositories.asStateFlow()

    private val _favoriteItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val favoriteItems: StateFlow<List<ContentItem>> = _favoriteItems.asStateFlow()

    private val _providers = MutableStateFlow<List<SiteProvider>>(emptyList())
    val providers: StateFlow<List<SiteProvider>> = _providers.asStateFlow()

    private val _activeProvider = MutableStateFlow<SiteProvider?>(null)
    val activeProvider: StateFlow<SiteProvider?> = _activeProvider.asStateFlow()

    private val _catalogState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedContentDetail = MutableStateFlow<ContentDetail?>(null)
    val selectedContentDetail: StateFlow<ContentDetail?> = _selectedContentDetail.asStateFlow()

    private val _isLoadingDetail = MutableStateFlow(false)
    val isLoadingDetail: StateFlow<Boolean> = _isLoadingDetail.asStateFlow()

    private val _isExtractingStream = MutableStateFlow(false)
    val isExtractingStream: StateFlow<Boolean> = _isExtractingStream.asStateFlow()

    private val _sniffingPageUrl = MutableStateFlow<String?>(null)
    val sniffingPageUrl: StateFlow<String?> = _sniffingPageUrl.asStateFlow()

    private val _currentPlayingEpisodeTitle = MutableStateFlow("")

    private val _streamExtractError = MutableStateFlow<String?>(null)
    val streamExtractError: StateFlow<String?> = _streamExtractError.asStateFlow()

    private val _providerPlaybackOptions = MutableStateFlow<List<ProviderPlaybackOption>?>(null)
    val providerPlaybackOptions: StateFlow<List<ProviderPlaybackOption>?> = _providerPlaybackOptions.asStateFlow()

    private val _playingMedia = MutableStateFlow<MediaItem?>(null)
    val playingMedia: StateFlow<MediaItem?> = _playingMedia.asStateFlow()

    private val _isSwitchingSource = MutableStateFlow(false)
    val isSwitchingSource: StateFlow<Boolean> = _isSwitchingSource.asStateFlow()

    private val _playingWebPage = MutableStateFlow<Pair<String, String>?>(null)
    val playingWebPage: StateFlow<Pair<String, String>?> = _playingWebPage.asStateFlow()

    private val _isProviderManagerVisible = MutableStateFlow(false)
    val isProviderManagerVisible: StateFlow<Boolean> = _isProviderManagerVisible.asStateFlow()

    private val _isSourceDialogVisible = MutableStateFlow(false)
    val isSourceDialogVisible: StateFlow<Boolean> = _isSourceDialogVisible.asStateFlow()

    private val _cloudflareUrlToResolve = MutableStateFlow<String?>(null)
    val cloudflareUrlToResolve: StateFlow<String?> = _cloudflareUrlToResolve.asStateFlow()

    private var pendingRetryAction: (() -> Unit)? = null
    private val tmdbHdFilmMatchCache = ConcurrentHashMap<String, String>()

    private val _activeMainTab = MutableStateFlow("Tümü")
    val activeMainTab: StateFlow<String> = _activeMainTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Tümü")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isFolderViewMode = MutableStateFlow(false)
    val isFolderViewMode: StateFlow<Boolean> = _isFolderViewMode.asStateFlow()

    private val _activeFolder = MutableStateFlow<String?>(null)
    val activeFolder: StateFlow<String?> = _activeFolder.asStateFlow()

    init {
        refreshSavedRepos()
        refreshFavorites()
        loadAllReposAndCatalogs()
    }

    fun getSavedSourceUrl(): String = repository.getSavedJsonUrl()

    fun refreshSavedRepos() {
        _savedRepositories.value = repository.getSavedRepositories()
    }

    fun refreshFavorites() {
        _favoriteItems.value = repository.getFavoriteItems()
    }

    fun addRepository(title: String, url: String) {
        repository.addSavedRepository(title, url)
        refreshSavedRepos()
        loadAllReposAndCatalogs()
    }

    fun deleteRepository(repoId: String) {
        repository.deleteSavedRepository(repoId)
        refreshSavedRepos()
        loadAllReposAndCatalogs()
    }

    fun toggleFavorite(item: ContentItem) {
        repository.toggleFavorite(item)
        refreshFavorites()
    }

    fun isFavorite(detailUrl: String): Boolean {
        return repository.isFavorite(detailUrl)
    }

    fun showProviderManager(show: Boolean) {
        _isProviderManagerVisible.value = show
    }

    fun showSourceDialog(show: Boolean) {
        _isSourceDialogVisible.value = show
    }

    fun setActiveMainTab(tab: String) {
        _activeMainTab.value = tab
        _activeFolder.value = null
        _selectedCategory.value = "Tümü"
        _searchQuery.value = "" // Search filtresini temizle
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
        _activeFolder.value = null
    }

    fun setFolderViewMode(isFolder: Boolean) {
        _isFolderViewMode.value = isFolder
    }

    fun setActiveFolder(folder: String?) {
        _activeFolder.value = folder
    }

    fun isAtHomeRoot(): Boolean {
        return _activeMainTab.value == "Tümü" && _activeFolder.value == null && _selectedCategory.value == "Tümü" && _searchQuery.value.isEmpty()
    }

    fun resetToHomeRoot() {
        _activeMainTab.value = "Tümü"
        _activeFolder.value = null
        _selectedCategory.value = "Tümü"
        _searchQuery.value = ""
    }

    fun loadAllReposAndCatalogs() {
        viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            
            // 1. Arka planda eklenti sağlayıcıları listesini yükle (Arama yaparken kullanacağız)
            val allProviders = mutableListOf<SiteProvider>()
            val repos = repository.getSavedRepositories()
            val providerDeferreds = repos.map { repo ->
                async { repository.fetchProviders(repo.url) }
            }
            providerDeferreds.awaitAll().forEach { res ->
                res.onSuccess { allProviders.addAll(it) }
            }
            _providers.value = allProviders.distinctBy { it.mainUrl }

            // 2. Vitrini TMDb (The Movie Database) Türkçe verileri ile doldur
            val tmdbItems = mutableListOf<ContentItem>()

            val trendingMoviesDeferred = async { tmdbClient.getTrendingMovies() }
            val trendingTvDeferred = async { tmdbClient.getTrendingTvShows() }
            val popularMoviesDeferred = async { tmdbClient.getPopularMovies() }

            trendingMoviesDeferred.await().onSuccess { movies ->
                movies.forEach { m ->
                    if (m.title.isNotBlank() && m.fullPosterUrl.isNotBlank()) {
                        tmdbItems.add(
                            ContentItem(
                                id = "tmdb_m_${m.id}",
                                title = m.title,
                                posterUrl = m.fullPosterUrl,
                                detailUrl = "tmdb://movie/${m.id}?title=${m.title}",
                                category = "Trend Filmler",
                                providerName = "TMDb",
                                year = m.releaseYear
                            )
                        )
                    }
                }
            }

            trendingTvDeferred.await().onSuccess { tvs ->
                tvs.forEach { tv ->
                    if (tv.name.isNotBlank() && tv.fullPosterUrl.isNotBlank()) {
                        tmdbItems.add(
                            ContentItem(
                                id = "tmdb_tv_${tv.id}",
                                title = tv.name,
                                posterUrl = tv.fullPosterUrl,
                                detailUrl = "tmdb://tv/${tv.id}?title=${tv.name}",
                                category = "Trend Diziler",
                                providerName = "TMDb",
                                year = tv.releaseYear
                            )
                        )
                    }
                }
            }

            popularMoviesDeferred.await().onSuccess { movies ->
                movies.forEach { m ->
                    if (m.title.isNotBlank() && m.fullPosterUrl.isNotBlank()) {
                        tmdbItems.add(
                            ContentItem(
                                id = "tmdb_pop_${m.id}",
                                title = m.title,
                                posterUrl = m.fullPosterUrl,
                                detailUrl = "tmdb://movie/${m.id}?title=${m.title}",
                                category = "Popüler Filmler",
                                providerName = "TMDb",
                                year = m.releaseYear
                            )
                        )
                    }
                }
            }

            if (tmdbItems.isNotEmpty()) {
                _catalogState.value = CatalogUiState.Success(tmdbItems.distinctBy { it.id })
            } else {
                _catalogState.value = CatalogUiState.Error("TMDb vitrin verileri alınamadı.")
            }
        }
    }

    fun loadRepo(url: String) {
        repository.saveJsonUrl(url)
        loadAllReposAndCatalogs()
    }

    fun selectProvider(provider: SiteProvider) {
        _activeProvider.value = provider
        _searchQuery.value = ""
        // Optional: you can still filter by selected provider if you want, but for now we fetch all
        fetchCatalogForActiveProvider()
    }

    fun fetchCatalogForActiveProvider() {
        val provider = _activeProvider.value
        if (provider == null) {
            loadAllReposAndCatalogs()
            return
        }
        viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            val result = repository.fetchProviderCatalog(provider)
            result.onSuccess { items ->
                _catalogState.value = CatalogUiState.Success(items)
            }.onFailure { err ->
                if (err.message?.startsWith("CLOUDFLARE_REQUIRED:") == true) {
                    pendingRetryAction = { fetchCatalogForActiveProvider() }
                    _cloudflareUrlToResolve.value = err.message?.substringAfter("CLOUDFLARE_REQUIRED:")
                } else {
                    _catalogState.value = CatalogUiState.Error(err.localizedMessage ?: "Site kataloğu çekilemedi.")
                }
            }
        }
    }

    fun searchActiveProvider(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            loadAllReposAndCatalogs()
            return
        }

        viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            val tmdbSearchResults = mutableListOf<ContentItem>()

            val searchRes = tmdbClient.searchMovies(query)
            searchRes.onSuccess { movies ->
                movies.forEach { m ->
                    if (m.title.isNotBlank() && m.fullPosterUrl.isNotBlank()) {
                        tmdbSearchResults.add(
                            ContentItem(
                                id = "tmdb_s_${m.id}",
                                title = m.title,
                                posterUrl = m.fullPosterUrl,
                                detailUrl = "tmdb://movie/${m.id}?title=${m.title}",
                                category = "Arama Sonuçları",
                                providerName = "TMDb",
                                year = m.releaseYear
                            )
                        )
                    }
                }
            }

            if (tmdbSearchResults.isNotEmpty()) {
                _catalogState.value = CatalogUiState.Success(tmdbSearchResults)
            } else {
                _catalogState.value = CatalogUiState.Error("Aramanıza uygun sonuç bulunamadı.")
            }
        }
    }

    fun openContentDetail(contentItem: ContentItem) {
        val isDirectUrl = contentItem.detailUrl.endsWith(".m3u8") ||
                contentItem.detailUrl.endsWith(".mp4") ||
                contentItem.detailUrl.contains(".m3u8?") ||
                (contentItem.detailUrl.contains("vixolity", ignoreCase = true) &&
                        contentItem.detailUrl.contains("/vs/", ignoreCase = true))
        val isTvCategory = contentItem.category.lowercase().contains("tv") ||
                           contentItem.category.lowercase().contains("canlı")

        if (isTvCategory && !isDirectUrl) {
            val episode = Episode(title = contentItem.title, url = contentItem.detailUrl)
            _currentPlayingEpisodeTitle.value = contentItem.title

            viewModelScope.launch {
                _isExtractingStream.value = true
                _streamExtractError.value = null

                val result = repository.extractEpisodeStream(episode.url)
                result.onSuccess { media ->
                    _isExtractingStream.value = false
                    _sniffingPageUrl.value = null
                    _playingMedia.value = media.copy(
                        title = contentItem.title,
                        category = _activeProvider.value?.name ?: "Video"
                    )
                }.onFailure {
                    _playingWebPage.value = contentItem.title to episode.url
                }
            }
            return
        }

        viewModelScope.launch {
            _isLoadingDetail.value = true
            _streamExtractError.value = null

            val currentCatalogItems = (_catalogState.value as? CatalogUiState.Success)?.items ?: emptyList()
            val similarFromCatalog = currentCatalogItems.filter { 
                it.title != contentItem.title && 
                (it.category.equals(contentItem.category, ignoreCase = true) || contentItem.category == "Genel")
            }.take(6)

            if (contentItem.detailUrl.startsWith("tmdb://")) {
                val uriStr = contentItem.detailUrl.substringAfter("tmdb://")
                val isTv = uriStr.startsWith("tv/")
                val idStr = uriStr.substringAfter("/").substringBefore("?")
                val tmdbId = idStr.toIntOrNull() ?: 0

                var title = contentItem.title
                var originalTitle = ""
                var overview = ""
                var posterUrl = contentItem.posterUrl
                var backdropUrl = contentItem.posterUrl
                var year = contentItem.year.ifBlank { "2024" }
                var rating = "8.2"
                var duration = "2s 15dk"
                var genres = listOf("Aksiyon", "Dram", "Sinema")
                var castList = emptyList<CastMember>()
                var trailerUrl = ""
                var tvEpisodes = emptyList<Episode>()

                if (tmdbId > 0) {
                    if (isTv) {
                        tmdbClient.getTvDetails(tmdbId).onSuccess { tv ->
                            title = tv.name
                            originalTitle = tv.originalName.orEmpty()
                            tv.seasons.orEmpty()
                                .filter { it.seasonNumber > 0 }
                                .sortedBy { it.seasonNumber }
                                .forEach { season ->
                                    tmdbClient.getTvSeasonDetails(tmdbId, season.seasonNumber).onSuccess { seasonDetail ->
                                        tvEpisodes = tvEpisodes + seasonDetail.episodes.orEmpty()
                                            .sortedBy { it.episodeNumber }
                                            .map { episode ->
                                                Episode(
                                                    title = episode.name?.takeIf { it.isNotBlank() }
                                                        ?: "Bölüm " + episode.episodeNumber,
                                                    url = "tmdb://tv/$tmdbId?season=${season.seasonNumber}&episode=${episode.episodeNumber}",
                                                    episodeCode = "S" + season.seasonNumber + " B" + episode.episodeNumber,
                                                    duration = episode.runtime?.let { it.toString() + " dk" } ?: "",
                                                    airDate = episode.airDate.orEmpty().take(4),
                                                    thumbnailUrl = episode.fullStillUrl.ifBlank { posterUrl }
                                                )
                                            }
                                    }
                                }
                            overview = tv.overview ?: ""
                            if (tv.fullPosterUrl.isNotBlank()) posterUrl = tv.fullPosterUrl
                            if (tv.fullBackdropUrl.isNotBlank()) backdropUrl = tv.fullBackdropUrl
                            if (tv.releaseYear.isNotBlank()) year = tv.releaseYear
                            rating = String.format(Locale.US, "%.1f", tv.voteAverage)
                            if (!tv.genres.isNullOrEmpty()) genres = tv.genres.map { it.name }
                            castList = tv.credits?.cast?.take(6)?.map { 
                                CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl)
                            } ?: emptyList()
                            tv.youtubeTrailerKey?.let { key ->
                                trailerUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                            }
                        }
                    } else {
                        tmdbClient.getMovieDetails(tmdbId).onSuccess { m ->
                            title = m.title
                            originalTitle = m.originalTitle.orEmpty()
                            overview = m.overview ?: ""
                            if (m.fullPosterUrl.isNotBlank()) posterUrl = m.fullPosterUrl
                            if (m.fullBackdropUrl.isNotBlank()) backdropUrl = m.fullBackdropUrl
                            if (m.releaseYear.isNotBlank()) year = m.releaseYear
                            rating = String.format(Locale.US, "%.1f", m.voteAverage)
                            duration = m.formattedDuration
                            if (!m.genres.isNullOrEmpty()) genres = m.genres.map { it.name }
                            castList = m.credits?.cast?.take(6)?.map { 
                                CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl)
                            } ?: emptyList()
                            m.youtubeTrailerKey?.let { key ->
                                trailerUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                            }
                        }
                    }
                }

                val episodes = if (isTv) {
                    tvEpisodes
                } else {
                    listOf(
                        Episode(
                            title = title,
                            url = contentItem.detailUrl,
                            duration = duration,
                            airDate = year.ifBlank { "2024" },
                            thumbnailUrl = posterUrl
                        )
                    )
                }

                val finalOverview = overview.ifBlank {
                    "$title (${year}), yüksek kaliteli Türkçe alt yazı ve ses seçeneğiyle Falcon TV koleksiyonunda yer almaktadır. Keyifli seyirler dileriz!"
                }

                _selectedContentDetail.value = ContentDetail(
                    title = title,
                    originalTitle = originalTitle,
                    posterUrl = posterUrl,
                    backdropUrl = backdropUrl,
                    description = finalOverview,
                    category = genres.joinToString(" • ").ifBlank { contentItem.category },
                    year = year,
                    duration = duration,
                    director = "Falcon TV Özel",
                    status = if (isTv) "Devam Ediyor" else "Tamamlandı",
                    country = "Global / TR",
                    isSeries = isTv,
                    episodes = episodes,
                    cast = castList,
                    imdbRating = rating,
                    tmdbRating = "%${((rating.toDoubleOrNull() ?: 8.0) * 10).toInt()}",
                    ageRating = "16+",
                    genres = genres,
                    trailerUrl = trailerUrl,
                    similarItems = similarFromCatalog
                )
                _isLoadingDetail.value = false

                // Pre-resolve HDFilmCehennemi match in background so pressing OYNAT starts immediately
                if (tmdbId > 0) {
                    val cacheKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
                    if (!tmdbHdFilmMatchCache.containsKey(cacheKey)) {
                        viewModelScope.launch {
                            val (matchedUrl, _) = findHdFilmCehennemiMatch(title, originalTitle, year, isTv)
                            if (!matchedUrl.isNullOrBlank()) {
                                tmdbHdFilmMatchCache[cacheKey] = matchedUrl
                            }
                        }
                    }
                }
                return@launch
            }

            // Web Scraper or Site Provider Content
            val fetchResult = repository.fetchContentDetail(contentItem.detailUrl)
            fetchResult.onSuccess { scrapedDetail ->
                var finalDetail = if (scrapedDetail.posterUrl.isBlank()) {
                    scrapedDetail.copy(posterUrl = contentItem.posterUrl)
                } else scrapedDetail

                // Try enriching with TMDB Search for real cast, backdrop, and overview
                tmdbClient.searchMulti(contentItem.title).onSuccess { searchResults ->
                    val topResult = searchResults.firstOrNull()
                    if (topResult != null) {
                        val isTv = topResult.mediaType == "tv"
                        val tmdbId = topResult.id
                        if (isTv) {
                            tmdbClient.getTvDetails(tmdbId).onSuccess { tv ->
                                var tUrl = finalDetail.trailerUrl
                                tv.youtubeTrailerKey?.let { key ->
                                    tUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                                }
                                finalDetail = finalDetail.copy(
                                    title = tv.name.ifBlank { finalDetail.title },
                                    backdropUrl = if (tv.fullBackdropUrl.isNotBlank()) tv.fullBackdropUrl else finalDetail.backdropUrl,
                                    description = if (finalDetail.description.length < 20 && !tv.overview.isNullOrBlank()) tv.overview else finalDetail.description,
                                    imdbRating = String.format(Locale.US, "%.1f", tv.voteAverage),
                                    tmdbRating = "%${(tv.voteAverage * 10).toInt()}",
                                    genres = if (!tv.genres.isNullOrEmpty()) tv.genres.map { it.name } else finalDetail.genres,
                                    cast = if (!tv.credits?.cast.isNullOrEmpty()) {
                                        tv.credits?.cast?.take(6)?.map { CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl) } ?: finalDetail.cast
                                    } else finalDetail.cast,
                                    trailerUrl = tUrl
                                )
                            }
                        } else {
                            tmdbClient.getMovieDetails(tmdbId).onSuccess { m ->
                                var tUrl = finalDetail.trailerUrl
                                m.youtubeTrailerKey?.let { key ->
                                    tUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                                }
                                finalDetail = finalDetail.copy(
                                    title = m.title.ifBlank { finalDetail.title },
                                    backdropUrl = if (m.fullBackdropUrl.isNotBlank()) m.fullBackdropUrl else finalDetail.backdropUrl,
                                    description = if (finalDetail.description.length < 20 && !m.overview.isNullOrBlank()) m.overview else finalDetail.description,
                                    imdbRating = String.format(Locale.US, "%.1f", m.voteAverage),
                                    tmdbRating = "%${(m.voteAverage * 10).toInt()}",
                                    duration = m.formattedDuration,
                                    genres = if (!m.genres.isNullOrEmpty()) m.genres.map { it.name } else finalDetail.genres,
                                    cast = if (!m.credits?.cast.isNullOrEmpty()) {
                                        m.credits?.cast?.take(6)?.map { CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl) } ?: finalDetail.cast
                                    } else finalDetail.cast,
                                    trailerUrl = tUrl
                                )
                            }
                        }
                    }
                }

                val sourceTitle = finalDetail.title
                    .takeUnless {
                        it.isBlank() ||
                            it.equals("İçerik Detayı", ignoreCase = true) ||
                            it.equals("Direkt Yayın", ignoreCase = true)
                    }
                    ?: contentItem.title
                val titleWithoutProviderTags = sourceTitle
                    .replace(Regex("""\s*\((?!\s*(?:19|20)\d{2}\s*\))[^)]*\)"""), "")
                    .trim()
                    .trimEnd('-', '–', '|', ':')
                    .trim()
                val titleYear = Regex("""\b(?:19|20)\d{2}\b""").find(sourceTitle)?.value
                    ?: Regex("""\b(?:19|20)\d{2}\b""").find(finalDetail.year)?.value
                val titleWithYear = if (titleYear != null &&
                    !Regex("""\(\s*$titleYear\s*\)""").containsMatchIn(titleWithoutProviderTags)
                ) {
                    "$titleWithoutProviderTags ($titleYear)"
                } else {
                    titleWithoutProviderTags
                }
                finalDetail = finalDetail.copy(title = titleWithYear)

                val cleanDescription = finalDetail.description.ifBlank {
                    "${finalDetail.title}, Türkçe ses ve alt yazı desteğiyle Falcon TV platformunda HD kalitede izlenebilir."
                }

                val detectedIsSeries = finalDetail.isSeries || 
                                       finalDetail.episodes.size > 1 || 
                                       finalDetail.category.lowercase().contains("dizi") || 
                                       finalDetail.category.lowercase().contains("anime")

                _selectedContentDetail.value = finalDetail.copy(
                    description = cleanDescription,
                    isSeries = detectedIsSeries,
                    similarItems = if (finalDetail.similarItems.isEmpty()) similarFromCatalog else finalDetail.similarItems
                )
                _isLoadingDetail.value = false
            }.onFailure { err ->
                if (err.message?.startsWith("CLOUDFLARE_REQUIRED:") == true) {
                    pendingRetryAction = { openContentDetail(contentItem) }
                    _cloudflareUrlToResolve.value = err.message?.substringAfter("CLOUDFLARE_REQUIRED:")
                } else {
                    _streamExtractError.value = "Detaylar çekilemedi: ${err.localizedMessage}"
                    _isLoadingDetail.value = false
                }
            }
        }
    }

    fun dismissContentDetail() {
        _selectedContentDetail.value = null
        _isLoadingDetail.value = false
        cancelExtraction()
    }

    private suspend fun findHdFilmCehennemiMatch(
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean
    ): Pair<String?, String?> {
        val hdFilmProvider = _providers.value.firstOrNull {
            it.isEnabled && (
                it.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                    repository.resolveProviderUrl(it).contains("hdfilmcehennemi", ignoreCase = true)
                )
        } ?: repository.getHdFilmCehennemiProvider()

        val queries = ProviderContentMatcher.buildSearchQueries(title, originalTitle)
        val collected = mutableListOf<ContentItem>()
        var cloudflareUrl: String? = null

        for (query in queries) {
            val searchRes = repository.searchProvider(hdFilmProvider, query)
            val cf = searchRes.exceptionOrNull()?.message
                ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                ?.substringAfter("CLOUDFLARE_REQUIRED:")
            if (cloudflareUrl == null && !cf.isNullOrBlank()) {
                cloudflareUrl = cf
            }
            val matches = searchRes.getOrNull().orEmpty()
            collected.addAll(matches)

            val directHit = ProviderContentMatcher.findBestMatch(
                candidates = collected.distinctBy { it.detailUrl },
                title = title,
                originalTitle = originalTitle,
                year = year,
                expectSeries = expectSeries
            )
            if (directHit != null) {
                return directHit.detailUrl to null
            }
        }
        return null to cloudflareUrl
    }

    private fun formatStreamError(rawMessage: String): String {
        return when {
            rawMessage.startsWith("NO_VIDEO_AVAILABLE:") ->
                rawMessage.removePrefix("NO_VIDEO_AVAILABLE:").trim()
                    .ifBlank { "Bu içerik için henüz oynatılabilir video kaynağı bulunmuyor." }
            rawMessage.isBlank() ->
                "Doğrudan video akışı alınamadı. Lütfen daha sonra tekrar deneyin."
            else ->
                "Video akışı açılamadı: $rawMessage"
        }
    }

    private suspend fun extractAndPlayDirect(
        pageUrl: String,
        providerName: String,
        displayTitle: String,
        allowWebFallback: Boolean = false,
        retryAction: () -> Unit
    ) {
        val result = repository.extractEpisodeStream(pageUrl)
        result.onSuccess { media ->
            _isExtractingStream.value = false
            _sniffingPageUrl.value = null
            _playingWebPage.value = null
            _playingMedia.value = media.copy(
                title = displayTitle,
                category = providerName
            )
        }.onFailure { err ->
            val msg = err.message.orEmpty()
            if (msg.startsWith("CLOUDFLARE_REQUIRED:")) {
                pendingRetryAction = retryAction
                _cloudflareUrlToResolve.value = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                _isExtractingStream.value = false
            } else if (allowWebFallback && !msg.startsWith("NO_VIDEO_AVAILABLE:")) {
                _isExtractingStream.value = false
                _playingWebPage.value = displayTitle to pageUrl
            } else {
                _isExtractingStream.value = false
                _playingWebPage.value = null
                _streamExtractError.value = formatStreamError(msg)
            }
        }
    }

    fun playEpisode(episode: Episode) {
        viewModelScope.launch {
            _isExtractingStream.value = true
            _streamExtractError.value = null
            _playingWebPage.value = null
            val detail = _selectedContentDetail.value
            val title = detail?.title?.let {
                if (episode.title.equals("OYNAT", ignoreCase = true) ||
                    episode.title.equals(it, ignoreCase = true) ||
                    episode.title.isBlank()
                ) {
                    it
                } else {
                    "$it - ${episode.title}"
                }
            } ?: episode.title.takeUnless { it.equals("OYNAT", ignoreCase = true) } ?: "Video"
            _currentPlayingEpisodeTitle.value = title
            android.util.Log.d("FalconTV", "playEpisode started for: $title, url: ${episode.url}")

            if (episode.url.startsWith("tmdb://")) {
                val searchTitle = detail?.title ?: episode.title
                val originalTitle = detail?.originalTitle.orEmpty()
                val year = detail?.year.orEmpty()
                val isTv = episode.url.startsWith("tmdb://tv/")
                val tmdbId = episode.url.substringAfter("tmdb://").substringAfter("/").substringBefore("?")
                val cacheKey = "${if (isTv) "tv" else "movie"}:$tmdbId"

                // 1. PRIORITY DIRECT SOURCE: https://www.hdfilmcehennemi.nl/
                var hdFilmUrl = tmdbHdFilmMatchCache[cacheKey]
                var hdFilmCfUrl: String? = null
                if (hdFilmUrl.isNullOrBlank()) {
                    val (matched, cf) = findHdFilmCehennemiMatch(searchTitle, originalTitle, year, isTv)
                    hdFilmUrl = matched
                    hdFilmCfUrl = cf
                    if (!matched.isNullOrBlank()) {
                        tmdbHdFilmMatchCache[cacheKey] = matched
                    }
                }

                if (!hdFilmUrl.isNullOrBlank()) {
                    if (!isTv) {
                        android.util.Log.d("FalconTV", "Direct TMDb -> HDFilmCehennemi movie playback: $hdFilmUrl")
                        extractAndPlayDirect(hdFilmUrl, "HdFilmCehennemi", title) { playEpisode(episode) }
                        return@launch
                    } else {
                        val seasonNumber = Regex("""season=(\d+)""").find(episode.url)?.groupValues?.get(1)
                        val episodeNumber = Regex("""episode=(\d+)""").find(episode.url)?.groupValues?.get(1)
                        val episodeCode = "S${seasonNumber} B${episodeNumber}"
                        val detailRes = repository.fetchContentDetail(hdFilmUrl)
                        val detailCf = detailRes.exceptionOrNull()?.message
                            ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                            ?.substringAfter("CLOUDFLARE_REQUIRED:")
                        if (!detailCf.isNullOrBlank()) {
                            pendingRetryAction = { playEpisode(episode) }
                            _cloudflareUrlToResolve.value = detailCf
                            _isExtractingStream.value = false
                            return@launch
                        }
                        val matchedEp = detailRes.getOrNull()?.episodes?.firstOrNull {
                            it.episodeCode.replace(" ", "").equals(episodeCode.replace(" ", ""), ignoreCase = true)
                        }
                        if (matchedEp != null) {
                            android.util.Log.d("FalconTV", "Direct TMDb -> HDFilmCehennemi TV episode playback: ${matchedEp.url}")
                            extractAndPlayDirect(matchedEp.url, "HdFilmCehennemi", title) { playEpisode(episode) }
                            return@launch
                        }
                    }
                }

                // 2. FALLBACK: Search remaining enabled site providers
                val hdFilmHost = "hdfilmcehennemi"
                val otherProviders = (repository.getDefaultSiteProviders() + _providers.value)
                    .filter { it.isEnabled }
                    .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }
                    .filterNot {
                        it.name.contains(hdFilmHost, ignoreCase = true) ||
                            repository.resolveProviderUrl(it).contains(hdFilmHost, ignoreCase = true)
                    }

                val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
                val primaryQuery = queries.firstOrNull() ?: searchTitle

                if (isTv) {
                    val seasonNumber = Regex("""season=(\d+)""").find(episode.url)?.groupValues?.get(1)
                    val episodeNumber = Regex("""episode=(\d+)""").find(episode.url)?.groupValues?.get(1)
                    val episodeCode = "S${seasonNumber} B${episodeNumber}"

                    val searchResults = otherProviders.map { provider ->
                        async {
                            val searchRes = repository.searchProvider(provider, primaryQuery)
                            val cfUrl = searchRes.exceptionOrNull()?.message
                                ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                                ?.substringAfter("CLOUDFLARE_REQUIRED:")
                            val matches = searchRes.getOrNull().orEmpty()
                            val show = ProviderContentMatcher.findBestMatch(
                                candidates = matches,
                                title = searchTitle,
                                originalTitle = originalTitle,
                                year = year,
                                expectSeries = true
                            ) ?: return@async null to cfUrl
                            val detailRes = repository.fetchContentDetail(show.detailUrl)
                            val detailCf = detailRes.exceptionOrNull()?.message
                                ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                                ?.substringAfter("CLOUDFLARE_REQUIRED:")
                            val showDetail = detailRes.getOrNull() ?: return@async null to (detailCf ?: cfUrl)
                            val providerEpisode = showDetail.episodes.firstOrNull {
                                it.episodeCode.replace(" ", "").equals(episodeCode.replace(" ", ""), ignoreCase = true)
                            } ?: return@async null to (detailCf ?: cfUrl)
                            ProviderPlaybackOption(provider.name, providerEpisode.url) to null
                        }
                    }.awaitAll()

                    val options = searchResults.mapNotNull { it.first }.distinctBy { it.pageUrl }
                    val firstCloudflareUrl = hdFilmCfUrl ?: searchResults.firstNotNullOfOrNull { it.second }

                    when {
                        options.size == 1 -> {
                            extractAndPlayDirect(options.first().pageUrl, options.first().providerName, title) {
                                playEpisode(episode)
                            }
                        }
                        options.size > 1 -> {
                            _isExtractingStream.value = false
                            _providerPlaybackOptions.value = options
                        }
                        !firstCloudflareUrl.isNullOrBlank() -> {
                            pendingRetryAction = { playEpisode(episode) }
                            _cloudflareUrlToResolve.value = firstCloudflareUrl
                            _isExtractingStream.value = false
                        }
                        else -> {
                            _isExtractingStream.value = false
                            _streamExtractError.value = "Bu bölüm için oynatılabilir kaynak bulunamadı."
                        }
                    }
                    return@launch
                }

                val movieResults = otherProviders.map { prov ->
                    async {
                        val searchRes = repository.searchProvider(prov, primaryQuery)
                        val cfUrl = searchRes.exceptionOrNull()?.message
                            ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                            ?.substringAfter("CLOUDFLARE_REQUIRED:")
                        val matches = searchRes.getOrNull().orEmpty()
                        val matchedItem = ProviderContentMatcher.findBestMatch(
                            candidates = matches,
                            title = searchTitle,
                            originalTitle = originalTitle,
                            year = year,
                            expectSeries = false
                        )
                        val option = matchedItem?.let {
                            ProviderPlaybackOption(prov.name, it.detailUrl)
                        }
                        option to cfUrl
                    }
                }.awaitAll()

                val options = movieResults.mapNotNull { it.first }.distinctBy { it.pageUrl }
                val firstCloudflareUrl = hdFilmCfUrl ?: movieResults.firstNotNullOfOrNull { it.second }

                when {
                    options.size == 1 -> {
                        extractAndPlayDirect(options.first().pageUrl, options.first().providerName, title) {
                            playEpisode(episode)
                        }
                    }
                    options.size > 1 -> {
                        _isExtractingStream.value = false
                        _providerPlaybackOptions.value = options
                    }
                    !firstCloudflareUrl.isNullOrBlank() -> {
                        pendingRetryAction = { playEpisode(episode) }
                        _cloudflareUrlToResolve.value = firstCloudflareUrl
                        _isExtractingStream.value = false
                    }
                    else -> {
                        _isExtractingStream.value = false
                        _streamExtractError.value = "Video kaynağı bulunamadı."
                    }
                }
                return@launch
            }

            extractAndPlayDirect(
                pageUrl = episode.url,
                providerName = _activeProvider.value?.name ?: "Video",
                displayTitle = title
            ) { playEpisode(episode) }
        }
    }

    fun dismissProviderPlaybackOptions() {
        _providerPlaybackOptions.value = null
        _isExtractingStream.value = false
    }

    fun playFromProvider(option: ProviderPlaybackOption) {
        _providerPlaybackOptions.value = null
        val episodeTitle = _currentPlayingEpisodeTitle.value.ifBlank { "Video" }
        viewModelScope.launch {
            _isExtractingStream.value = true
            _streamExtractError.value = null
            _playingWebPage.value = null
            extractAndPlayDirect(
                pageUrl = option.pageUrl,
                providerName = option.providerName,
                displayTitle = episodeTitle,
                allowWebFallback = false
            ) { playFromProvider(option) }
        }
    }

    fun onStreamDetectedBySniffer(streamUrl: String, cookieHeader: String?) {
        val pageUrl = _sniffingPageUrl.value
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _playingWebPage.value = null

        val headers = mutableMapOf<String, String>()
        cookieHeader?.let { headers["Cookie"] = it }
        pageUrl?.let { headers["Referer"] = it }

        _playingWebPage.value = null
        _playingMedia.value = MediaItem(
            title = _currentPlayingEpisodeTitle.value.ifBlank { "Video" },
            streamUrl = streamUrl,
            headers = headers,
            referer = pageUrl
        )
    }

    fun onCloudflareResolved(cookie: String, userAgent: String, html: String? = null) {
        val resolvedUrl = _cloudflareUrlToResolve.value
        repository.updateCloudflareCredentials(cookie, userAgent, html, resolvedUrl)
        _cloudflareUrlToResolve.value = null
        pendingRetryAction?.invoke()
        pendingRetryAction = null
    }

    fun dismissCloudflareDialog() {
        _cloudflareUrlToResolve.value = null
        pendingRetryAction = null
        if (_catalogState.value is CatalogUiState.Loading) {
            _catalogState.value = CatalogUiState.Error("Cloudflare doğrulaması iptal edildi.")
        } else {
            _streamExtractError.value = "Cloudflare doğrulaması iptal edildi."
        }
        _isLoadingDetail.value = false
        cancelExtraction()
    }

    fun switchStreamSource(option: StreamSourceOption, resumePositionMs: Long) {
        val current = _playingMedia.value ?: return
        if (_isSwitchingSource.value || option.id == current.activeSourceId) return

        viewModelScope.launch {
            _isSwitchingSource.value = true
            val result = repository.extractStreamForSourceOption(option, current.sourceOptions)
            result.onSuccess { newMedia ->
                _playingMedia.value = newMedia.copy(
                    title = current.title,
                    category = "${current.category.substringBefore(" • ")} • ${option.languageLabel}",
                    startPositionMs = resumePositionMs.coerceAtLeast(0L)
                )
            }
            _isSwitchingSource.value = false
        }
    }

    fun dismissPlayer() {
        _playingMedia.value = null
        _playingWebPage.value = null
        _isSwitchingSource.value = false
        _streamExtractError.value = null
        cancelExtraction()
    }

    fun dismissWebPlayer() {
        _playingWebPage.value = null
    }

    fun clearStreamError() {
        _streamExtractError.value = null
    }

    fun cancelExtraction() {
        _providerPlaybackOptions.value = null
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _cloudflareUrlToResolve.value = null
    }
}
