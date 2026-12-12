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
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.scraper.SiteDomainHelper
import com.example.falcontv.data.tmdb.TmdbClient
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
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

    private val _continueWatchingItems = MutableStateFlow<List<WatchProgress>>(emptyList())
    val continueWatchingItems: StateFlow<List<WatchProgress>> = _continueWatchingItems.asStateFlow()

    private val _watchProgressByEpisodeKey = MutableStateFlow<Map<String, WatchProgress>>(emptyMap())
    val watchProgressByEpisodeKey: StateFlow<Map<String, WatchProgress>> = _watchProgressByEpisodeKey.asStateFlow()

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
    private val inFlightHdFilmMatches = ConcurrentHashMap<String, Deferred<Pair<String?, String?>>>()
    private val tmdbDiziboxMatchCache = ConcurrentHashMap<String, String>()
    private val inFlightDiziboxMatches = ConcurrentHashMap<String, Deferred<Pair<String?, String?>>>()
    private val tmdbHdFilmSeriesDetailCache = ConcurrentHashMap<String, ContentDetail>()
    private val inFlightSeriesDetails = ConcurrentHashMap<String, Deferred<Result<ContentDetail>>>()
    private val preExtractedStreamCache = ConcurrentHashMap<String, Pair<Long, MediaItem>>()
    private var activePreExtractUrl: String? = null
    private var activePreExtractDeferred: Deferred<Result<MediaItem>>? = null
    private var activePlayJob: Job? = null
    private var cachedRepoProviders: List<SiteProvider> = emptyList()
    private var currentContentDetailUrl: String = ""
    private var activeWatchProgressMeta: WatchProgress? = null
    private var pendingResumePositionMs: Long = 0L

    private companion object {
        const val PRE_EXTRACT_CACHE_TTL_MS = 3 * 60 * 1000L
    }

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
        refreshWatchProgress()
        loadAllReposAndCatalogs()
    }

    fun getSavedSourceUrl(): String = repository.getSavedJsonUrl()

    fun refreshSavedRepos() {
        _savedRepositories.value = repository.getSavedRepositories()
    }

    fun refreshFavorites() {
        _favoriteItems.value = repository.getFavoriteItems()
    }

    fun refreshWatchProgress() {
        val all = repository.getAllWatchProgress()
        _watchProgressByEpisodeKey.value = all.associateBy { it.episodeKey }
        _continueWatchingItems.value = repository.getContinueWatchingItems()
    }

    fun onPlaybackProgress(positionMs: Long, durationMs: Long) {
        val meta = activeWatchProgressMeta ?: return
        if (durationMs <= 0L) return
        val updated = meta.copy(
            positionMs = positionMs.coerceIn(0L, durationMs),
            durationMs = durationMs,
            lastWatchedAt = System.currentTimeMillis()
        )
        activeWatchProgressMeta = updated
        repository.saveWatchProgress(updated)
        refreshWatchProgress()
    }

    fun removeContinueWatchingItem(progress: WatchProgress) {
        repository.removeWatchProgressByContentKey(progress.contentKey)
        refreshWatchProgress()
    }

    fun resumeWatchProgress(progress: WatchProgress) {
        activePlayJob?.cancel()
        currentContentDetailUrl = progress.contentDetailUrl
        activeWatchProgressMeta = progress
        pendingResumePositionMs = if (progress.isResumable) progress.positionMs else 0L

        val episode = Episode(
            title = progress.episodeTitle.ifBlank { progress.title },
            url = progress.episodeUrl,
            episodeCode = progress.episodeCode,
            thumbnailUrl = progress.posterUrl
        )

        // Ensure detail metadata (including originalTitle for TMDb matching) is ready before playing
        viewModelScope.launch {
            if (progress.episodeUrl.startsWith("tmdb://")) {
                val isTv = progress.episodeUrl.startsWith("tmdb://tv/")
                val tmdbId = progress.episodeUrl.substringAfter("tmdb://").substringAfter("/").substringBefore("?").toIntOrNull() ?: 0
                var originalTitle = ""
                if (tmdbId > 0) {
                    if (isTv) {
                        tmdbClient.getTvDetails(tmdbId).onSuccess { tv ->
                            originalTitle = tv.originalName.orEmpty()
                        }
                    } else {
                        tmdbClient.getMovieDetails(tmdbId).onSuccess { m ->
                            originalTitle = m.originalTitle.orEmpty()
                        }
                    }
                }
                playEpisodeInternal(
                    episode = episode,
                    overrideTitle = progress.title,
                    overrideOriginalTitle = originalTitle,
                    overrideYear = progress.year,
                    overridePosterUrl = progress.posterUrl,
                    overrideBackdropUrl = progress.backdropUrl,
                    overrideCategory = progress.category,
                    overrideContentDetailUrl = progress.contentDetailUrl,
                    overrideIsSeries = progress.isSeries,
                    startFromBeginning = false
                )
            } else {
                playEpisodeInternal(
                    episode = episode,
                    overrideTitle = progress.title,
                    overrideOriginalTitle = "",
                    overrideYear = progress.year,
                    overridePosterUrl = progress.posterUrl,
                    overrideBackdropUrl = progress.backdropUrl,
                    overrideCategory = progress.category,
                    overrideContentDetailUrl = progress.contentDetailUrl,
                    overrideIsSeries = progress.isSeries,
                    startFromBeginning = false
                )
            }
        }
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
        if (show) {
            refreshManagedProviders()
        }
        _isProviderManagerVisible.value = show
    }

    private fun refreshManagedProviders() {
        val merged = repository.getManagedSiteProviders(cachedRepoProviders)
        _providers.value = merged
        val currentActive = _activeProvider.value
        if (currentActive != null) {
            _activeProvider.value = merged.firstOrNull {
                it.name.equals(currentActive.name, ignoreCase = true) ||
                    it.id == currentActive.id
            } ?: currentActive
        }
    }

    private fun clearProviderMatchCaches() {
        tmdbHdFilmMatchCache.clear()
        tmdbDiziboxMatchCache.clear()
        tmdbHdFilmSeriesDetailCache.clear()
        preExtractedStreamCache.clear()
        cancelPreExtraction()
    }

    fun updateProviderDomain(provider: SiteProvider, userInput: String): Boolean {
        val updated = repository.updateProviderDomain(provider, userInput) ?: return false
        clearProviderMatchCaches()
        refreshManagedProviders()
        if (_activeProvider.value?.name.equals(updated.name, ignoreCase = true)) {
            _activeProvider.value = updated
        }
        return true
    }

    fun resetProviderDomain(provider: SiteProvider) {
        repository.resetProviderDomain(provider)
        clearProviderMatchCaches()
        refreshManagedProviders()
    }

    fun hasProviderDomainOverride(provider: SiteProvider): Boolean =
        repository.hasDomainOverride(provider)

    fun setProviderEnabled(provider: SiteProvider, enabled: Boolean) {
        repository.setProviderEnabled(provider, enabled)
        clearProviderMatchCaches()
        refreshManagedProviders()
    }

    fun addCustomSiteProvider(name: String, rawUrl: String): Boolean {
        val added = repository.addCustomSiteProvider(name, rawUrl) ?: return false
        clearProviderMatchCaches()
        refreshManagedProviders()
        android.util.Log.d("FalconTV", "Added custom site provider: ${added.name} -> ${added.mainUrl}")
        return true
    }

    fun removeCustomSiteProvider(provider: SiteProvider) {
        repository.removeCustomSiteProvider(provider)
        clearProviderMatchCaches()
        refreshManagedProviders()
    }

    fun resolveProviderDisplayHost(provider: SiteProvider): String =
        SiteDomainHelper.extractHostDisplay(repository.resolveProviderUrl(provider))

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
            
            // 1. Önce varsayılan + kullanıcı özel sitelerini hemen yükle, ardından depoları ekle
            refreshManagedProviders()
            val allProviders = mutableListOf<SiteProvider>()
            val repos = repository.getSavedRepositories()
            val providerDeferreds = repos.map { repo ->
                async { repository.fetchProviders(repo.url) }
            }
            providerDeferreds.awaitAll().forEach { res ->
                res.onSuccess { allProviders.addAll(it) }
            }
            cachedRepoProviders = allProviders.distinctBy { it.mainUrl }
            refreshManagedProviders()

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
            currentContentDetailUrl = contentItem.detailUrl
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

                // Pre-resolve HDFilmCehennemi (+ Dizibox for TV series) in parallel while the user
                // views the details so playback starts quickly and both sources are ready in-player.
                if (tmdbId > 0) {
                    val cacheKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
                    viewModelScope.launch {
                        val (matchedUrl, _) = getOrStartHdFilmMatch(cacheKey, title, originalTitle, year, isTv)
                        if (!matchedUrl.isNullOrBlank()) {
                            if (!isTv) {
                                startPreExtraction(matchedUrl)
                            } else {
                                startPreFetchSeriesDetail(matchedUrl)
                            }
                        }
                    }
                    if (isTv) {
                        viewModelScope.launch {
                            val (diziboxUrl, _) = getOrStartDiziboxMatch(cacheKey, title, originalTitle, year)
                            if (!diziboxUrl.isNullOrBlank()) {
                                startPreFetchSeriesDetail(diziboxUrl)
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

                // Pre-extract direct movie stream in background while user views the detail screen
                if (!detectedIsSeries && finalDetail.episodes.size == 1) {
                    val movieEpisodeUrl = finalDetail.episodes.first().url
                    if (movieEpisodeUrl.startsWith("http")) {
                        startPreExtraction(movieEpisodeUrl)
                    }
                }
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
        if (!_isExtractingStream.value && _playingMedia.value == null) {
            cancelPreExtraction()
        }
        cancelExtraction()
    }

    private fun startPreExtraction(pageUrl: String) {
        if (!pageUrl.startsWith("http")) return
        val cached = preExtractedStreamCache[pageUrl]
        if (cached != null && (System.currentTimeMillis() - cached.first) < PRE_EXTRACT_CACHE_TTL_MS) {
            return
        }
        if (activePreExtractUrl == pageUrl && activePreExtractDeferred?.isActive == true) {
            return
        }
        cancelPreExtraction()
        activePreExtractUrl = pageUrl
        activePreExtractDeferred = viewModelScope.async {
            val result = repository.extractEpisodeStream(pageUrl)
            result.onSuccess { media ->
                preExtractedStreamCache[pageUrl] = System.currentTimeMillis() to media
            }
            result
        }
    }

    private fun cancelPreExtraction() {
        activePreExtractDeferred?.cancel()
        activePreExtractDeferred = null
        activePreExtractUrl = null
    }

    private fun startPreFetchSeriesDetail(seriesUrl: String) {
        if (!seriesUrl.startsWith("http")) return
        if (tmdbHdFilmSeriesDetailCache.containsKey(seriesUrl)) return
        viewModelScope.launch {
            getOrFetchSeriesDetail(seriesUrl)
        }
    }

    private suspend fun getOrFetchSeriesDetail(seriesUrl: String): Result<ContentDetail> {
        tmdbHdFilmSeriesDetailCache[seriesUrl]?.let { return Result.success(it) }
        val deferred = inFlightSeriesDetails.computeIfAbsent(seriesUrl) {
            viewModelScope.async {
                val res = repository.fetchContentDetail(seriesUrl)
                res.onSuccess { detail ->
                    tmdbHdFilmSeriesDetailCache[seriesUrl] = detail
                }
                res
            }
        }
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } finally {
            inFlightSeriesDetails.remove(seriesUrl, deferred)
        }
    }

    private suspend fun getOrStartHdFilmMatch(
        cacheKey: String,
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean
    ): Pair<String?, String?> {
        tmdbHdFilmMatchCache[cacheKey]?.let { return it to null }
        val deferred = inFlightHdFilmMatches.computeIfAbsent(cacheKey) {
            viewModelScope.async {
                val match = findHdFilmCehennemiMatch(title, originalTitle, year, expectSeries)
                if (!match.first.isNullOrBlank()) {
                    tmdbHdFilmMatchCache[cacheKey] = match.first!!
                }
                match
            }
        }
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } finally {
            inFlightHdFilmMatches.remove(cacheKey, deferred)
        }
    }

    private suspend fun findHdFilmCehennemiMatch(
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean
    ): Pair<String?, String?> {
        val hdFilmProvider = repository.getHdFilmCehennemiProvider()
        if (!hdFilmProvider.isEnabled) return null to null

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

    private suspend fun getOrStartDiziboxMatch(
        cacheKey: String,
        title: String,
        originalTitle: String,
        year: String
    ): Pair<String?, String?> {
        tmdbDiziboxMatchCache[cacheKey]?.let { return it to null }
        val deferred = inFlightDiziboxMatches.computeIfAbsent(cacheKey) {
            viewModelScope.async {
                val match = findDiziboxMatch(title, originalTitle, year)
                if (!match.first.isNullOrBlank()) {
                    tmdbDiziboxMatchCache[cacheKey] = match.first!!
                }
                match
            }
        }
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } finally {
            inFlightDiziboxMatches.remove(cacheKey, deferred)
        }
    }

    private suspend fun findDiziboxMatch(
        title: String,
        originalTitle: String,
        year: String
    ): Pair<String?, String?> {
        val diziboxProvider = repository.getDiziboxProvider()
        if (!diziboxProvider.isEnabled) return null to null

        val queries = ProviderContentMatcher.buildSearchQueries(title, originalTitle)
        val collected = mutableListOf<ContentItem>()
        var cloudflareUrl: String? = null

        for (query in queries) {
            val searchRes = repository.searchProvider(diziboxProvider, query)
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
                expectSeries = true
            )
            if (directHit != null) {
                return directHit.detailUrl to null
            }
        }
        return null to cloudflareUrl
    }

    private suspend fun resolveTvEpisodeFromSeries(
        seriesUrl: String,
        episodeCode: String
    ): Pair<String?, String?> {
        val detailRes = getOrFetchSeriesDetail(seriesUrl)
        val detailCf = detailRes.exceptionOrNull()?.message
            ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
            ?.substringAfter("CLOUDFLARE_REQUIRED:")
        if (!detailCf.isNullOrBlank()) {
            return null to detailCf
        }
        val matchedEp = detailRes.getOrNull()?.episodes?.firstOrNull {
            it.episodeCode.replace(" ", "").equals(episodeCode.replace(" ", ""), ignoreCase = true)
        }
        return matchedEp?.url to null
    }

    private fun attachUnifiedSourceOption(
        option: StreamSourceOption,
        expectedTitle: String,
        currentProviderFallback: String
    ) {
        val current = _playingMedia.value ?: return
        if (current.title != expectedTitle) return

        val normalizedNewUrl = option.embedUrl.trimEnd('/')
        val existingOptions = if (current.sourceOptions.isNotEmpty()) {
            current.sourceOptions.map { existing ->
                if (existing.providerName.isBlank()) {
                    existing.copy(providerName = currentProviderFallback)
                } else {
                    existing
                }
            }
        } else {
            val activeUrl = current.referer?.takeIf { it.startsWith("http") } ?: current.streamUrl
            listOf(
                StreamSourceOption(
                    id = current.activeSourceId ?: "primary_${activeUrl.hashCode()}",
                    label = "Varsayılan Kaynak",
                    languageLabel = "Varsayılan",
                    embedUrl = activeUrl,
                    referer = current.referer,
                    providerName = currentProviderFallback,
                    isEpisodePage = activeUrl.startsWith("http") &&
                        !activeUrl.contains(".m3u8", ignoreCase = true) &&
                        !activeUrl.contains(".mp4", ignoreCase = true)
                )
            )
        }

        val alreadyPresent = existingOptions.any {
            it.id == option.id ||
                (it.providerName.equals(option.providerName, ignoreCase = true) &&
                    it.embedUrl.trimEnd('/').equals(normalizedNewUrl, ignoreCase = true))
        }
        if (alreadyPresent) return

        val activeId = current.activeSourceId ?: existingOptions.firstOrNull()?.id
        _playingMedia.value = current.copy(
            sourceOptions = existingOptions + option,
            activeSourceId = activeId
        )
    }

    /**
     * Searches InatBox, user-added custom sites, and other enabled real-URL web providers in parallel
     * in the background and live-merges any matching movie or TV episode into the active player's
     * unified source selector with zero startup delay.
     */
    private fun launchCustomSiteUnifiedSources(
        searchTitle: String,
        originalTitle: String,
        year: String,
        isTv: Boolean,
        episodeCode: String,
        expectedTitle: String,
        currentProviderFallback: String
    ) {
        val secondarySites = repository.getManagedSiteProviders(_providers.value)
            .filter { prov ->
                val resolved = repository.resolveProviderUrl(prov)
                val isInat = repository.isInatBoxProvider(prov)
                val isHdFilm = prov.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                    resolved.contains("hdfilmcehennemi", ignoreCase = true)
                val isDizibox = !isInat && (
                    prov.name.equals("Dizibox", ignoreCase = true) ||
                        (resolved.contains("dizibox", ignoreCase = true) && !resolved.contains("diziboxen", ignoreCase = true))
                    )
                val isPlaylist = SiteDomainHelper.isDirectPlaylistUrl(resolved)
                prov.isEnabled && !isHdFilm && !isDizibox && !isPlaylist
            }
            .sortedByDescending { prov ->
                when {
                    repository.isInatBoxProvider(prov) -> 3
                    prov.isCustom -> 2
                    repository.hasDomainOverride(prov) -> 1
                    else -> 0
                }
            }
            .take(8)

        if (secondarySites.isEmpty()) return

        val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
        val primaryQuery = queries.firstOrNull() ?: searchTitle

        secondarySites.forEach { provider ->
            viewModelScope.launch {
                try {
                    val isInat = repository.isInatBoxProvider(provider)
                    val queryList = if (isInat) queries else listOf(primaryQuery)
                    val collected = mutableListOf<ContentItem>()
                    var best: ContentItem? = null

                    for (q in queryList) {
                        val searchRes = repository.searchProvider(provider, q)
                        val matches = searchRes.getOrNull().orEmpty()
                        collected.addAll(matches)
                        best = ProviderContentMatcher.findBestMatch(
                            candidates = collected.distinctBy { it.detailUrl },
                            title = searchTitle,
                            originalTitle = originalTitle,
                            year = year,
                            expectSeries = isTv
                        )
                        if (best != null) break
                    }
                    val matched = best ?: return@launch

                    val targetPageUrl = if (isTv) {
                        resolveTvEpisodeFromSeries(matched.detailUrl, episodeCode).first
                    } else {
                        matched.detailUrl
                    } ?: return@launch

                    val labelText = if (isInat) {
                        "InatBox • ${matched.category.ifBlank { "Yayın" }}"
                    } else {
                        val hostLabel = SiteDomainHelper.extractHostDisplay(targetPageUrl)
                        "Otomatik Kaynak • $hostLabel"
                    }
                    attachUnifiedSourceOption(
                        option = StreamSourceOption(
                            id = "site_${provider.name.hashCode()}_${targetPageUrl.hashCode()}",
                            label = labelText,
                            languageLabel = if (isInat) "Dublaj / Altyazı" else provider.name,
                            embedUrl = targetPageUrl,
                            referer = targetPageUrl,
                            providerName = provider.name,
                            isEpisodePage = true
                        ),
                        expectedTitle = expectedTitle,
                        currentProviderFallback = currentProviderFallback
                    )
                } catch (_: Exception) {
                    // Non-blocking enrichment: ignore unreachable sites quietly
                }
            }
        }
    }

    private fun handleDirectExtractionFailure(
        err: Throwable,
        pageUrl: String,
        displayTitle: String,
        allowWebFallback: Boolean,
        retryAction: () -> Unit
    ) {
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
        deferFailureHandling: Boolean = false,
        retryAction: () -> Unit
    ): Result<MediaItem> {
        val cached = preExtractedStreamCache[pageUrl]
        val result: Result<MediaItem> = when {
            cached != null && (System.currentTimeMillis() - cached.first) < PRE_EXTRACT_CACHE_TTL_MS -> {
                android.util.Log.d("FalconTV", "Using pre-extracted stream cache (instant launch): $pageUrl")
                Result.success(cached.second)
            }
            activePreExtractUrl == pageUrl && activePreExtractDeferred != null -> {
                val pending = activePreExtractDeferred!!
                android.util.Log.d("FalconTV", "Joining in-flight pre-extraction: $pageUrl")
                val awaited = try {
                    pending.await()
                } catch (_: CancellationException) {
                    repository.extractEpisodeStream(pageUrl)
                }
                if (activePreExtractDeferred === pending) {
                    activePreExtractDeferred = null
                    activePreExtractUrl = null
                }
                if (awaited.isFailure) {
                    preExtractedStreamCache.remove(pageUrl)
                }
                awaited
            }
            else -> {
                preExtractedStreamCache.remove(pageUrl)
                repository.extractEpisodeStream(pageUrl).also { res ->
                    res.onSuccess { media ->
                        preExtractedStreamCache[pageUrl] = System.currentTimeMillis() to media
                    }
                }
            }
        }

        result.onSuccess { media ->
            _isExtractingStream.value = false
            _sniffingPageUrl.value = null
            _playingWebPage.value = null
            val taggedOptions = media.sourceOptions.map { opt ->
                if (opt.providerName.isBlank()) opt.copy(providerName = providerName) else opt
            }
            val resumeMs = pendingResumePositionMs.coerceAtLeast(0L)
            _playingMedia.value = media.copy(
                title = displayTitle,
                category = providerName,
                sourceOptions = taggedOptions,
                startPositionMs = resumeMs
            )
        }.onFailure { err ->
            if (!deferFailureHandling) {
                handleDirectExtractionFailure(err, pageUrl, displayTitle, allowWebFallback, retryAction)
            }
        }
        return result
    }

    fun playEpisode(episode: Episode, startFromBeginning: Boolean = false) {
        val detail = _selectedContentDetail.value
        playEpisodeInternal(
            episode = episode,
            overrideTitle = detail?.title.orEmpty(),
            overrideOriginalTitle = detail?.originalTitle.orEmpty(),
            overrideYear = detail?.year.orEmpty(),
            overridePosterUrl = detail?.posterUrl.orEmpty(),
            overrideBackdropUrl = detail?.backdropUrl.orEmpty(),
            overrideCategory = detail?.category.orEmpty(),
            overrideContentDetailUrl = currentContentDetailUrl,
            overrideIsSeries = detail?.isSeries ?: episode.url.startsWith("tmdb://tv/"),
            startFromBeginning = startFromBeginning
        )
    }

    private fun playEpisodeInternal(
        episode: Episode,
        overrideTitle: String,
        overrideOriginalTitle: String,
        overrideYear: String,
        overridePosterUrl: String,
        overrideBackdropUrl: String,
        overrideCategory: String,
        overrideContentDetailUrl: String,
        overrideIsSeries: Boolean,
        startFromBeginning: Boolean
    ) {
        activePlayJob?.cancel()
        activePlayJob = viewModelScope.launch {
            _isExtractingStream.value = true
            _streamExtractError.value = null
            _playingWebPage.value = null

            val baseTitle = overrideTitle.ifBlank {
                episode.title.takeUnless { it.equals("OYNAT", ignoreCase = true) } ?: "Video"
            }
            val title = if (overrideTitle.isNotBlank()) {
                if (episode.title.equals("OYNAT", ignoreCase = true) ||
                    episode.title.equals(overrideTitle, ignoreCase = true) ||
                    episode.title.isBlank()
                ) {
                    overrideTitle
                } else {
                    "$overrideTitle - ${episode.title}"
                }
            } else {
                baseTitle
            }

            // Prepare watch progress tracking & auto-resume position
            val episodeKey = WatchProgressHelper.normalizeEpisodeKey(episode.url)
            val contentKey = WatchProgressHelper.extractContentKey(episode.url, overrideContentDetailUrl)
            val savedProgress = if (startFromBeginning) null else repository.getWatchProgressForEpisode(episode.url)
            pendingResumePositionMs = if (savedProgress?.isResumable == true) savedProgress.positionMs else 0L
            activeWatchProgressMeta = WatchProgress(
                episodeKey = episodeKey,
                contentKey = contentKey,
                title = baseTitle,
                episodeTitle = if (overrideIsSeries) episode.title else "",
                episodeCode = episode.episodeCode,
                episodeUrl = episode.url,
                contentDetailUrl = overrideContentDetailUrl.ifBlank { episode.url },
                posterUrl = overridePosterUrl.ifBlank { episode.thumbnailUrl },
                backdropUrl = overrideBackdropUrl.ifBlank { overridePosterUrl },
                category = overrideCategory,
                year = overrideYear,
                isSeries = overrideIsSeries,
                positionMs = pendingResumePositionMs,
                durationMs = savedProgress?.durationMs ?: 0L
            )

            _currentPlayingEpisodeTitle.value = title
            android.util.Log.d(
                "FalconTV",
                "playEpisode started for: $title, url: ${episode.url}, resumeMs=$pendingResumePositionMs"
            )

            if (episode.url.startsWith("tmdb://")) {
                val searchTitle = overrideTitle.ifBlank { episode.title }
                val originalTitle = overrideOriginalTitle
                val year = overrideYear
                val isTv = episode.url.startsWith("tmdb://tv/")
                val tmdbId = episode.url.substringAfter("tmdb://").substringAfter("/").substringBefore("?")
                val cacheKey = "${if (isTv) "tv" else "movie"}:$tmdbId"

                val seasonNumber = if (isTv) Regex("""season=(\d+)""").find(episode.url)?.groupValues?.get(1) else null
                val episodeNumber = if (isTv) Regex("""episode=(\d+)""").find(episode.url)?.groupValues?.get(1) else null
                val episodeCode = if (isTv) "S${seasonNumber} B${episodeNumber}" else ""

                // Start Dizibox lookup in parallel for TV series so it NEVER delays HDFilmCehennemi startup,
                // yet merges into the in-player unified source menu and acts as instant automatic fallback.
                val diziboxEpisodeDeferred: Deferred<Pair<String?, String?>>? = if (isTv) {
                    async {
                        val (diziboxUrl, diziboxCf) = getOrStartDiziboxMatch(
                            cacheKey = cacheKey,
                            title = searchTitle,
                            originalTitle = originalTitle,
                            year = year
                        )
                        if (!diziboxUrl.isNullOrBlank()) {
                            val (epUrl, epCf) = resolveTvEpisodeFromSeries(diziboxUrl, episodeCode)
                            epUrl to (epCf ?: diziboxCf)
                        } else {
                            null to diziboxCf
                        }
                    }
                } else {
                    null
                }

                // 1. PRIORITY DIRECT SOURCE: https://www.hdfilmcehennemi.nl/
                // Joins any in-flight background match started when the detail sheet opened.
                val (hdFilmUrl, hdFilmCfUrl) = getOrStartHdFilmMatch(
                    cacheKey = cacheKey,
                    title = searchTitle,
                    originalTitle = originalTitle,
                    year = year,
                    expectSeries = isTv
                )

                var hdFilmDetailCfUrl: String? = null
                if (!hdFilmUrl.isNullOrBlank()) {
                    if (!isTv) {
                        android.util.Log.d("FalconTV", "Direct TMDb -> HDFilmCehennemi movie playback: $hdFilmUrl")
                        val movieRes = extractAndPlayDirect(hdFilmUrl, "HdFilmCehennemi", title) { playEpisode(episode) }
                        if (movieRes.isSuccess) {
                            launchCustomSiteUnifiedSources(
                                searchTitle = searchTitle,
                                originalTitle = originalTitle,
                                year = year,
                                isTv = false,
                                episodeCode = "",
                                expectedTitle = title,
                                currentProviderFallback = "HdFilmCehennemi"
                            )
                        }
                        return@launch
                    } else {
                        val (matchedEpUrl, detailCf) = resolveTvEpisodeFromSeries(hdFilmUrl, episodeCode)
                        hdFilmDetailCfUrl = detailCf
                        if (!matchedEpUrl.isNullOrBlank()) {
                            android.util.Log.d("FalconTV", "Direct TMDb -> HDFilmCehennemi TV episode playback: $matchedEpUrl")
                            val hdPlayResult = extractAndPlayDirect(
                                pageUrl = matchedEpUrl,
                                providerName = "HdFilmCehennemi",
                                displayTitle = title,
                                deferFailureHandling = true
                            ) { playEpisode(episode) }

                            if (hdPlayResult.isSuccess) {
                                // Live-merge Dizibox + enabled custom sites into the unified in-player selector
                                viewModelScope.launch {
                                    val diziboxEpUrl = try {
                                        diziboxEpisodeDeferred?.await()?.first
                                    } catch (_: Exception) {
                                        null
                                    }
                                    if (!diziboxEpUrl.isNullOrBlank()) {
                                        android.util.Log.d("FalconTV", "Merged Dizibox unified source into player: $diziboxEpUrl")
                                        attachUnifiedSourceOption(
                                            option = StreamSourceOption(
                                                id = "dizibox_ep_${diziboxEpUrl.hashCode()}",
                                                label = "Türkçe Altyazılı • DBX Pro",
                                                languageLabel = "Türkçe Altyazılı",
                                                embedUrl = diziboxEpUrl,
                                                referer = diziboxEpUrl,
                                                providerName = "Dizibox",
                                                isEpisodePage = true
                                            ),
                                            expectedTitle = title,
                                            currentProviderFallback = "HdFilmCehennemi"
                                        )
                                    }
                                }
                                launchCustomSiteUnifiedSources(
                                    searchTitle = searchTitle,
                                    originalTitle = originalTitle,
                                    year = year,
                                    isTv = true,
                                    episodeCode = episodeCode,
                                    expectedTitle = title,
                                    currentProviderFallback = "HdFilmCehennemi"
                                )
                                return@launch
                            }

                            // HDFilmCehennemi failed: try Dizibox seamlessly before showing any error/Cloudflare prompt
                            val diziboxEpUrl = diziboxEpisodeDeferred?.await()?.first
                            if (!diziboxEpUrl.isNullOrBlank()) {
                                android.util.Log.d("FalconTV", "HDFilmCehennemi failed, seamless fallback to Dizibox: $diziboxEpUrl")
                                val dbxRes = extractAndPlayDirect(
                                    pageUrl = diziboxEpUrl,
                                    providerName = "Dizibox",
                                    displayTitle = title,
                                    deferFailureHandling = true
                                ) { playEpisode(episode) }
                                if (dbxRes.isSuccess) {
                                    attachUnifiedSourceOption(
                                        option = StreamSourceOption(
                                            id = "hdfilm_ep_${matchedEpUrl.hashCode()}",
                                            label = "Alternatif • HdFilmCehennemi",
                                            languageLabel = "Çift Dil / Altyazılı",
                                            embedUrl = matchedEpUrl,
                                            referer = matchedEpUrl,
                                            providerName = "HdFilmCehennemi",
                                            isEpisodePage = true
                                        ),
                                        expectedTitle = title,
                                        currentProviderFallback = "Dizibox"
                                    )
                                    launchCustomSiteUnifiedSources(
                                        searchTitle = searchTitle,
                                        originalTitle = originalTitle,
                                        year = year,
                                        isTv = true,
                                        episodeCode = episodeCode,
                                        expectedTitle = title,
                                        currentProviderFallback = "Dizibox"
                                    )
                                    return@launch
                                }
                            }

                            hdPlayResult.exceptionOrNull()?.let { err ->
                                handleDirectExtractionFailure(err, matchedEpUrl, title, false) { playEpisode(episode) }
                            }
                            return@launch
                        }
                    }
                }

                // 1B. PARALLEL DIRECT TV SOURCE: https://www.dizibox.live/
                var diziboxCfUrl: String? = null
                if (isTv && diziboxEpisodeDeferred != null) {
                    val (diziboxEpUrl, dbxCf) = diziboxEpisodeDeferred.await()
                    diziboxCfUrl = dbxCf
                    if (!diziboxEpUrl.isNullOrBlank()) {
                        android.util.Log.d("FalconTV", "Direct TMDb -> Dizibox TV episode playback: $diziboxEpUrl")
                        val dbxRes = extractAndPlayDirect(diziboxEpUrl, "Dizibox", title) { playEpisode(episode) }
                        if (dbxRes.isSuccess) {
                            launchCustomSiteUnifiedSources(
                                searchTitle = searchTitle,
                                originalTitle = originalTitle,
                                year = year,
                                isTv = true,
                                episodeCode = episodeCode,
                                expectedTitle = title,
                                currentProviderFallback = "Dizibox"
                            )
                        }
                        return@launch
                    }
                }

                if (!hdFilmDetailCfUrl.isNullOrBlank()) {
                    pendingRetryAction = { playEpisode(episode) }
                    _cloudflareUrlToResolve.value = hdFilmDetailCfUrl
                    _isExtractingStream.value = false
                    return@launch
                }

                // 2. FALLBACK: Search remaining enabled real web providers (InatBox + custom + built-in sites)
                val otherProviders = repository.getManagedSiteProviders(_providers.value)
                    .filter { prov ->
                        val resolvedUrl = repository.resolveProviderUrl(prov)
                        prov.isEnabled && !SiteDomainHelper.isDirectPlaylistUrl(resolvedUrl)
                    }
                    .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }
                    .filterNot {
                        val resolvedUrl = repository.resolveProviderUrl(it)
                        val isInat = repository.isInatBoxProvider(it)
                        it.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                            resolvedUrl.contains("hdfilmcehennemi", ignoreCase = true) ||
                            (isTv && !isInat && (it.name.equals("Dizibox", ignoreCase = true) ||
                                (resolvedUrl.contains("dizibox", ignoreCase = true) && !resolvedUrl.contains("diziboxen", ignoreCase = true))))
                    }
                    .sortedByDescending { prov ->
                        when {
                            repository.isInatBoxProvider(prov) -> 2
                            prov.isCustom -> 1
                            else -> 0
                        }
                    }

                val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
                val primaryQuery = queries.firstOrNull() ?: searchTitle

                if (isTv) {
                    val searchResults = otherProviders.map { provider ->
                        async {
                            val providerQueries = if (repository.isInatBoxProvider(provider)) queries else listOf(primaryQuery)
                            val collected = mutableListOf<ContentItem>()
                            var cfUrl: String? = null
                            var show: ContentItem? = null
                            for (q in providerQueries) {
                                val searchRes = repository.searchProvider(provider, q)
                                if (cfUrl == null) {
                                    cfUrl = searchRes.exceptionOrNull()?.message
                                        ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                                        ?.substringAfter("CLOUDFLARE_REQUIRED:")
                                }
                                collected.addAll(searchRes.getOrNull().orEmpty())
                                show = ProviderContentMatcher.findBestMatch(
                                    candidates = collected.distinctBy { it.detailUrl },
                                    title = searchTitle,
                                    originalTitle = originalTitle,
                                    year = year,
                                    expectSeries = true
                                )
                                if (show != null) break
                            }
                            val matchedShow = show ?: return@async null to cfUrl
                            val detailRes = repository.fetchContentDetail(matchedShow.detailUrl)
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
                    val firstCloudflareUrl = hdFilmCfUrl ?: diziboxCfUrl ?: searchResults.firstNotNullOfOrNull { it.second }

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
                        val providerQueries = if (repository.isInatBoxProvider(prov)) queries else listOf(primaryQuery)
                        val collected = mutableListOf<ContentItem>()
                        var cfUrl: String? = null
                        var matchedItem: ContentItem? = null
                        for (q in providerQueries) {
                            val searchRes = repository.searchProvider(prov, q)
                            if (cfUrl == null) {
                                cfUrl = searchRes.exceptionOrNull()?.message
                                    ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                                    ?.substringAfter("CLOUDFLARE_REQUIRED:")
                            }
                            collected.addAll(searchRes.getOrNull().orEmpty())
                            matchedItem = ProviderContentMatcher.findBestMatch(
                                candidates = collected.distinctBy { it.detailUrl },
                                title = searchTitle,
                                originalTitle = originalTitle,
                                year = year,
                                expectSeries = false
                            )
                            if (matchedItem != null) break
                        }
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
                val providerLabel = option.providerName.ifBlank { current.category.substringBefore(" • ") }
                _playingMedia.value = newMedia.copy(
                    title = current.title,
                    category = "$providerLabel • ${option.languageLabel}",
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
        pendingResumePositionMs = 0L
        cancelExtraction()
    }

    fun dismissWebPlayer() {
        _playingWebPage.value = null
    }

    fun clearStreamError() {
        _streamExtractError.value = null
    }

    fun cancelExtraction() {
        activePlayJob?.cancel()
        activePlayJob = null
        _providerPlaybackOptions.value = null
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _cloudflareUrlToResolve.value = null
    }
}
