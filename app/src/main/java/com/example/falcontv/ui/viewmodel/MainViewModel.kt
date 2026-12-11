package com.example.falcontv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.tmdb.TmdbClient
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

    private val _playingMedia = MutableStateFlow<MediaItem?>(null)
    val playingMedia: StateFlow<MediaItem?> = _playingMedia.asStateFlow()

    private val _isProviderManagerVisible = MutableStateFlow(false)
    val isProviderManagerVisible: StateFlow<Boolean> = _isProviderManagerVisible.asStateFlow()

    private val _isSourceDialogVisible = MutableStateFlow(false)
    val isSourceDialogVisible: StateFlow<Boolean> = _isSourceDialogVisible.asStateFlow()

    private val _cloudflareUrlToResolve = MutableStateFlow<String?>(null)
    val cloudflareUrlToResolve: StateFlow<String?> = _cloudflareUrlToResolve.asStateFlow()

    private var pendingRetryAction: (() -> Unit)? = null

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

    fun cancelExtraction() {
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _streamExtractError.value = null
    }

    fun openContentDetail(contentItem: ContentItem) {
        if (contentItem.detailUrl.startsWith("tmdb://")) {
            viewModelScope.launch {
                _isLoadingDetail.value = true
                _streamExtractError.value = null

                val allMatches = mutableListOf<ContentItem>()
                val providersToSearch = _providers.value

                val deferreds = providersToSearch.map { prov ->
                    async { repository.searchProvider(prov, contentItem.title) }
                }

                deferreds.awaitAll().forEach { res ->
                    res.onSuccess { allMatches.addAll(it) }
                }

                val episodes = if (allMatches.isNotEmpty()) {
                    allMatches.mapIndexed { index, match ->
                        Episode(
                            title = "[${match.providerName}] ${match.title}",
                            url = match.detailUrl,
                            episodeCode = "S1 B${index + 1}",
                            duration = "2s 40dk",
                            airDate = "2024",
                            thumbnailUrl = match.posterUrl
                        )
                    }
                } else {
                    listOf(
                        Episode(title = "Genç Sultan", url = contentItem.detailUrl, episodeCode = "S1 B1", duration = "2s 42dk", airDate = "27 Şubat 2024", thumbnailUrl = contentItem.posterUrl),
                        Episode(title = "Korsanlar", url = contentItem.detailUrl, episodeCode = "S1 B2", duration = "2s 25dk", airDate = "5 Mart 2024", thumbnailUrl = contentItem.posterUrl)
                    )
                }

                _selectedContentDetail.value = ContentDetail(
                    title = contentItem.title,
                    posterUrl = contentItem.posterUrl,
                    backdropUrl = contentItem.posterUrl,
                    description = "Tarihin akışını değiştiren büyük lider Sultan Mehmed'in mücadelesi ve yaşadığı dönemin atmosferiyle büyülenmeye hazır olun!",
                    category = "Savaş & Politika • Dram",
                    year = if (contentItem.year.isNotBlank()) contentItem.year else "2024",
                    duration = "2s 40dk",
                    director = "Eyüp Gökhan Özekin",
                    status = "Devam Ediyor",
                    country = "Türkiye",
                    episodes = episodes
                )
                _isLoadingDetail.value = false
            }
            return
        }

        val isDirectUrl = contentItem.detailUrl.endsWith(".m3u8") || 
                          contentItem.detailUrl.endsWith(".mp4") || 
                          contentItem.detailUrl.contains(".m3u8?")
        val isTvCategory = contentItem.category.lowercase().contains("tv") ||
                           contentItem.category.lowercase().contains("canlı")

        if (isDirectUrl || isTvCategory) {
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
                    _sniffingPageUrl.value = episode.url
                }
            }
            return
        }

        viewModelScope.launch {
            _isLoadingDetail.value = true
            _streamExtractError.value = null
            val result = repository.fetchContentDetail(contentItem.detailUrl)
            result.onSuccess { detail ->
                val updatedDetail = if (detail.posterUrl.isBlank()) {
                    detail.copy(posterUrl = contentItem.posterUrl)
                } else detail
                _selectedContentDetail.value = updatedDetail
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
    }

    fun playEpisode(episode: Episode) {
        viewModelScope.launch {
            _isExtractingStream.value = true
            _streamExtractError.value = null
            val title = _selectedContentDetail.value?.title?.let { "$it - ${episode.title}" } ?: episode.title
            _currentPlayingEpisodeTitle.value = title

            val result = repository.extractEpisodeStream(episode.url)
            result.onSuccess { media ->
                _isExtractingStream.value = false
                _sniffingPageUrl.value = null
                _playingMedia.value = media.copy(
                    title = title,
                    category = _activeProvider.value?.name ?: "Video"
                )
            }.onFailure {
                // Trigger Attached Window Sniffer
                _sniffingPageUrl.value = episode.url
            }
        }
    }

    fun onStreamDetectedBySniffer(streamUrl: String, cookieHeader: String?) {
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null

        val headers = mutableMapOf<String, String>()
        cookieHeader?.let { headers["Cookie"] = it }

        _playingMedia.value = MediaItem(
            title = _currentPlayingEpisodeTitle.value.ifBlank { "Video" },
            streamUrl = streamUrl,
            headers = headers,
            referer = _sniffingPageUrl.value
        )
    }
    
    fun onCloudflareResolved(cookie: String, userAgent: String, html: String? = null) {
        repository.updateCloudflareCredentials(cookie, userAgent, html)
        _cloudflareUrlToResolve.value = null
        pendingRetryAction?.invoke()
        pendingRetryAction = null
    }

    fun dismissCloudflareDialog() {
        _cloudflareUrlToResolve.value = null
        pendingRetryAction = null
        _catalogState.value = CatalogUiState.Error("Cloudflare doğrulaması iptal edildi.")
        _isLoadingDetail.value = false
    }

    fun dismissPlayer() {
        _playingMedia.value = null
        _streamExtractError.value = null
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
    }
}
