package com.example.falcontv.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.falcontv.BuildConfig
import com.example.falcontv.data.cast.CastPlaybackPayload
import com.example.falcontv.data.cast.FalconCastProtocol
import com.example.falcontv.data.model.AccountSheetTab
import com.example.falcontv.data.model.AccountTier
import com.example.falcontv.data.model.AppLanguage
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.AppSettings
import com.example.falcontv.data.model.AppThemeMode
import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentCollection
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DownloadStatus
import com.example.falcontv.data.model.DownloadedItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.EpisodeTrackingHelper
import com.example.falcontv.data.model.GenreCategory
import com.example.falcontv.data.model.HOME_CATEGORY_MAX_PAGES
import com.example.falcontv.data.model.HeroBannerItem
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.HomeCategoryDateHelper
import com.example.falcontv.data.model.HomeCategoryRowState
import com.example.falcontv.data.model.HomeCategoryType
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.PlatformLogoInfo
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.SourceSelectionMode
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.StreamingPlatform
import com.example.falcontv.data.model.SubtitleBackgroundStyle
import com.example.falcontv.data.model.SubtitleEdgeStyle
import com.example.falcontv.data.model.SubtitleFontFamily
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.SubtitlePosition
import com.example.falcontv.data.model.SubtitleStyleDefaults
import com.example.falcontv.data.model.TrackedSeriesRef
import com.example.falcontv.data.model.UnseenNewEpisode
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.model.UserProfileManager
import com.example.falcontv.data.model.UserProfilesState
import com.example.falcontv.data.model.VideoAspectRatio
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.model.getPlatformTransparentLogoRes
import com.example.falcontv.data.model.resolvePlatformLogoModel
import com.example.falcontv.data.notification.NewEpisodeChecker
import com.example.falcontv.data.notification.NewEpisodeNotificationHelper
import com.example.falcontv.data.notification.NewEpisodeWorkScheduler
import com.example.falcontv.data.omdb.OmdbClient
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.parser.EpgSource
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.parser.M3uPlaylistParser
import com.example.falcontv.data.recommendation.HomeCategoryLoader
import com.example.falcontv.data.recommendation.RecommendationEngine
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.repository.RemoteConfigDto
import com.example.falcontv.data.repository.RemoteM3uDto
import com.example.falcontv.data.repository.RemoteSiteSourceDto
import com.example.falcontv.data.scraper.InatBoxScraper
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.scraper.SiteDomainHelper
import com.example.falcontv.data.scraper.StreamPlaybackUtils
import com.example.falcontv.data.subtitle.ExternalSubtitleClient
import com.example.falcontv.data.subtitle.ExternalSubtitleResult
import com.example.falcontv.data.subtitle.SubtitleSearchContext
import com.example.falcontv.data.subtitle.SubtitleSearchLanguage
import com.example.falcontv.data.sync.AccountSyncManager
import com.example.falcontv.data.sync.SyncOutcome
import com.example.falcontv.data.sync.SyncStatusState
import com.example.falcontv.data.tmdb.TmdbClient
import com.example.falcontv.data.tmdb.TmdbMovieDetail
import com.example.falcontv.data.tmdb.resolveMoviePlatformLogo
import com.example.falcontv.data.tmdb.toContentItem
import com.example.falcontv.data.update.AppUpdateHelper
import com.example.falcontv.data.update.AppUpdateManager
import com.example.falcontv.data.update.AppUpdateState
import com.example.falcontv.data.update.UpdateNotificationHelper
import com.example.falcontv.data.update.UpdateWorkScheduler
import com.example.falcontv.ui.player.AdjacentEpisodes
import com.example.falcontv.ui.player.PendingQualityUpgrade
import com.example.falcontv.ui.player.PlaybackRecoveryResult
import com.example.falcontv.ui.player.PlayerLoadingStage
import com.example.falcontv.ui.player.PlayerNetworkPool
import com.example.falcontv.ui.player.PlayerPausedContentInfo
import com.example.falcontv.ui.player.PlayerPlaybackHelper
import com.example.falcontv.ui.player.QualityUpgradeDecision
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

sealed interface CatalogUiState {
    object Loading : CatalogUiState
    data class Success(val items: List<ContentItem>) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

data class ProviderPlaybackOption(
    val providerName: String,
    val pageUrl: String
)

data class DetailLoadingPreview(
    val title: String = "",
    val backdropUrl: String? = null,
    val posterUrl: String = "",
    val detailUrl: String = ""
)

enum class SortOrder(val label: String) {
    DEFAULT("Varsayılan"),
    RATING_DESC("En Yüksek Puan"),
    YEAR_DESC("En Yeni Yıl"),
    TITLE_ASC("A-Z")
}

data class CatalogPaginationState(
    val currentPage: Int = 0,
    val totalPages: Int = Int.MAX_VALUE,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true
)

enum class OriginFilter(val label: String) {
    ALL("Tümü"),
    LOCAL("Yerli"),
    FOREIGN("Yabancı")
}

data class FilterSortState(
    val selectedGenres: Set<Int> = emptySet(),
    val minRating: Double = 0.0,
    val selectedPlatforms: Set<String> = emptySet(),
    val minYear: Int? = null,
    val maxYear: Int? = null,
    val sortOrder: SortOrder = SortOrder.DEFAULT,
    val trDubOnly: Boolean = false,
    val originFilter: OriginFilter = OriginFilter.ALL
) {
    val hasActiveFilters: Boolean
        get() = selectedGenres.isNotEmpty() ||
            minRating > 0.0 ||
            selectedPlatforms.isNotEmpty() ||
            minYear != null ||
            maxYear != null ||
            sortOrder != SortOrder.DEFAULT ||
            trDubOnly ||
            originFilter != OriginFilter.ALL
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MediaRepository(application)
    private val tmdbClient = TmdbClient("b449f32abc0c4d9b7178470eb59fd20e")
    private val omdbClient = OmdbClient(
        defaultApiKey = BuildConfig.OMDB_API_KEY,
        userApiKeyProvider = { repository.getOmdbApiKey() }
    )
    private val externalSubtitleClient = ExternalSubtitleClient()
    private val newEpisodeChecker by lazy { NewEpisodeChecker(application, repository, tmdbClient) }
    private val baselineCheckedSeriesIds = ConcurrentHashMap.newKeySet<String>()
    private var startupEpisodeCheckJob: Job? = null

    private val _unseenNewEpisodes = MutableStateFlow<List<UnseenNewEpisode>>(emptyList())
    val unseenNewEpisodes: StateFlow<List<UnseenNewEpisode>> = _unseenNewEpisodes.asStateFlow()

    private val _savedRepositories = MutableStateFlow<List<SavedRepo>>(emptyList())
    val savedRepositories: StateFlow<List<SavedRepo>> = _savedRepositories.asStateFlow()

    private val _favoriteItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val favoriteItems: StateFlow<List<ContentItem>> = _favoriteItems.asStateFlow()

    private val _savedItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val savedItems: StateFlow<List<ContentItem>> = _savedItems.asStateFlow()

    private val _downloadedItems = MutableStateFlow<List<DownloadedItem>>(emptyList())
    val downloadedItems: StateFlow<List<DownloadedItem>> = _downloadedItems.asStateFlow()

    private val _hiddenItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val hiddenItems: StateFlow<List<ContentItem>> = _hiddenItems.asStateFlow()

    private val _activeMyListSection = MutableStateFlow(MyListSection.SAVED)
    val activeMyListSection: StateFlow<MyListSection> = _activeMyListSection.asStateFlow()

    private val _userAccount = MutableStateFlow(UserAccount())
    val userAccount: StateFlow<UserAccount> = _userAccount.asStateFlow()

    private val profileManager = UserProfileManager(application)
    val profilesState: StateFlow<UserProfilesState> = profileManager.state

    val isKidsModeActive: Boolean
        get() = profileManager.isKidsMode

    private val _isProfileDialogVisible = MutableStateFlow(false)
    val isProfileDialogVisible: StateFlow<Boolean> = _isProfileDialogVisible.asStateFlow()

    private val _kidsContentBlockedNotice = MutableStateFlow<String?>(null)
    val kidsContentBlockedNotice: StateFlow<String?> = _kidsContentBlockedNotice.asStateFlow()

    private val _playbackSettings = MutableStateFlow(PlaybackSettings())
    val playbackSettings: StateFlow<PlaybackSettings> = _playbackSettings.asStateFlow()

    private val _appSettings = MutableStateFlow(AppSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    private val _voiceAssistantSettings = MutableStateFlow(com.example.falcontv.data.model.VoiceAssistantSettings())
    val voiceAssistantSettings: StateFlow<com.example.falcontv.data.model.VoiceAssistantSettings> =
        _voiceAssistantSettings.asStateFlow()

    private val _voiceUiState = MutableStateFlow(com.example.falcontv.data.voice.VoiceUiState())
    val voiceUiState: StateFlow<com.example.falcontv.data.voice.VoiceUiState> = _voiceUiState.asStateFlow()

    private val _voiceListenNonce = MutableStateFlow(0)
    val voiceListenNonce: StateFlow<Int> = _voiceListenNonce.asStateFlow()

    private val _voicePlayerControlEvent = MutableStateFlow<com.example.falcontv.data.voice.VoicePlayerControlEvent?>(null)
    val voicePlayerControlEvent: StateFlow<com.example.falcontv.data.voice.VoicePlayerControlEvent?> =
        _voicePlayerControlEvent.asStateFlow()

    private val aiSettingsRepository by lazy {
        com.example.falcontv.data.repository.AiSettingsRepository(getApplication())
    }
    private val voiceGeminiFallbackService = com.example.falcontv.data.voice.VoiceGeminiFallbackService()
    private var activeVoiceJob: Job? = null

    private val _omdbApiKey = MutableStateFlow("")
    val omdbApiKey: StateFlow<String> = _omdbApiKey.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedDevice>>(emptyList())
    val pairedDevices: StateFlow<List<PairedDevice>> = _pairedDevices.asStateFlow()

    private val syncManager = AccountSyncManager(
        appContext = application.applicationContext,
        repository = repository,
        scope = viewModelScope,
        onDataMerged = { reloadSyncedUserData() },
        isVoiceLanReceiverEnabled = { _voiceAssistantSettings.value.voiceLanBridgeEnabled },
        onIncomingVoiceRemoteCommand = { command, senderName ->
            enqueueIncomingVoiceRemoteCommand(command, senderName)
        }
    )
    private val voiceLanBridge = com.example.falcontv.data.voice.VoiceLanBridge(syncManager)
    val syncStatus: StateFlow<SyncStatusState> = syncManager.syncStatus
    val localPairingCode: StateFlow<String> = syncManager.localPairingCode
    val localSyncAddress: StateFlow<String> = syncManager.localAddressLabel

    private val _accountDialogMode = MutableStateFlow<AccountSheetTab?>(null)
    val accountDialogMode: StateFlow<AccountSheetTab?> = _accountDialogMode.asStateFlow()

    private val _playbackSettingsSection = MutableStateFlow<String?>(null)
    val playbackSettingsSection: StateFlow<String?> = _playbackSettingsSection.asStateFlow()

    private val _appSettingsSection = MutableStateFlow<String?>(null)
    val appSettingsSection: StateFlow<String?> = _appSettingsSection.asStateFlow()

    private val appUpdateManager = AppUpdateManager(application)
    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState.asStateFlow()

    private val _isUpdateDialogVisible = MutableStateFlow(false)
    val isUpdateDialogVisible: StateFlow<Boolean> = _isUpdateDialogVisible.asStateFlow()

    private var updateDownloadJob: Job? = null

    private val _continueWatchingItems = MutableStateFlow<List<WatchProgress>>(emptyList())
    val continueWatchingItems: StateFlow<List<WatchProgress>> = _continueWatchingItems.asStateFlow()

    private val _watchProgressByEpisodeKey = MutableStateFlow<Map<String, WatchProgress>>(emptyMap())
    val watchProgressByEpisodeKey: StateFlow<Map<String, WatchProgress>> = _watchProgressByEpisodeKey.asStateFlow()

    private val _providers = MutableStateFlow<List<SiteProvider>>(emptyList())
    val providers: StateFlow<List<SiteProvider>> = _providers.asStateFlow()

    private val _activeProvider = MutableStateFlow<SiteProvider?>(null)
    val activeProvider: StateFlow<SiteProvider?> = _activeProvider.asStateFlow()

    private val _lastConfigUpdateMillis = MutableStateFlow(0L)
    val lastConfigUpdateMillis: StateFlow<Long> = _lastConfigUpdateMillis.asStateFlow()

    private val _catalogState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _forYouState = MutableStateFlow<CatalogUiState>(CatalogUiState.Success(emptyList()))
    val forYouState: StateFlow<CatalogUiState> = _forYouState.asStateFlow()


    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _isRemoteSearchResult = MutableStateFlow(false)
    val isRemoteSearchResult: StateFlow<Boolean> = _isRemoteSearchResult.asStateFlow()

    private val _searchSimilarItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val searchSimilarItems: StateFlow<List<ContentItem>> = _searchSimilarItems.asStateFlow()

    private val _isLoadingSearchSimilar = MutableStateFlow(false)
    val isLoadingSearchSimilar: StateFlow<Boolean> = _isLoadingSearchSimilar.asStateFlow()

    private var searchJob: Job? = null
    private var searchSimilarJob: Job? = null
    private var cachedActiveCatalogItems: List<ContentItem>? = null

    private val _selectedContentDetail = MutableStateFlow<ContentDetail?>(null)
    val selectedContentDetail: StateFlow<ContentDetail?> = _selectedContentDetail.asStateFlow()

    private val _selectedContentDetailUrl = MutableStateFlow("")
    val selectedContentDetailUrl: StateFlow<String> = _selectedContentDetailUrl.asStateFlow()

    private val _detailSourceScanState = MutableStateFlow(DetailSourceScanState())
    val detailSourceScanState: StateFlow<DetailSourceScanState> = _detailSourceScanState.asStateFlow()

    private val _isLoadingDetail = MutableStateFlow(false)
    val isLoadingDetail: StateFlow<Boolean> = _isLoadingDetail.asStateFlow()

    private val _detailLoadingPreview = MutableStateFlow<DetailLoadingPreview?>(null)
    val detailLoadingPreview: StateFlow<DetailLoadingPreview?> = _detailLoadingPreview.asStateFlow()

    private val _isExtractingStream = MutableStateFlow(false)
    val isExtractingStream: StateFlow<Boolean> = _isExtractingStream.asStateFlow()

    private val _sniffingPageUrl = MutableStateFlow<String?>(null)
    val sniffingPageUrl: StateFlow<String?> = _sniffingPageUrl.asStateFlow()

    private val _currentPlayingEpisodeTitle = MutableStateFlow("")

    private val _currentPlayingEpisodeUrl = MutableStateFlow("")
    val currentPlayingEpisodeUrl: StateFlow<String> = _currentPlayingEpisodeUrl.asStateFlow()

    private val _streamExtractError = MutableStateFlow<String?>(null)
    val streamExtractError: StateFlow<String?> = _streamExtractError.asStateFlow()

    private val _providerPlaybackOptions = MutableStateFlow<List<ProviderPlaybackOption>?>(null)
    val providerPlaybackOptions: StateFlow<List<ProviderPlaybackOption>?> = _providerPlaybackOptions.asStateFlow()

    private val _playingMedia = MutableStateFlow<MediaItem?>(null)
    val playingMedia: StateFlow<MediaItem?> = _playingMedia.asStateFlow()

    private val _remoteCastSeekRequest = MutableStateFlow<Pair<Long, Long>?>(null)
    val remoteCastSeekRequest: StateFlow<Pair<Long, Long>?> = _remoteCastSeekRequest.asStateFlow()

    private val _lastCastReceivedNotice = MutableStateFlow<Pair<Long, String>?>(null)
    val lastCastReceivedNotice: StateFlow<Pair<Long, String>?> = _lastCastReceivedNotice.asStateFlow()

    private val _activeLiveTvChannelId = MutableStateFlow<String?>(null)
    val activeLiveTvChannelId: StateFlow<String?> = _activeLiveTvChannelId.asStateFlow()

    private val _pendingQualityUpgrade = MutableStateFlow<PendingQualityUpgrade?>(null)
    val pendingQualityUpgrade: StateFlow<PendingQualityUpgrade?> = _pendingQualityUpgrade.asStateFlow()

    private val _isSwitchingSource = MutableStateFlow(false)
    val isSwitchingSource: StateFlow<Boolean> = _isSwitchingSource.asStateFlow()

    private val _playerLoadingStage = MutableStateFlow(PlayerLoadingStage.IDLE)
    val playerLoadingStage: StateFlow<PlayerLoadingStage> = _playerLoadingStage.asStateFlow()

    private fun startImmediatePlayerLoading(
        title: String,
        posterUrl: String = "",
        category: String = "",
        startPositionMs: Long = 0L
    ) {
        _activeLiveTvChannelId.value = null
        _streamExtractError.value = null
        _playingWebPage.value = null
        _isExtractingStream.value = true
        _playerLoadingStage.value = PlayerLoadingStage.SEARCHING_SOURCE
        val existingPendingId = _playingMedia.value?.takeIf { it.streamUrl.isBlank() }?.id
        _playingMedia.value = MediaItem(
            id = existingPendingId ?: java.util.UUID.randomUUID().toString(),
            title = title,
            posterUrl = posterUrl,
            streamUrl = "",
            category = category,
            startPositionMs = startPositionMs
        )
    }

    private fun clearPreparingPlayerIfStillLoading() {
        if (_playingMedia.value?.streamUrl?.isBlank() == true) {
            _playingMedia.value = null
        }
        _playerLoadingStage.value = PlayerLoadingStage.IDLE
    }

    internal val qualityUpgradeLock = Any()
    private var activePlaybackVideoWidth: Int = 0
    private var activePlaybackVideoHeight: Int = 0
    private var activePlaybackMaxTrackTier: Int = 0
    internal var activePlaybackManualQuality: Boolean = false
    internal var activePlaybackManualSource: Boolean = false
    private var activePlaybackPositionMs: Long = 0L
    private var activePlaybackDurationMs: Long = 0L
    private var activePlaybackAudioLabel: String = ""
    private var highestQueuedUpgradeTier: Int = 0
    private val rolledBackUpgradeUrls = mutableSetOf<String>()
    private var backgroundEnrichmentJob: Job? = null
    private var background1080pScanJob: Job? = null
    internal val sourceScanCoordinator = PlaybackSourceScanCoordinator()
    internal val playbackSessionId: Int
        get() = sourceScanCoordinator.sessionId

    private val _playingWebPage = MutableStateFlow<Pair<String, String>?>(null)
    val playingWebPage: StateFlow<Pair<String, String>?> = _playingWebPage.asStateFlow()

    private val _isProviderManagerVisible = MutableStateFlow(false)
    val isProviderManagerVisible: StateFlow<Boolean> = _isProviderManagerVisible.asStateFlow()

    private val _isSourceDialogVisible = MutableStateFlow(false)
    val isSourceDialogVisible: StateFlow<Boolean> = _isSourceDialogVisible.asStateFlow()

    private val _cloudflareUrlToResolve = MutableStateFlow<String?>(null)
    val cloudflareUrlToResolve: StateFlow<String?> = _cloudflareUrlToResolve.asStateFlow()

    private var pendingRetryAction: (() -> Unit)? = null
    private var lastCloudflareResolvedHost: String? = null
    private var lastCloudflareResolvedAtMs: Long = 0L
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
    private var activeDetailJob: Job? = null
    private var activeCatalogJob: Job? = null
    private var activeSwitchSourceJob: Job? = null
    private var cachedRepoProviders: List<SiteProvider> = emptyList()
    private var currentContentDetailUrl: String = ""
    private var currentSelectedContentItem: ContentItem? = null
    private var activeWatchProgressMeta: WatchProgress? = null
    private var activePlaybackOriginalTitle: String = ""
    private var activePlayerScanCacheKey: String? = null
    private var activePlayerExpectedTitle: String = ""
    private var pendingResumePositionMs: Long = 0L
    private var returnDetailOnPlayerDismiss: ContentItem? = null
    private var continueWatchingDetailPreloadJob: Job? = null
    private val sessionRefreshedCacheUrls = ConcurrentHashMap.newKeySet<String>()
    private val sessionFailedSourceIds = ConcurrentHashMap.newKeySet<String>()
    private val sessionFailedEmbedUrls = ConcurrentHashMap.newKeySet<String>()
    private val sessionFailedProviders = ConcurrentHashMap.newKeySet<String>()

    internal fun resetPlaybackRecoverySession() {
        sourceScanCoordinator.resetSession()
        sessionRefreshedCacheUrls.clear()
        sessionFailedSourceIds.clear()
        sessionFailedEmbedUrls.clear()
        sessionFailedProviders.clear()
    }

    private companion object {
        const val PRE_EXTRACT_CACHE_TTL_MS = 3 * 60 * 1000L
    }

    private val _activeMainTab = MutableStateFlow("Tümü")
    val activeMainTab: StateFlow<String> = _activeMainTab.asStateFlow()

    private val _activeBottomTab = MutableStateFlow(BottomNavTab.HOME)
    val activeBottomTab: StateFlow<BottomNavTab> = _activeBottomTab.asStateFlow()

    private val _discoverFilterTab = MutableStateFlow("Tümü")
    val discoverFilterTab: StateFlow<String> = _discoverFilterTab.asStateFlow()

    private data class DiscoverQueryKey(
        val isSeries: Boolean,
        val primaryGenreId: Int,
        val selectedGenres: Set<Int>,
        val minRating: Double,
        val selectedPlatforms: Set<String>,
        val minYear: Int?,
        val maxYear: Int?,
        val sortOrder: SortOrder,
        val trDubOnly: Boolean,
        val originFilter: OriginFilter = OriginFilter.ALL
    ) {
        val hasAnyFilter: Boolean
            get() = primaryGenreId > 0 ||
                selectedGenres.isNotEmpty() ||
                minRating > 0.0 ||
                selectedPlatforms.isNotEmpty() ||
                minYear != null ||
                maxYear != null ||
                sortOrder != SortOrder.DEFAULT ||
                trDubOnly ||
                originFilter != OriginFilter.ALL
    }

    private data class CachedDiscoverPageState(
        val items: List<ContentItem>,
        val currentPage: Int,
        val totalPages: Int
    ) {
        val hasMore: Boolean get() = currentPage < totalPages
    }

    private data class DiscoverPageFetchResult(
        val items: List<ContentItem>,
        val totalPages: Int,
        val isSuccess: Boolean
    )

    val movieGenres: List<GenreCategory> = DiscoveryCatalogs.DEFAULT_MOVIE_GENRES
    private val _selectedMovieGenreId = MutableStateFlow(0)
    val selectedMovieGenreId: StateFlow<Int> = _selectedMovieGenreId.asStateFlow()
    private val _movieGenreState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val movieGenreState: StateFlow<CatalogUiState> = _movieGenreState.asStateFlow()
    private val _movieFilterState = MutableStateFlow(FilterSortState())
    val movieFilterState: StateFlow<FilterSortState> = _movieFilterState.asStateFlow()
    private val _moviePaginationState = MutableStateFlow(CatalogPaginationState())
    val moviePaginationState: StateFlow<CatalogPaginationState> = _moviePaginationState.asStateFlow()
    private val movieDiscoverCache = ConcurrentHashMap<DiscoverQueryKey, CachedDiscoverPageState>()
    private var movieGenreJob: Job? = null
    private var movieLoadMoreJob: Job? = null
    private var homeFeaturedMoviesTotalPages: Int = 500

    val seriesGenres: List<GenreCategory> = DiscoveryCatalogs.DEFAULT_SERIES_GENRES
    private val _selectedSeriesGenreId = MutableStateFlow(0)
    val selectedSeriesGenreId: StateFlow<Int> = _selectedSeriesGenreId.asStateFlow()
    private val _seriesGenreState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val seriesGenreState: StateFlow<CatalogUiState> = _seriesGenreState.asStateFlow()
    private val _seriesFilterState = MutableStateFlow(FilterSortState())
    val seriesFilterState: StateFlow<FilterSortState> = _seriesFilterState.asStateFlow()
    private val _seriesPaginationState = MutableStateFlow(CatalogPaginationState())
    val seriesPaginationState: StateFlow<CatalogPaginationState> = _seriesPaginationState.asStateFlow()
    private val seriesDiscoverCache = ConcurrentHashMap<DiscoverQueryKey, CachedDiscoverPageState>()
    private var seriesGenreJob: Job? = null
    private var seriesLoadMoreJob: Job? = null
    private var homeFeaturedSeriesTotalPages: Int = 500

    private val _liveTvCategories = MutableStateFlow(DiscoveryCatalogs.LIVE_TV_CATEGORIES)
    val liveTvCategories: StateFlow<List<String>> = _liveTvCategories.asStateFlow()
    private val _liveTvFolderRenameMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val liveTvFolderRenameMap: StateFlow<Map<String, String>> = _liveTvFolderRenameMap.asStateFlow()
    private val _selectedLiveTvCategory = MutableStateFlow("Tümü")
    val selectedLiveTvCategory: StateFlow<String> = _selectedLiveTvCategory.asStateFlow()
    private val _liveTvChannels = MutableStateFlow(DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS)
    val liveTvChannels: StateFlow<List<LiveTvChannel>> = _liveTvChannels.asStateFlow()
    private val _userM3uPlaylists = MutableStateFlow<List<UserM3uPlaylist>>(emptyList())
    val userM3uPlaylists: StateFlow<List<UserM3uPlaylist>> = _userM3uPlaylists.asStateFlow()
    private val _isLoadingM3uPlaylist = MutableStateFlow(false)
    val isLoadingM3uPlaylist: StateFlow<Boolean> = _isLoadingM3uPlaylist.asStateFlow()
    private val _showM3uManagerSheet = MutableStateFlow(false)
    val showM3uManagerSheet: StateFlow<Boolean> = _showM3uManagerSheet.asStateFlow()
    private val epgManager = LiveTvEpgManager(application)
    private val _epgSources = MutableStateFlow<List<EpgSource>>(emptyList())
    val epgSources: StateFlow<List<EpgSource>> = _epgSources.asStateFlow()
    private val _liveTvEpgMap = MutableStateFlow<Map<String, ChannelEpgInfo>>(emptyMap())
    val liveTvEpgMap: StateFlow<Map<String, ChannelEpgInfo>> = _liveTvEpgMap.asStateFlow()
    private val _isLoadingEpg = MutableStateFlow(false)
    val isLoadingEpg: StateFlow<Boolean> = _isLoadingEpg.asStateFlow()
    private val _showEpgManagerSheet = MutableStateFlow(false)
    val showEpgManagerSheet: StateFlow<Boolean> = _showEpgManagerSheet.asStateFlow()
    private var epgRefreshJob: Job? = null
    private var lastEpgRefreshMs: Long = 0L
    private val _excludedM3uCount = MutableStateFlow(0)
    val excludedM3uCount: StateFlow<Int> = _excludedM3uCount.asStateFlow()
    private val _hiddenDefaultLiveChannelsCount = MutableStateFlow(0)
    val hiddenDefaultLiveChannelsCount: StateFlow<Int> = _hiddenDefaultLiveChannelsCount.asStateFlow()
    private val _showSelectiveRestoreLiveTvSheet = MutableStateFlow(false)
    val showSelectiveRestoreLiveTvSheet: StateFlow<Boolean> = _showSelectiveRestoreLiveTvSheet.asStateFlow()
    private val _hiddenLiveTvChannels = MutableStateFlow<List<MediaRepository.HiddenLiveTvChannel>>(emptyList())
    val hiddenLiveTvChannels: StateFlow<List<MediaRepository.HiddenLiveTvChannel>> = _hiddenLiveTvChannels.asStateFlow()
    private val _lastLiveTvChannelKey = MutableStateFlow<String?>(null)
    val lastLiveTvChannelKey: StateFlow<String?> = _lastLiveTvChannelKey.asStateFlow()
    private val _pendingLiveTvReturnScrollNonce = MutableStateFlow(0)
    val pendingLiveTvReturnScrollNonce: StateFlow<Int> = _pendingLiveTvReturnScrollNonce.asStateFlow()

    // Persistent scroll states across tab switches, DetailDialog, and VideoPlayer transitions
    val homeFeedListState = LazyListState()
    val discoverAllListState = LazyListState()
    val discoverMoviesGridState = LazyGridState()
    val discoverSeriesGridState = LazyGridState()
    val liveTvChannelListState = LazyListState()
    val liveTvCategoryRowState = LazyListState()
    val platformsListState = LazyListState()
    val myListGridState = LazyGridState()
    val myListDownloadsListState = LazyListState()
    val catalogGridState = LazyGridState()
    val catalogRowsListState = LazyListState()
    private val seeAllGridStates = mutableMapOf<HomeCategoryType, LazyGridState>()

    fun getSeeAllGridState(category: HomeCategoryType): LazyGridState =
        seeAllGridStates.getOrPut(category) { LazyGridState() }

    fun consumeLiveTvReturnScroll() {
        _pendingLiveTvReturnScrollNonce.value = 0
    }

    val platformCategories: List<String> = DiscoveryCatalogs.PLATFORM_CATEGORIES
    private val _selectedPlatformCategory = MutableStateFlow("Tümü")
    val selectedPlatformCategory: StateFlow<String> = _selectedPlatformCategory.asStateFlow()
    private val _orderedPlatforms = MutableStateFlow(DiscoveryCatalogs.DEFAULT_PLATFORMS)
    val orderedPlatforms: StateFlow<List<StreamingPlatform>> = _orderedPlatforms.asStateFlow()
    private val _selectedPlatform = MutableStateFlow<StreamingPlatform?>(null)
    val selectedPlatform: StateFlow<StreamingPlatform?> = _selectedPlatform.asStateFlow()
    private val _platformContentState = MutableStateFlow<CatalogUiState>(CatalogUiState.Success(emptyList()))
    val platformContentState: StateFlow<CatalogUiState> = _platformContentState.asStateFlow()
    private val _platformPaginationState = MutableStateFlow(CatalogPaginationState())
    val platformPaginationState: StateFlow<CatalogPaginationState> = _platformPaginationState.asStateFlow()
    private val platformContentCache = ConcurrentHashMap<String, List<ContentItem>>()
    private val platformPaginationCache = ConcurrentHashMap<String, CatalogPaginationState>()
    private val platformLogoCache = ConcurrentHashMap<Int, PlatformLogoInfo>()
    private val platformLogoTypedCache = ConcurrentHashMap<String, PlatformLogoInfo>()
    private val platformLogoInFlight = ConcurrentHashMap.newKeySet<String>()
    private val platformLogoEnrichSemaphore = Semaphore(4)
    private var platformContentJob: Job? = null
    private var platformLoadMoreJob: Job? = null
    private var didEnrichPlatformLogos = false

    // Home Showcase StateFlows (Hero Carousel + Başlıca Filmler / Diziler / Platform İçerikleri)
    private val _heroBannerItems = MutableStateFlow<List<HeroBannerItem>>(emptyList())
    val heroBannerItems: StateFlow<List<HeroBannerItem>> = _heroBannerItems.asStateFlow()
    private val _homeFeaturedMovies = MutableStateFlow<List<ContentItem>>(emptyList())
    val homeFeaturedMovies: StateFlow<List<ContentItem>> = _homeFeaturedMovies.asStateFlow()
    private val _homeFeaturedSeries = MutableStateFlow<List<ContentItem>>(emptyList())
    val homeFeaturedSeries: StateFlow<List<ContentItem>> = _homeFeaturedSeries.asStateFlow()
    private val _homeSelectedPlatform = MutableStateFlow<StreamingPlatform?>(null)
    val homeSelectedPlatform: StateFlow<StreamingPlatform?> = _homeSelectedPlatform.asStateFlow()
    private val _homePlatformItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val homePlatformItems: StateFlow<List<ContentItem>> = _homePlatformItems.asStateFlow()
    private val _isHomePlatformLoading = MutableStateFlow(false)
    val isHomePlatformLoading: StateFlow<Boolean> = _isHomePlatformLoading.asStateFlow()
    private var homePlatformJob: Job? = null

    // Ana Sayfa 14 Kategori Motoru & "Tümünü Gör" Izgara Durumu
    private val homeCategoryLoader by lazy { HomeCategoryLoader(tmdbClient, repository) }
    private val _homeCategoryRows = MutableStateFlow<Map<HomeCategoryType, HomeCategoryRowState>>(
        HomeCategoryType.ORDERED_LIST.associateWith { HomeCategoryRowState(category = it) }
    )
    val homeCategoryRows: StateFlow<Map<HomeCategoryType, HomeCategoryRowState>> = _homeCategoryRows.asStateFlow()
    private val _activeSeeAllCategory = MutableStateFlow<HomeCategoryType?>(null)
    val activeSeeAllCategory: StateFlow<HomeCategoryType?> = _activeSeeAllCategory.asStateFlow()
    private val homeCategoryJobs = ConcurrentHashMap<HomeCategoryType, Job>()

    private val _selectedCategory = MutableStateFlow("Tümü")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isFolderViewMode = MutableStateFlow(false)
    val isFolderViewMode: StateFlow<Boolean> = _isFolderViewMode.asStateFlow()

    private val _activeFolder = MutableStateFlow<String?>(null)
    val activeFolder: StateFlow<String?> = _activeFolder.asStateFlow()

    init {
        tmdbClient.isKidsMode = profileManager.isKidsMode
        refreshSavedRepos()
        refreshFavorites()
        refreshSavedItems()
        refreshDownloadedItems()
        refreshHiddenItems()
        refreshUserAccount()
        if (_userAccount.value.isSignedIn && _userAccount.value.displayName.isNotBlank()) {
            profileManager.syncDefaultNameFromAccount(_userAccount.value.displayName)
        }
        refreshPairedDevices()
        refreshPlaybackSettings()
        refreshAppSettings()
        refreshVoiceAssistantSettings()
        refreshSearchHistory()
        refreshPlatformOrder()
        refreshWatchProgress()
        applyInitialDefaultLiveTvOrder()
        _epgSources.value = epgManager.getSources()
        _liveTvEpgMap.value = epgManager.loadCachedEpg()
        refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = true)
        syncManager.start()
        refreshPairedDevices()
        if (_userAccount.value.isSignedIn && _userAccount.value.syncChannelId.isNotBlank()) {
            viewModelScope.launch {
                delay(1_200L)
                syncManager.syncNow(silent = true)
            }
        }
        loadAllReposAndCatalogs()
        loadHomeShowcaseData()
        UpdateWorkScheduler.syncSchedule(getApplication(), _appSettings.value.autoCheckUpdates)
        scheduleSilentStartupUpdateCheck()
        refreshUnseenNewEpisodes()
        NewEpisodeWorkScheduler.syncSchedule(getApplication())
        scheduleLightweightStartupEpisodeCheck()
        _lastConfigUpdateMillis.value = repository.getRemoteConfigLastUpdateTime()
        syncRemoteConfigInBackground()
    }

    fun openProfileDialog() {
        _isProfileDialogVisible.value = true
    }

    fun dismissProfileDialog() {
        _isProfileDialogVisible.value = false
    }

    fun dismissKidsContentBlockedNotice() {
        _kidsContentBlockedNotice.value = null
    }

    fun switchProfile(profileId: String) {
        val wasKids = profileManager.isKidsMode
        val next = profileManager.switchProfile(profileId)
        onKidsModeMaybeChanged(wasKids = wasKids, nowKids = next.isKids)
    }

    fun switchToKidsProfile() {
        val wasKids = profileManager.isKidsMode
        val next = profileManager.switchToKidsProfile()
        onKidsModeMaybeChanged(wasKids = wasKids, nowKids = next.isKids)
    }

    fun switchToAdultProfile() {
        val wasKids = profileManager.isKidsMode
        val next = profileManager.switchToAdultProfile()
        onKidsModeMaybeChanged(wasKids = wasKids, nowKids = next.isKids)
    }

    fun createUserProfile(
        name: String,
        isKids: Boolean,
        tier: AccountTier,
        avatarPresetId: String,
        customAvatarUri: Uri? = null,
        activateImmediately: Boolean = true
    ): UserProfile {
        val wasKids = profileManager.isKidsMode
        val created = profileManager.createProfile(
            name = name,
            isKids = isKids,
            tier = tier,
            avatarPresetId = avatarPresetId,
            customAvatarPath = null,
            activateImmediately = activateImmediately
        )
        val finalProfile = if (customAvatarUri != null) {
            val copiedPath = profileManager.copyGalleryImageToProfileAvatar(created.id, customAvatarUri)
            if (!copiedPath.isNullOrBlank()) {
                profileManager.updateProfile(profileId = created.id, customAvatarPath = copiedPath) ?: created
            } else {
                created
            }
        } else {
            created
        }
        if (activateImmediately) {
            onKidsModeMaybeChanged(wasKids = wasKids, nowKids = finalProfile.isKids)
        }
        return finalProfile
    }

    fun updateUserProfile(
        profileId: String,
        name: String? = null,
        isKids: Boolean? = null,
        tier: AccountTier? = null,
        avatarPresetId: String? = null,
        customAvatarUri: Uri? = null,
        clearCustomAvatar: Boolean = false
    ) {
        val wasKids = profileManager.isKidsMode
        val copiedPath = if (customAvatarUri != null && !clearCustomAvatar) {
            profileManager.copyGalleryImageToProfileAvatar(profileId, customAvatarUri)
        } else {
            null
        }
        profileManager.updateProfile(
            profileId = profileId,
            name = name,
            isKids = isKids,
            tier = tier,
            avatarPresetId = avatarPresetId,
            customAvatarPath = copiedPath,
            clearCustomAvatar = clearCustomAvatar
        )
        onKidsModeMaybeChanged(wasKids = wasKids, nowKids = profileManager.isKidsMode)
    }

    fun deleteUserProfile(profileId: String): Boolean {
        val wasKids = profileManager.isKidsMode
        val deleted = profileManager.deleteProfile(profileId)
        if (deleted) {
            onKidsModeMaybeChanged(wasKids = wasKids, nowKids = profileManager.isKidsMode)
        }
        return deleted
    }

    private fun onKidsModeMaybeChanged(wasKids: Boolean, nowKids: Boolean) {
        tmdbClient.isKidsMode = nowKids
        if (wasKids == nowKids) return

        homeCategoryJobs.values.forEach { it.cancel() }
        homeCategoryJobs.clear()
        movieDiscoverCache.clear()
        seriesDiscoverCache.clear()
        platformContentCache.clear()
        platformPaginationCache.clear()
        homeCategoryLoader.clearTransientRecommendationCache()

        _heroBannerItems.value = emptyList()
        _homeFeaturedMovies.value = emptyList()
        _homeFeaturedSeries.value = emptyList()
        _homeCategoryRows.value = emptyMap()

        if (nowKids) {
            (_catalogState.value as? CatalogUiState.Success)?.let { success ->
                _catalogState.value = CatalogUiState.Success(
                    KidsContentFilter.filterItems(success.items, isKidsMode = true)
                )
            }
            (_movieGenreState.value as? CatalogUiState.Success)?.let { success ->
                _movieGenreState.value = CatalogUiState.Success(
                    KidsContentFilter.filterItems(success.items, isKidsMode = true)
                )
            }
            (_seriesGenreState.value as? CatalogUiState.Success)?.let { success ->
                _seriesGenreState.value = CatalogUiState.Success(
                    KidsContentFilter.filterItems(success.items, isKidsMode = true)
                )
            }
            (_platformContentState.value as? CatalogUiState.Success)?.let { success ->
                _platformContentState.value = CatalogUiState.Success(
                    KidsContentFilter.filterItems(success.items, isKidsMode = true)
                )
            }
            val openDetail = _selectedContentDetail.value
            if (openDetail != null && !KidsContentFilter.isAllowedContentDetail(openDetail)) {
                _selectedContentDetail.value = null
            }
            if (KidsContentFilter.isBlockedGenreId(_selectedMovieGenreId.value)) {
                _selectedMovieGenreId.value = 0
            }
            if (KidsContentFilter.isBlockedGenreId(_selectedSeriesGenreId.value)) {
                _selectedSeriesGenreId.value = 0
            }
        }

        loadHomeShowcaseData()
        HomeCategoryType.ORDERED_LIST.take(4).forEach { cat ->
            ensureHomeCategoryLoaded(cat, forceRefresh = true)
        }
        if (_activeBottomTab.value == BottomNavTab.MOVIES || _movieGenreState.value is CatalogUiState.Success) {
            loadMoviesCatalog(forceRefresh = true)
        }
        if (_activeBottomTab.value == BottomNavTab.SERIES || _seriesGenreState.value is CatalogUiState.Success) {
            loadSeriesCatalog(forceRefresh = true)
        }
        _selectedPlatform.value?.let { platform ->
            loadContentForPlatform(platform)
        }
    }

    fun onAppResumed() {
        syncManager.start()
        syncManager.refreshLocalAddressLabel()
        syncManager.checkCloudUpdatesIfDueAsync(minIntervalMs = 2_000L)
        refreshUnseenNewEpisodes()
        if (_userAccount.value.isSignedIn && _userAccount.value.syncChannelId.isNotBlank()) {
            syncManager.scheduleDebouncedAutoSync(delayMs = 800L)
        }
        if (_heroBannerItems.value.isEmpty() ||
            _homeFeaturedMovies.value.isEmpty() ||
            _homeFeaturedSeries.value.isEmpty()
        ) {
            loadHomeShowcaseData()
        } else {
            homeCategoryLoader.clearTransientRecommendationCache()
            val forYouSeries = _homeCategoryRows.value[HomeCategoryType.FOR_YOU_SERIES]
            val forYouMovies = _homeCategoryRows.value[HomeCategoryType.FOR_YOU_MOVIES]
            if (forYouSeries == null || !forYouSeries.isCacheFresh()) {
                ensureHomeCategoryLoaded(HomeCategoryType.FOR_YOU_SERIES)
            }
            if (forYouMovies == null || !forYouMovies.isCacheFresh()) {
                ensureHomeCategoryLoaded(HomeCategoryType.FOR_YOU_MOVIES)
            }
        }
    }

    fun onAppStopped() {
        cancelDetailSourcePreScan(clearState = false)
        cancelPreExtraction()
        syncManager.onBackground()
    }

    fun cancelDetailSourcePreScan(clearState: Boolean = false) {
        if (clearState) {
            sourceScanCoordinator.cancelDetailPreScan { _detailSourceScanState.value = it }
        } else {
            sourceScanCoordinator.cancelDetailPreScan()
            val current = _detailSourceScanState.value
            if (current.isScanning) {
                _detailSourceScanState.value = current.copy(isScanning = false)
            }
        }
    }

    private fun reloadSyncedUserData() {
        val previousRepoUrls = _savedRepositories.value.map { it.url }
        val previousEpgSignature = _epgSources.value.map {
            Triple(LiveTvEpgManager.canonicalSourceKey(it.url), it.name, it.enabled)
        }
        refreshSavedRepos()
        val currentRepoUrls = _savedRepositories.value.map { it.url }
        refreshFavorites()
        refreshSavedItems()
        refreshUserAccount()
        refreshPairedDevices()
        refreshPlaybackSettings()
        refreshAppSettings()
        refreshWatchProgress()
        val updatedEpgSources = epgManager.getSources()
        val currentEpgSignature = updatedEpgSources.map {
            Triple(LiveTvEpgManager.canonicalSourceKey(it.url), it.name, it.enabled)
        }
        _epgSources.value = updatedEpgSources
        refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = true)
        clearProviderMatchCaches()
        refreshManagedProviders()
        if (currentRepoUrls != previousRepoUrls) {
            refreshSyncedRepoProvidersAsync()
        }
        if (currentEpgSignature != previousEpgSignature) {
            lastEpgRefreshMs = 0L
            if (updatedEpgSources.none { it.enabled && it.url.isNotBlank() }) {
                _liveTvEpgMap.value = emptyMap()
            } else {
                refreshAllEpgSources()
            }
        }
    }

    private fun refreshSyncedRepoProvidersAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val allProviders = mutableListOf<SiteProvider>()
            val repos = repository.getSavedRepositories()
            val providerDeferreds = repos.map { repo ->
                async { repository.fetchProviders(repo.url) }
            }
            providerDeferreds.awaitAll().forEach { res ->
                res.onSuccess { allProviders.addAll(it) }
            }
            withContext(Dispatchers.Main) {
                cachedRepoProviders = allProviders.distinctBy { it.mainUrl }
                refreshManagedProviders()
            }
        }
    }

    fun getSavedSourceUrl(): String = repository.getSavedJsonUrl()

    fun refreshSavedRepos() {
        _savedRepositories.value = repository.getSavedRepositories()
    }

    fun refreshFavorites() {
        _favoriteItems.value = repository.getFavoriteItems()
    }

    fun refreshSavedItems() {
        _savedItems.value = repository.getSavedItems()
    }

    fun refreshDownloadedItems() {
        _downloadedItems.value = repository.getDownloadedItems()
    }

    fun refreshHiddenItems() {
        _hiddenItems.value = repository.getHiddenItems()
    }

    fun refreshUserAccount() {
        _userAccount.value = repository.getUserAccount()
    }

    fun refreshPlaybackSettings() {
        _playbackSettings.value = repository.getPlaybackSettings()
    }

    fun refreshAppSettings() {
        _appSettings.value = repository.getAppSettings()
        val previousOmdbKey = _omdbApiKey.value
        val updatedOmdbKey = repository.getOmdbApiKey()
        _omdbApiKey.value = updatedOmdbKey
        if (updatedOmdbKey != previousOmdbKey) {
            omdbClient.clearCache()
        }
    }

    fun syncRemoteConfigInBackground() {
        viewModelScope.launch {
            val updated = repository.syncRemoteConfigNow()
            if (updated) {
                _lastConfigUpdateMillis.value = repository.getRemoteConfigLastUpdateTime()
                refreshManagedProviders()
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            }
        }
    }

    fun syncRemoteConfigManually(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val updated = repository.syncRemoteConfigNow()
            if (updated) {
                _lastConfigUpdateMillis.value = repository.getRemoteConfigLastUpdateTime()
                refreshManagedProviders()
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            }
            onComplete(updated)
        }
    }

    fun getRemoteConfigLastUpdateTime(): Long {
        return repository.getRemoteConfigLastUpdateTime()
    }

    fun exportSourcesToJson(): String {
        val m3uPlaylists = repository.getUserM3uPlaylists()
        val siteProviders = repository.getManagedSiteProviders(cachedRepoProviders)

        val m3uDtos = m3uPlaylists.map { playlist ->
            RemoteM3uDto(
                name = playlist.name,
                url = playlist.sourceUrl
            )
        }

        val siteDtos = siteProviders.map { provider ->
            RemoteSiteSourceDto(
                name = provider.name,
                baseUrl = provider.mainUrl,
                enabled = provider.isEnabled
            )
        }

        val dto = RemoteConfigDto(
            version = 1,
            m3uLists = m3uDtos,
            siteSources = siteDtos
        )

        return GsonBuilder().setPrettyPrinting().create().toJson(dto)
    }

    fun refreshSearchHistory() {
        _searchHistory.value = repository.getSearchHistory()
    }

    fun commitSearchToHistory(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        _searchHistory.value = repository.addSearchHistory(trimmed)
    }

    fun removeSearchHistoryItem(query: String) {
        _searchHistory.value = repository.removeSearchHistoryItem(query)
    }

    fun clearSearchHistory() {
        _searchHistory.value = repository.clearSearchHistory()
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
        recordSeriesBaselineFromProgressIfNeeded(updated)
        syncManager.scheduleDebouncedAutoSync(delayMs = 15_000L)
    }

    fun removeContinueWatchingItem(progress: WatchProgress) {
        repository.removeWatchProgressByContentKey(progress.contentKey)
        refreshWatchProgress()
        syncManager.scheduleDebouncedAutoSync()
    }

    private fun buildDetailItemFromWatchProgress(progress: WatchProgress): ContentItem? {
        val detailUrl = progress.contentDetailUrl.trim().ifBlank { progress.episodeUrl.trim() }
        if (detailUrl.isBlank()) return null
        val lowerUrl = detailUrl.lowercase(Locale.ROOT)
        if (lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".mp4") || lowerUrl.contains(".m3u8?")) {
            return null
        }
        val providerHint = when {
            detailUrl.startsWith("tmdb://", ignoreCase = true) -> "TMDb"
            InatBoxScraper.isInatBoxUrl(detailUrl) -> "InatBox"
            detailUrl.contains("hdfilmcehennemi", ignoreCase = true) -> "HdFilmCehennemi"
            detailUrl.contains("dizibox", ignoreCase = true) && !detailUrl.contains("diziboxen", ignoreCase = true) -> "Dizibox"
            detailUrl.startsWith("http", ignoreCase = true) -> SiteDomainHelper.deriveSiteName(detailUrl)
            else -> ""
        }
        val rawCat = progress.category.trim()
        val safeCategory = if (rawCat.isBlank() ||
            rawCat.contains("tv", ignoreCase = true) ||
            rawCat.contains("canlı", ignoreCase = true)
        ) {
            if (progress.isSeries) "Dizi" else "Film"
        } else {
            rawCat
        }
        return ContentItem(
            id = progress.contentKey.ifBlank { detailUrl },
            title = progress.title,
            posterUrl = progress.posterUrl,
            detailUrl = detailUrl,
            category = safeCategory,
            providerName = providerHint,
            year = progress.year
        )
    }

    fun resumeWatchProgress(progress: WatchProgress) {
        activePlayJob?.cancel()
        continueWatchingDetailPreloadJob?.cancel()
        currentContentDetailUrl = progress.contentDetailUrl
        activeWatchProgressMeta = progress
        _currentPlayingEpisodeUrl.value = progress.episodeUrl
        pendingResumePositionMs = if (progress.isResumable) progress.positionMs else 0L

        val targetDetailItem = if (_selectedContentDetail.value == null) {
            buildDetailItemFromWatchProgress(progress)
        } else {
            null
        }
        returnDetailOnPlayerDismiss = targetDetailItem

        // Silently preload the content detail page shortly after playback starts so pressing Back
        // lands instantaneously on the info screen (and enables Prev/Next episode buttons in-player).
        if (targetDetailItem != null) {
            continueWatchingDetailPreloadJob = viewModelScope.launch {
                combine(_playingMedia, _playingWebPage) { media, web ->
                    media?.streamUrl?.isNotBlank() == true || web != null
                }.first { it }
                delay(1_200L)
                if ((_playingMedia.value?.streamUrl?.isNotBlank() == true || _playingWebPage.value != null) &&
                    _selectedContentDetail.value == null &&
                    returnDetailOnPlayerDismiss?.detailUrl == targetDetailItem.detailUrl
                ) {
                    openContentDetail(targetDetailItem)
                }
            }
        }

        val episode = Episode(
            title = progress.episodeTitle.ifBlank { progress.title },
            url = progress.episodeUrl,
            episodeCode = progress.episodeCode,
            thumbnailUrl = progress.posterUrl
        )

        val immediateTitle = if (progress.episodeTitle.isNotBlank() &&
            !progress.episodeTitle.equals(progress.title, ignoreCase = true) &&
            !progress.episodeTitle.equals("OYNAT", ignoreCase = true)
        ) {
            "${progress.title} - ${progress.episodeTitle}"
        } else {
            progress.title
        }
        startImmediatePlayerLoading(
            title = immediateTitle,
            posterUrl = progress.posterUrl,
            category = progress.category,
            startPositionMs = pendingResumePositionMs
        )

        // Ensure detail metadata (including originalTitle for TMDb matching) is ready before playing
        viewModelScope.launch {
            if (progress.episodeUrl.startsWith("tmdb://")) {
                val isTv = progress.episodeUrl.startsWith("tmdb://tv/")
                val tmdbId = progress.episodeUrl.substringAfter("tmdb://").substringAfter("/").substringBefore("?").toIntOrNull() ?: 0
                val cacheKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
                var originalTitle = ""
                if (tmdbId > 0 && tmdbHdFilmMatchCache[cacheKey] == null) {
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
                if (_playingMedia.value == null && !_isExtractingStream.value) return@launch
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
        val trimmedInput = url.trim()
        if (trimmedInput.isBlank()) return

        // 1. Raw #EXTM3U / #EXTINF text pasted directly into "Depo Ekleme -> JSON KOD GİR"
        if (M3uPlaylistParser.isRawM3uContent(trimmedInput)) {
            val resolvedName = title.trim().ifBlank { "Kişisel M3U Listem" }
            addM3uPlaylistFromContent(resolvedName, trimmedInput) {}
            return
        }

        // 2. Local .m3u / .m3u8 file picked via "Depo Ekleme -> CİHAZDAN M3U YÜKLE"
        if (trimmedInput.startsWith("file://", ignoreCase = true)) {
            val savedRepo = repository.addSavedRepository(title, trimmedInput)
            refreshSavedRepos()
            loadAllReposAndCatalogs()
            val resolvedName = savedRepo?.title?.takeIf { it.isNotBlank() }
                ?: title.trim().ifBlank { "Yerel M3U Listem" }
            importLocalFileRepoIntoLiveTvM3uAsync(resolvedName, trimmedInput.removePrefix("file://"))
            return
        }

        // 3. Remote URL (M3U URL, Xtream API, or JSON Repository) or raw JSON array/object
        val normalizedInput = if (trimmedInput.startsWith("{") ||
            trimmedInput.startsWith("[") ||
            trimmedInput.startsWith("http://", ignoreCase = true) ||
            trimmedInput.startsWith("https://", ignoreCase = true)
        ) {
            trimmedInput
        } else {
            "https://$trimmedInput"
        }

        val savedRepo = repository.addSavedRepository(title, normalizedInput)
        refreshSavedRepos()
        loadAllReposAndCatalogs()
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)

        if (!normalizedInput.startsWith("{") && !normalizedInput.startsWith("[")) {
            val resolvedName = savedRepo?.title?.takeIf { it.isNotBlank() }
                ?: title.trim().ifBlank { M3uPlaylistParser.derivePlaylistNameFromUrl(normalizedInput) }
            activateRemoteRepoAsM3uIfApplicableAsync(resolvedName, normalizedInput)
        }
    }

    private fun importLocalFileRepoIntoLiveTvM3uAsync(playlistName: String, filePath: String) {
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            try {
                val saved = withContext(Dispatchers.IO) {
                    val file = File(filePath)
                    if (!file.isFile) return@withContext null
                    val playlistId = java.util.UUID.randomUUID().toString()
                    val parsed = java.io.BufferedReader(
                        java.io.InputStreamReader(file.inputStream().buffered(64 * 1024), Charsets.UTF_8),
                        64 * 1024
                    ).use { reader ->
                        M3uPlaylistParser.parseStream(
                            reader = reader,
                            playlistId = playlistId,
                            playlistName = playlistName
                        )
                    }
                    if (parsed.channels.isEmpty()) return@withContext null
                    val compactRaw = M3uPlaylistParser.serializeCompactM3u(parsed.channels, maxChars = 140_000)
                    repository.saveUserM3uPlaylist(
                        playlist = UserM3uPlaylist(
                            id = playlistId,
                            name = playlistName,
                            sourceUrl = "",
                            rawContent = compactRaw,
                            channelCount = parsed.channels.size,
                            enabled = true,
                            addedAt = System.currentTimeMillis()
                        ),
                        parsedChannels = parsed.channels
                    )
                }
                if (saved != null) {
                    refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                    syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                }
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    private fun activateRemoteRepoAsM3uIfApplicableAsync(playlistName: String, normalizedUrl: String) {
        val looksLikeJson = normalizedUrl.substringBefore('?').endsWith(".json", ignoreCase = true)
        if (looksLikeJson && !M3uPlaylistParser.isLikelyM3uUrl(normalizedUrl)) return

        viewModelScope.launch {
            val isExplicitM3uUrl = M3uPlaylistParser.isLikelyM3uUrl(normalizedUrl)
            val resolvedUrl = M3uPlaylistParser.normalizeM3uSourceUrl(normalizedUrl)
            val existing = withContext(Dispatchers.IO) {
                repository.getUserM3uPlaylists().firstOrNull {
                    M3uPlaylistParser.normalizeM3uUrlKey(it.sourceUrl) ==
                        M3uPlaylistParser.normalizeM3uUrlKey(resolvedUrl)
                }
            }
            val playlistId = M3uPlaylistParser.canonicalM3uPlaylistId(resolvedUrl)
            val parseRes = repository.fetchAndParseM3uPlaylistFromUrl(
                rawUrl = resolvedUrl,
                playlistId = playlistId,
                playlistName = playlistName
            )
            val parsedChannels = parseRes.getOrNull()?.channels.orEmpty()
            if (parsedChannels.isNotEmpty() || isExplicitM3uUrl) {
                withContext(Dispatchers.IO) {
                    repository.saveUserM3uPlaylist(
                        playlist = UserM3uPlaylist(
                            id = playlistId,
                            name = playlistName,
                            sourceUrl = resolvedUrl,
                            rawContent = "",
                            channelCount = parsedChannels.size.takeIf { it > 0 } ?: (existing?.channelCount ?: 0),
                            enabled = true,
                            addedAt = existing?.addedAt?.takeIf { it > 0L } ?: System.currentTimeMillis()
                        ),
                        parsedChannels = parsedChannels
                    )
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = parsedChannels.isEmpty())
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
            }
        }
    }

    fun deleteRepository(repoId: String) {
        val removed = repository.deleteSavedRepository(repoId)
        if (removed != null) {
            val removedUrl = removed.url.trim()
            if (removedUrl.isNotBlank() && !removedUrl.startsWith("file://", ignoreCase = true)) {
                val canonicalId = M3uPlaylistParser.canonicalM3uPlaylistId(removedUrl)
                repository.getUserM3uPlaylists()
                    .filter {
                        it.id == "repo_${removed.id}" ||
                            it.id == canonicalId ||
                            it.sourceUrl.trim().equals(removedUrl, ignoreCase = true)
                    }
                    .forEach { playlist ->
                        repository.removeUserM3uPlaylist(playlist.id)
                    }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            }
        }
        refreshSavedRepos()
        loadAllReposAndCatalogs()
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
    }

    fun toggleFavorite(item: ContentItem) {
        val isNowFavorite = repository.toggleFavorite(item)
        refreshFavorites()
        invalidatePersonalizedHomeCategories()
        syncManager.scheduleDebouncedAutoSync()
        if (isNowFavorite) {
            recordSeriesBaselineFromItemIfNeeded(item)
        }

        // If this is a Live TV / M3U channel, immediately pin it to the top (or restore its normal spot on un-favorite)
        val itemFavKey = DiscoveryCatalogs.liveTvFavoriteKey(item.detailUrl)
        val currentLive = _liveTvChannels.value
        val matchedChannel = currentLive.firstOrNull { ch ->
            ch.id == item.id || DiscoveryCatalogs.liveTvFavoriteKey(ch.streamUrl) == itemFavKey
        }
        if (matchedChannel != null) {
            val favOrderedKeys = _favoriteItems.value.map {
                DiscoveryCatalogs.liveTvFavoriteKey(it.detailUrl)
            }
            val currentMap = repository.getLiveTvChannelOrderMap().toMutableMap()
            val cleanedFavIds = currentMap[DiscoveryCatalogs.LIVE_TV_FAVORITES_ORDER_KEY]
                ?.filterNot { it == matchedChannel.id }
            if (cleanedFavIds != null) {
                currentMap[DiscoveryCatalogs.LIVE_TV_FAVORITES_ORDER_KEY] = cleanedFavIds
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveLiveTvChannelOrderForCategory(
                        DiscoveryCatalogs.LIVE_TV_FAVORITES_ORDER_KEY,
                        cleanedFavIds
                    )
                }
            }
            if (isNowFavorite) {
                // Instant in-memory reorder so the newly favorited channel jumps straight to index 0
                // in both its own folder and "Tümü" / "M3U Listem"
                _liveTvChannels.value = DiscoveryCatalogs.applyLiveTvChannelOrder(
                    channels = currentLive,
                    categoryOrderMap = currentMap,
                    favoriteOrderedKeys = favOrderedKeys
                )
            } else {
                // Restore original order cleanly when removed from favorites
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            }
        }
    }

    fun toggleSelectedContentFavorite(): Boolean {
        val item = buildSelectedContentItem() ?: return false
        toggleFavorite(item)
        return repository.isFavorite(item.detailUrl)
    }

    fun toggleSavedItem(item: ContentItem): Boolean {
        val isNowSaved = repository.toggleSavedItem(item)
        refreshSavedItems()
        invalidatePersonalizedHomeCategories()
        syncManager.scheduleDebouncedAutoSync()
        return isNowSaved
    }

    fun toggleSelectedContentSaved(): Boolean {
        val item = buildSelectedContentItem() ?: return false
        val isNowSaved = repository.toggleSavedItem(item)
        refreshSavedItems()
        invalidatePersonalizedHomeCategories()
        syncManager.scheduleDebouncedAutoSync()
        return isNowSaved
    }

    fun toggleHiddenItem(item: ContentItem): Boolean {
        val isNowHidden = repository.toggleHiddenItem(item)
        refreshHiddenItems()
        invalidatePersonalizedHomeCategories()
        return isNowHidden
    }

    fun toggleSelectedContentHidden(): Boolean {
        val item = buildSelectedContentItem() ?: return false
        val isNowHidden = repository.toggleHiddenItem(item)
        refreshHiddenItems()
        invalidatePersonalizedHomeCategories()
        return isNowHidden
    }

    fun unhideContentItem(item: ContentItem) {
        repository.unhideItem(item)
        refreshHiddenItems()
        invalidatePersonalizedHomeCategories()
    }

    fun clearAllHiddenItems() {
        repository.clearAllHiddenItems()
        refreshHiddenItems()
    }

    @androidx.media3.common.util.UnstableApi
    fun downloadSelectedContent(): Boolean {
        val detail = _selectedContentDetail.value
        val item = buildSelectedContentItem() ?: return false
        val firstEpisode = detail?.episodes?.firstOrNull()
        val qualityLabel = when (_playbackSettings.value.videoQuality) {
            VideoQualityPreference.HIGHEST -> "1080p"
            VideoQualityPreference.LOW -> "480p"
            VideoQualityPreference.AUTO -> "720p"
        }
        val downloadId = WatchProgressHelper.extractContentKey(firstEpisode?.url.orEmpty(), item.detailUrl)
            .ifBlank { item.detailUrl }

        val existing = _downloadedItems.value.find { it.id == downloadId }
        if (existing != null && existing.status != DownloadStatus.FAILED) {
            return false
        }

        val downloaded = DownloadedItem(
            id = downloadId,
            title = item.title,
            episodeTitle = firstEpisode?.title.orEmpty(),
            episodeCode = firstEpisode?.episodeCode.orEmpty(),
            posterUrl = item.posterUrl,
            detailUrl = item.detailUrl,
            episodeUrl = firstEpisode?.url.orEmpty().ifBlank { item.detailUrl },
            category = item.category,
            providerName = item.providerName,
            year = item.year,
            qualityLabel = qualityLabel,
            status = DownloadStatus.QUEUED,
            downloadedAt = System.currentTimeMillis()
        )
        val isNew = repository.addOrUpdateDownload(downloaded)
        refreshDownloadedItems()
        
        viewModelScope.launch {
            val context = getApplication<Application>()
            val episodeUrl = firstEpisode?.url.orEmpty().ifBlank { item.detailUrl }
            val result = repository.extractEpisodeStream(episodeUrl)
            result.onSuccess { media ->
                val streamUrl = media.streamUrl
                if (streamUrl.isNotBlank()) {
                    try {
                        val request = androidx.media3.exoplayer.offline.DownloadRequest.Builder(downloadId, android.net.Uri.parse(streamUrl))
                            .setData(downloadId.toByteArray())
                            .build()
                        androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                            context,
                            com.example.falcontv.data.download.FalconDownloadService::class.java,
                            request,
                            false
                        )
                        val updated = downloaded.copy(status = DownloadStatus.DOWNLOADING)
                        repository.addOrUpdateDownload(updated)
                        refreshDownloadedItems()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        val failed = downloaded.copy(status = DownloadStatus.FAILED)
                        repository.addOrUpdateDownload(failed)
                        refreshDownloadedItems()
                    }
                } else {
                    val failed = downloaded.copy(status = DownloadStatus.FAILED)
                    repository.addOrUpdateDownload(failed)
                    refreshDownloadedItems()
                }
            }.onFailure {
                val failed = downloaded.copy(status = DownloadStatus.FAILED)
                repository.addOrUpdateDownload(failed)
                refreshDownloadedItems()
            }
        }
        return true
    }

    fun removeDownloadedItem(id: String) {
        repository.removeDownloadedItem(id)
        refreshDownloadedItems()
    }

    fun openDownloadedItem(item: DownloadedItem) {
        openContentDetail(
            ContentItem(
                id = item.id,
                title = item.title,
                posterUrl = item.posterUrl,
                detailUrl = item.detailUrl,
                category = item.category.ifBlank { "Film" },
                providerName = item.providerName,
                year = item.year
            )
        )
    }

    fun openMyListSection(section: MyListSection) {
        _activeMyListSection.value = section
        _activeBottomTab.value = BottomNavTab.MY_LIST
        setActiveMainTab("Listem")
    }

    fun setActiveMyListSection(section: MyListSection) {
        _activeMyListSection.value = section
    }

    fun refreshPairedDevices() {
        syncManager.ensureCurrentDeviceEntry()
        _pairedDevices.value = repository.getPairedDevices()
    }

    fun showAccountDialog(mode: AccountSheetTab?) {
        if (mode != null) {
            syncManager.start()
            syncManager.refreshLocalAddressLabel()
            syncManager.publishLocalPairingCodeToCloudAsync()
            refreshPairedDevices()
        }
        _accountDialogMode.value = mode
    }

    fun regenerateLocalPairingCode() {
        syncManager.regenerateLocalPairingCode()
        syncManager.refreshLocalAddressLabel()
    }

    fun signInWithEmailAsync(
        email: String,
        password: String,
        displayName: String = "",
        cloudSyncUrl: String = "",
        manualPeerAddress: String = "",
        onResult: (Result<SyncOutcome>) -> Unit
    ) {
        viewModelScope.launch {
            val res = syncManager.signInAndSyncWithEmail(
                email = email,
                password = password,
                displayName = displayName,
                cloudSyncUrl = cloudSyncUrl,
                manualPeerAddress = manualPeerAddress
            )
            refreshUserAccount()
            refreshPairedDevices()
            onResult(res)
        }
    }

    fun signInWithPairingCodeAsync(
        rawCode: String,
        deviceName: String = "",
        cloudSyncUrl: String = "",
        manualPeerAddress: String = "",
        onResult: (Result<SyncOutcome>) -> Unit
    ) {
        viewModelScope.launch {
            val res = syncManager.pairAndSyncWithCode(
                rawCode = rawCode,
                deviceName = deviceName,
                cloudSyncUrl = cloudSyncUrl,
                manualPeerAddress = manualPeerAddress
            )
            refreshUserAccount()
            refreshPairedDevices()
            onResult(res)
        }
    }

    fun syncAccountNow(
        manualPeerAddress: String = "",
        onResult: (Result<SyncOutcome>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = syncManager.syncNow(manualPeerAddress = manualPeerAddress, silent = false)
            refreshUserAccount()
            refreshPairedDevices()
            onResult(res)
        }
    }

    fun saveCloudSyncUrl(rawUrl: String, onResult: (Result<UserAccount>) -> Unit = {}) {
        viewModelScope.launch {
            val res = syncManager.updateCloudSyncUrl(rawUrl)
            refreshUserAccount()
            onResult(res)
        }
    }

    fun removePairedDevice(deviceId: String) {
        repository.removePairedDevice(deviceId)
        _pairedDevices.value = repository.getPairedDevices()
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
    }

    fun signOutAccount() {
        repository.clearUserAccount()
        _userAccount.value = UserAccount()
        syncManager.onSignOut()
        refreshPairedDevices()
    }

    fun showPlaybackSettingsDialog(focusSection: String?) {
        _playbackSettingsSection.value = focusSection
    }

    fun updatePlaybackSettings(
        syncToCloud: Boolean = true,
        transform: (PlaybackSettings) -> PlaybackSettings
    ) {
        val updated = transform(_playbackSettings.value).normalized()
        repository.savePlaybackSettings(updated, updateTimestamp = syncToCloud)
        _playbackSettings.value = updated
        if (syncToCloud) {
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun setSourceSelectionMode(mode: SourceSelectionMode) =
        updatePlaybackSettings { it.copy(sourceSelectionMode = mode) }

    fun setAutoPlayNextEpisode(enabled: Boolean) =
        updatePlaybackSettings { it.copy(autoPlayNextEpisode = enabled) }

    fun setSkipIntrosAndCredits(enabled: Boolean) =
        updatePlaybackSettings { it.copy(skipIntrosAndCredits = enabled) }

    fun setVideoQualityPreference(quality: VideoQualityPreference) =
        updatePlaybackSettings { it.copy(videoQuality = quality) }

    fun setVideoAspectRatio(aspectRatio: VideoAspectRatio) =
        updatePlaybackSettings { it.copy(aspectRatio = aspectRatio) }

    fun setPreferredAudioLanguage(language: AudioLanguagePreference) =
        updatePlaybackSettings { it.copy(preferredAudioLanguage = language) }

    fun setPreferredSubtitleLanguage(language: SubtitleLanguagePreference) =
        updatePlaybackSettings { it.copy(preferredSubtitleLanguage = language) }

    fun setSubtitlePosition(position: SubtitlePosition) =
        updatePlaybackSettings { it.copy(subtitlePosition = position) }

    fun setSubtitleTextSizeScale(scale: Float) =
        updatePlaybackSettings {
            it.copy(
                subtitleTextSizeScale = scale.coerceIn(
                    SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE,
                    SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE
                )
            )
        }

    fun setSubtitleFontFamily(fontFamily: SubtitleFontFamily) =
        updatePlaybackSettings { it.copy(subtitleFontFamily = fontFamily) }

    fun setSubtitleBold(bold: Boolean) =
        updatePlaybackSettings { it.copy(subtitleBold = bold) }

    fun setSubtitleTextColorHex(colorHex: Long) =
        updatePlaybackSettings { it.copy(subtitleTextColorHex = colorHex) }

    fun setSubtitleBackgroundStyle(style: SubtitleBackgroundStyle) =
        updatePlaybackSettings { it.copy(subtitleBackgroundStyle = style) }

    fun setSubtitleEdgeStyle(style: SubtitleEdgeStyle) =
        updatePlaybackSettings { it.copy(subtitleEdgeStyle = style) }

    fun setDialogueBoostEnabled(enabled: Boolean) =
        updatePlaybackSettings { it.copy(dialogueBoostEnabled = enabled) }

    fun updateLiveSubtitleStyle(
        textSizeScale: Float,
        textColorHex: Long,
        backgroundStyle: SubtitleBackgroundStyle
    ) = updatePlaybackSettings {
        it.copy(
            subtitleTextSizeScale = textSizeScale.coerceIn(
                SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE,
                SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE
            ),
            subtitleTextColorHex = textColorHex,
            subtitleBackgroundStyle = backgroundStyle
        )
    }

    fun resetSubtitleStyle() =
        updatePlaybackSettings { it.resetSubtitleStyle() }

    fun updateAppSettings(
        syncToCloud: Boolean = true,
        transform: (AppSettings) -> AppSettings
    ) {
        val updated = transform(_appSettings.value).normalized()
        repository.saveAppSettings(updated, updateTimestamp = syncToCloud)
        _appSettings.value = updated
        if (syncToCloud) {
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun showAppSettingsDialog(focusSection: String?) {
        _appSettingsSection.value = focusSection
    }

    fun setAppThemeMode(mode: AppThemeMode) =
        updateAppSettings { it.copy(themeMode = mode) }

    fun setAppLanguage(language: AppLanguage) =
        updateAppSettings { it.copy(language = language) }

    fun setShowSplashAnimation(enabled: Boolean) =
        updateAppSettings { it.copy(showSplashAnimation = enabled) }

    fun setPlayIntroSound(enabled: Boolean) =
        updateAppSettings { it.copy(playIntroSound = enabled) }

    fun toggleHomeCategoryVisibility(categoryId: String, isVisible: Boolean) {
        updateAppSettings { current ->
            val currentHidden = current.hiddenHomeCategoryIds
            val newHidden = if (isVisible) currentHidden - categoryId else currentHidden + categoryId
            current.copy(hiddenHomeCategoryIds = newHidden)
        }
    }

    fun saveOmdbApiKey(apiKey: String): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) return false
        repository.saveOmdbApiKey(trimmed)
        _omdbApiKey.value = trimmed
        omdbClient.clearCache()
        val account = _userAccount.value
        if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
        return true
    }

    fun clearOmdbApiKey() {
        repository.clearOmdbApiKey()
        _omdbApiKey.value = ""
        omdbClient.clearCache()
        val account = _userAccount.value
        if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun setAppOrientationMode(mode: AppOrientationMode) =
        updateAppSettings { it.copy(orientationMode = mode) }

    fun setAutoCheckUpdates(enabled: Boolean) {
        updateAppSettings { it.copy(autoCheckUpdates = enabled) }
        UpdateWorkScheduler.syncSchedule(getApplication(), enabled)
    }

    fun setUpdateFeedUrl(rawUrl: String): String {
        val normalized = AppUpdateHelper.normalizeFeedUrl(rawUrl)
        updateAppSettings {
            it.copy(
                updateFeedUrl = normalized,
                dismissedUpdateVersion = "",
                lastNotifiedUpdateVersion = ""
            )
        }
        return normalized
    }

    fun resetUpdateFeedUrl(): String {
        return setUpdateFeedUrl(AppUpdateHelper.DEFAULT_UPDATE_FEED_URL)
    }

    private fun scheduleSilentStartupUpdateCheck() {
        if (!_appSettings.value.autoCheckUpdates) return
        viewModelScope.launch {
            delay(2_500L)
            checkForAppUpdates(manual = false)
        }
    }

    fun handleNotificationUpdateTap() {
        UpdateNotificationHelper.cancelUpdateNotification(getApplication())
        when (_appUpdateState.value) {
            is AppUpdateState.Available,
            is AppUpdateState.Downloading,
            is AppUpdateState.ReadyToInstall -> {
                _isUpdateDialogVisible.value = true
            }
            else -> {
                checkForAppUpdates(manual = true)
            }
        }
    }

    // --- NEW EPISODE TRACKING & IN-APP / PHONE NOTIFICATIONS ---

    fun refreshUnseenNewEpisodes() {
        _unseenNewEpisodes.value = repository.getUnseenNewEpisodes()
    }

    fun markUnseenNewEpisodesSeen(seriesIds: Collection<String>? = null) {
        val idsToCancel = seriesIds ?: _unseenNewEpisodes.value.map { it.seriesId }
        val remaining = repository.markUnseenNewEpisodesSeen(seriesIds)
        _unseenNewEpisodes.value = remaining
        idsToCancel.forEach { id ->
            NewEpisodeNotificationHelper.cancelSeriesNotification(getApplication(), id)
        }
    }

    fun openUnseenNewEpisodeDetail(episode: UnseenNewEpisode) {
        markUnseenNewEpisodesSeen(null)
        openContentDetail(episode.toContentItem())
    }

    fun handleNotificationSeriesTap(seriesId: String, contentItem: ContentItem) {
        if (seriesId.isNotBlank()) {
            markUnseenNewEpisodesSeen(listOf(seriesId))
            NewEpisodeNotificationHelper.cancelSeriesNotification(getApplication(), seriesId)
        }
        openContentDetail(contentItem)
    }

    fun hasPromptedNotificationPermission(): Boolean = repository.hasPromptedNotificationPermission()

    fun markNotificationPermissionPrompted() {
        repository.markNotificationPermissionPrompted()
    }

    private fun scheduleLightweightStartupEpisodeCheck() {
        if (startupEpisodeCheckJob?.isActive == true) return
        startupEpisodeCheckJob = viewModelScope.launch {
            delay(3_200L)
            val now = System.currentTimeMillis()
            val lastChecked = repository.getLastEpisodeCheckAt()
            if (lastChecked > 0L && (now - lastChecked) < 10L * 60_000L) {
                refreshUnseenNewEpisodes()
                return@launch
            }
            runCatching {
                val result = newEpisodeChecker.checkTrackedSeries(maxSeriesToCheck = 15)
                _unseenNewEpisodes.value = result.allUnseen
            }
        }
    }

    private fun recordSeriesBaselineFromItemIfNeeded(item: ContentItem) {
        if (!EpisodeTrackingHelper.isSeriesCandidate(item)) return
        val seriesId = EpisodeTrackingHelper.canonicalSeriesId(item.detailUrl)
        if (seriesId.isBlank()) return
        if (!baselineCheckedSeriesIds.add(seriesId)) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                newEpisodeChecker.recordInitialBaselineIfMissing(
                    TrackedSeriesRef(
                        seriesId = seriesId,
                        title = item.title,
                        detailUrl = item.detailUrl,
                        posterUrl = item.posterUrl,
                        category = item.category.ifBlank { "Dizi" },
                        providerName = item.providerName,
                        year = item.year
                    )
                )
            }
        }
    }

    private fun recordSeriesBaselineFromProgressIfNeeded(progress: WatchProgress) {
        if (!EpisodeTrackingHelper.isSeriesProgress(progress)) return
        val detailUrl = progress.contentDetailUrl.trim().ifBlank { progress.episodeUrl.trim() }
        val seriesId = EpisodeTrackingHelper.canonicalSeriesId(detailUrl)
        if (seriesId.isBlank()) return
        if (!baselineCheckedSeriesIds.add(seriesId)) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                newEpisodeChecker.recordInitialBaselineIfMissing(
                    TrackedSeriesRef(
                        seriesId = seriesId,
                        title = progress.title,
                        detailUrl = detailUrl,
                        posterUrl = progress.posterUrl.ifBlank { progress.backdropUrl },
                        category = progress.category.ifBlank { "Dizi" },
                        providerName = if (detailUrl.startsWith("tmdb://", ignoreCase = true)) "TMDb" else "",
                        year = progress.year
                    )
                )
            }
        }
    }

    private fun syncSeriesEpisodeBaselineOnDetailOpened(
        detailUrl: String,
        latestAiredKey: String? = null,
        episodes: List<Episode> = emptyList()
    ) {
        val seriesId = EpisodeTrackingHelper.canonicalSeriesId(detailUrl)
        if (seriesId.isBlank()) return
        if (_unseenNewEpisodes.value.any { it.seriesId == seriesId }) {
            markUnseenNewEpisodesSeen(listOf(seriesId))
        }
        val keyToRecord = latestAiredKey?.takeIf { it.isNotBlank() }
            ?: EpisodeTrackingHelper.extractLatestEpisode(episodes)?.first?.storageKey
            ?: return
        baselineCheckedSeriesIds.add(seriesId)
        repository.saveLastKnownEpisode(seriesId, keyToRecord)
    }

    fun checkForAppUpdates(manual: Boolean = true) {
        if (_appUpdateState.value is AppUpdateState.Downloading) {
            if (manual) _isUpdateDialogVisible.value = true
            return
        }
        viewModelScope.launch {
            _appUpdateState.value = AppUpdateState.Checking
            val feedUrl = _appSettings.value.updateFeedUrl.ifBlank { AppUpdateHelper.DEFAULT_UPDATE_FEED_URL }
            val result = appUpdateManager.checkForUpdate(
                feedUrl = feedUrl,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            result.onSuccess { info ->
                if (info == null) {
                    _appUpdateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                } else {
                    _appUpdateState.value = AppUpdateState.Available(info)
                    val dismissed = _appSettings.value.dismissedUpdateVersion
                    if (manual || info.mandatory || !dismissed.equals(info.versionName, ignoreCase = true)) {
                        UpdateNotificationHelper.cancelUpdateNotification(getApplication())
                        _isUpdateDialogVisible.value = true
                    }
                }
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateState.Error(
                    message = err.message ?: "Güncelleme kontrol edilemedi",
                    isSilent = !manual
                )
            }
        }
    }

    fun openUpdateDialog() {
        UpdateNotificationHelper.cancelUpdateNotification(getApplication())
        _isUpdateDialogVisible.value = true
    }

    fun dismissAppUpdateDialog(remindLater: Boolean = false) {
        val state = _appUpdateState.value
        if (state is AppUpdateState.Available && state.info.mandatory) return
        if (remindLater && state is AppUpdateState.Available) {
            updateAppSettings(syncToCloud = false) {
                it.copy(dismissedUpdateVersion = state.info.versionName)
            }
        }
        UpdateNotificationHelper.cancelUpdateNotification(getApplication())
        _isUpdateDialogVisible.value = false
    }

    fun startAppUpdateDownload() {
        val info = when (val st = _appUpdateState.value) {
            is AppUpdateState.Available -> st.info
            is AppUpdateState.ReadyToInstall -> st.info
            else -> return
        }
        UpdateNotificationHelper.cancelUpdateNotification(getApplication())
        updateDownloadJob?.cancel()
        _isUpdateDialogVisible.value = true
        updateDownloadJob = viewModelScope.launch {
            _appUpdateState.value = AppUpdateState.Downloading(
                info = info,
                downloadedBytes = 0L,
                totalBytes = info.apkSizeBytes,
                progressPercent = 0
            )
            val result = appUpdateManager.downloadApk(info) { downloaded, total, percent ->
                _appUpdateState.value = AppUpdateState.Downloading(
                    info = info,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progressPercent = percent
                )
            }
            result.onSuccess { apkFile ->
                val canInstall = appUpdateManager.canRequestPackageInstalls()
                _appUpdateState.value = AppUpdateState.ReadyToInstall(
                    info = info,
                    apkFilePath = apkFile.absolutePath,
                    needsInstallPermission = !canInstall
                )
                if (canInstall) {
                    launchApkInstaller(apkFile)
                }
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateState.Error(
                    message = err.message ?: "Güncelleme indirilemedi",
                    isSilent = false
                )
            }
        }
    }

    fun cancelAppUpdateDownload() {
        val prevInfo = (_appUpdateState.value as? AppUpdateState.Downloading)?.info
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _appUpdateState.value = if (prevInfo != null) {
            AppUpdateState.Available(prevInfo)
        } else {
            AppUpdateState.Idle
        }
    }

    fun installDownloadedUpdate() {
        val ready = _appUpdateState.value as? AppUpdateState.ReadyToInstall ?: return
        val apkFile = File(ready.apkFilePath)
        if (!apkFile.exists()) {
            _appUpdateState.value = AppUpdateState.Available(ready.info)
            startAppUpdateDownload()
            return
        }
        if (!appUpdateManager.canRequestPackageInstalls()) {
            _appUpdateState.value = ready.copy(needsInstallPermission = true)
            openInstallPermissionSettings()
            return
        }
        _appUpdateState.value = ready.copy(needsInstallPermission = false)
        launchApkInstaller(apkFile)
    }

    fun openInstallPermissionSettings() {
        val app = getApplication<Application>()
        val primaryIntent = appUpdateManager.buildInstallPermissionIntent()
        val launchedPrimary = primaryIntent != null && runCatching {
            app.startActivity(primaryIntent)
        }.isSuccess
        if (launchedPrimary) return

        // Amazon Fire OS / custom TV OS fallbacks where ACTION_MANAGE_UNKNOWN_APP_SOURCES may not exist
        val fallbackIntents = listOf(
            android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:${app.packageName}")
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        for (fallback in fallbackIntents) {
            if (runCatching { app.startActivity(fallback) }.isSuccess) break
        }
    }

    private fun launchApkInstaller(apkFile: File) {
        runCatching {
            val intent = appUpdateManager.buildInstallApkIntent(apkFile)
            getApplication<Application>().startActivity(intent)
        }.onFailure { err ->
            _appUpdateState.value = AppUpdateState.Error(
                message = "Kurulum başlatılamadı: ${err.localizedMessage ?: "Bilinmeyen hata"}",
                isSilent = false
            )
        }
    }

    private fun buildSelectedContentItem(): ContentItem? {
        val detail = _selectedContentDetail.value
        val baseItem = currentSelectedContentItem
        val detailUrl = currentContentDetailUrl.ifBlank { baseItem?.detailUrl.orEmpty() }
        if (detailUrl.isBlank()) return null

        val normalizedCategory = when {
            detail?.isSeries == true -> "Dizi"
            baseItem?.category?.isNotBlank() == true -> baseItem.category
            detail?.category?.isNotBlank() == true -> detail.category
            else -> "Film"
        }

        return ContentItem(
            id = baseItem?.id?.ifBlank { detailUrl } ?: detailUrl,
            title = detail?.title?.ifBlank { baseItem?.title.orEmpty() } ?: baseItem?.title.orEmpty(),
            posterUrl = detail?.posterUrl?.ifBlank { baseItem?.posterUrl.orEmpty() } ?: baseItem?.posterUrl.orEmpty(),
            detailUrl = detailUrl,
            category = normalizedCategory,
            providerName = baseItem?.providerName?.ifBlank {
                if (detailUrl.startsWith("tmdb://", ignoreCase = true)) "TMDb"
                else _activeProvider.value?.name.orEmpty()
            } ?: "",
            year = detail?.year?.ifBlank { baseItem?.year.orEmpty() } ?: baseItem?.year.orEmpty(),
            rating = baseItem?.rating.orEmpty()
        )
    }

    fun findAdjacentEpisodesForCurrentPlayback(): AdjacentEpisodes {
        val detail = _selectedContentDetail.value ?: return AdjacentEpisodes()
        val currentEpUrl = _currentPlayingEpisodeUrl.value.ifBlank {
            activeWatchProgressMeta?.episodeUrl.orEmpty()
        }
        return PlayerPlaybackHelper.findAdjacentEpisodes(detail.episodes, currentEpUrl)
    }

    fun isCurrentPlaybackSeries(): Boolean {
        val detail = _selectedContentDetail.value
        if (detail != null && (detail.isSeries || detail.episodes.size > 1)) return true
        return activeWatchProgressMeta?.isSeries == true
    }

    fun findPreviousEpisodeForCurrentPlayback(): Episode? {
        return findAdjacentEpisodesForCurrentPlayback().previous
    }

    fun findNextEpisodeForCurrentPlayback(): Episode? {
        return findAdjacentEpisodesForCurrentPlayback().next
    }

    fun playPreviousEpisodeIfAvailable(): Boolean {
        val prev = findPreviousEpisodeForCurrentPlayback() ?: return false
        playEpisode(prev, startFromBeginning = true)
        return true
    }

    fun playNextEpisodeIfAvailable(): Boolean {
        val next = findNextEpisodeForCurrentPlayback() ?: return false
        playEpisode(next, startFromBeginning = true)
        return true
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

    fun updateProviderDomain(
        provider: SiteProvider,
        userInput: String,
        newName: String? = null
    ): Boolean {
        val updated = repository.updateProviderDomain(provider, userInput, newName) ?: return false
        clearProviderMatchCaches()
        refreshManagedProviders()
        if (_activeProvider.value?.name.equals(provider.name, ignoreCase = true) ||
            _activeProvider.value?.mainUrl == provider.mainUrl
        ) {
            _activeProvider.value = updated
        }
        syncManager.scheduleDebouncedAutoSync()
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
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        if (M3uPlaylistParser.isLikelyM3uUrl(added.mainUrl)) {
            activateRemoteRepoAsM3uIfApplicableAsync(added.name, added.mainUrl)
        }
        android.util.Log.d("FalconTV", "Added custom site provider: ${added.name} -> ${added.mainUrl}")
        return true
    }

    fun removeCustomSiteProvider(provider: SiteProvider) {
        val wasActive = _activeProvider.value?.name.equals(provider.name, ignoreCase = true) ||
            _activeProvider.value?.mainUrl == provider.mainUrl
        repository.removeSiteProvider(provider)
        clearProviderMatchCaches()
        refreshManagedProviders()
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        if (wasActive) {
            val next = _providers.value.firstOrNull { it.isEnabled } ?: _providers.value.firstOrNull()
            _activeProvider.value = next
            if (next != null) {
                fetchCatalogForActiveProvider()
            }
        }
    }

    fun getDeletedProvidersCount(): Int = repository.getDeletedProvidersCount()

    fun restoreDeletedSiteProviders() {
        repository.restoreDeletedSiteProviders()
        clearProviderMatchCaches()
        refreshManagedProviders()
    }

    fun resolveProviderDisplayHost(provider: SiteProvider): String =
        SiteDomainHelper.extractHostDisplay(repository.resolveProviderUrl(provider))

    fun resolveProviderFullUrl(provider: SiteProvider): String =
        repository.resolveProviderUrl(provider)

    fun showSourceDialog(show: Boolean) {
        if (show) {
            syncManager.checkCloudUpdatesIfDueAsync()
        }
        _isSourceDialogVisible.value = show
    }

    fun setActiveMainTab(tab: String) {
        _activeMainTab.value = tab
        when (tab) {
            "Listem" -> _activeBottomTab.value = BottomNavTab.MY_LIST
            "Tümü", "Filmler", "Diziler", "Film", "Dizi" -> _activeBottomTab.value = BottomNavTab.HOME
        }
        _activeFolder.value = null
        _selectedCategory.value = "Tümü"
        if (_searchQuery.value.isNotEmpty() || _isRemoteSearchResult.value) {
            _searchQuery.value = ""
            restoreCatalogAfterSearch()
        }
    }

    private fun ensureMoviesCatalogReady() {
        val query = buildMovieQueryKey()
        val cached = movieDiscoverCache[query]
        if (cached == null || cached.items.isEmpty()) {
            loadMoviesCatalog(forceRefresh = false)
        } else {
            _movieGenreState.value = CatalogUiState.Success(cached.items)
            _moviePaginationState.value = CatalogPaginationState(
                currentPage = cached.currentPage,
                totalPages = cached.totalPages,
                isLoadingMore = false,
                hasMore = cached.hasMore
            )
        }
    }

    private fun ensureSeriesCatalogReady() {
        val query = buildSeriesQueryKey()
        val cached = seriesDiscoverCache[query]
        if (cached == null || cached.items.isEmpty()) {
            loadSeriesCatalog(forceRefresh = false)
        } else {
            _seriesGenreState.value = CatalogUiState.Success(cached.items)
            _seriesPaginationState.value = CatalogPaginationState(
                currentPage = cached.currentPage,
                totalPages = cached.totalPages,
                isLoadingMore = false,
                hasMore = cached.hasMore
            )
        }
    }

    private fun ensurePlatformsReady() {
        enrichPlatformLogosIfNeeded()
        val current = _selectedPlatform.value
        if (current != null && platformContentCache[current.id] == null) {
            loadContentForPlatform(current)
        }
    }

    fun setDiscoverFilterTab(filter: String) {
        val normalized = if (filter == "Platformlar") "Tümü" else filter
        _discoverFilterTab.value = normalized
        when (normalized) {
            "Filmler", "Film" -> ensureMoviesCatalogReady()
            "Diziler", "Dizi" -> ensureSeriesCatalogReady()
            else -> {
                ensurePlatformsReady()
                ensureMoviesCatalogReady()
                ensureSeriesCatalogReady()
            }
        }
    }

    fun openDiscoverTab(filter: String = "Tümü") {
        _discoverFilterTab.value = if (filter == "Platformlar") "Tümü" else filter
        selectBottomTab(BottomNavTab.DISCOVER)
    }

    fun openDiscoverPlatform(platform: StreamingPlatform) {
        selectHomePlatform(platform)
        selectPlatform(platform)
        selectBottomTab(BottomNavTab.PLATFORMS)
    }

    fun selectBottomTab(tab: BottomNavTab) {
        val resolvedTab = when (tab) {
            BottomNavTab.MOVIES -> {
                _discoverFilterTab.value = "Filmler"
                BottomNavTab.DISCOVER
            }
            BottomNavTab.SERIES -> {
                _discoverFilterTab.value = "Diziler"
                BottomNavTab.DISCOVER
            }
            BottomNavTab.PLATFORMS -> BottomNavTab.PLATFORMS
            else -> tab
        }

        _activeBottomTab.value = resolvedTab
        _activeMainTab.value = if (resolvedTab == BottomNavTab.MY_LIST) "Listem" else "Tümü"
        _activeFolder.value = null
        _activeSeeAllCategory.value = null
        if (_searchQuery.value.isNotEmpty() || _isRemoteSearchResult.value) {
            _searchQuery.value = ""
            restoreCatalogAfterSearch()
        }
        when (resolvedTab) {
            BottomNavTab.HOME -> Unit
            BottomNavTab.DISCOVER -> {
                setDiscoverFilterTab(_discoverFilterTab.value)
            }
            BottomNavTab.LIVE_TV -> {
                syncManager.checkCloudUpdatesIfDueAsync()
                refreshEpgIfStale()
            }
            BottomNavTab.MY_LIST -> Unit
            BottomNavTab.SETTINGS -> Unit
            BottomNavTab.MOVIES,
            BottomNavTab.SERIES -> Unit
            BottomNavTab.PLATFORMS -> ensurePlatformsReady()
        }
    }

    private fun buildMovieQueryKey(
        genreId: Int = _selectedMovieGenreId.value,
        filter: FilterSortState = _movieFilterState.value
    ): DiscoverQueryKey = DiscoverQueryKey(
        isSeries = false,
        primaryGenreId = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = false),
        selectedGenres = filter.selectedGenres
            .map { DiscoveryCatalogs.normalizeGenreIdForMediaType(it, isSeries = false) }
            .filter { it > 0 }
            .toSet(),
        minRating = filter.minRating,
        selectedPlatforms = filter.selectedPlatforms,
        minYear = filter.minYear,
        maxYear = filter.maxYear,
        sortOrder = filter.sortOrder,
        trDubOnly = filter.trDubOnly,
        originFilter = filter.originFilter
    )

    private fun buildSeriesQueryKey(
        genreId: Int = _selectedSeriesGenreId.value,
        filter: FilterSortState = _seriesFilterState.value
    ): DiscoverQueryKey = DiscoverQueryKey(
        isSeries = true,
        primaryGenreId = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = true),
        selectedGenres = filter.selectedGenres
            .map { DiscoveryCatalogs.normalizeGenreIdForMediaType(it, isSeries = true) }
            .filter { it > 0 }
            .toSet(),
        minRating = filter.minRating,
        selectedPlatforms = filter.selectedPlatforms,
        minYear = filter.minYear,
        maxYear = filter.maxYear,
        sortOrder = filter.sortOrder,
        trDubOnly = filter.trDubOnly,
        originFilter = filter.originFilter
    )

    private suspend fun fetchDiscoverCatalogPage(
        query: DiscoverQueryKey,
        page: Int
    ): DiscoverPageFetchResult {
        val effectiveGenres = buildList {
            if (query.primaryGenreId > 0) add(query.primaryGenreId)
            query.selectedGenres.filter { it > 0 }.forEach { add(it) }
        }.distinct()

        val sortBy = when (query.sortOrder) {
            SortOrder.DEFAULT -> "popularity.desc"
            SortOrder.RATING_DESC -> "vote_average.desc"
            SortOrder.YEAR_DESC -> if (query.isSeries) "first_air_date.desc" else "primary_release_date.desc"
            SortOrder.TITLE_ASC -> if (query.isSeries) "name.asc" else "title.asc"
        }

        val todayIso = HomeCategoryDateHelper.todayIso()
        val dateGte = query.minYear?.let { "$it-01-01" }
        val dateLte = when {
            query.maxYear != null -> "${query.maxYear}-12-31"
            query.sortOrder == SortOrder.YEAR_DESC -> todayIso
            else -> null
        }

        val voteAverageGte = query.minRating.takeIf { it > 0.0 }
        val initialVoteCountGte = when {
            query.sortOrder == SortOrder.RATING_DESC -> if (query.isSeries) 50 else 100
            voteAverageGte != null -> if (query.isSeries) 30 else 50
            query.sortOrder == SortOrder.YEAR_DESC || query.sortOrder == SortOrder.TITLE_ASC -> 10
            else -> null
        }

        val matchedPlatforms = if (query.selectedPlatforms.isNotEmpty()) {
            DiscoveryCatalogs.DEFAULT_PLATFORMS.filter { it.id in query.selectedPlatforms }
        } else {
            emptyList()
        }
        val platformFilterParams = DiscoveryCatalogs.buildDiscoverFilterPlatformParams(
            platforms = matchedPlatforms,
            isSeries = query.isSeries
        )
        // Seçilen platform(lar) ilgili uç noktayı desteklemiyorsa (ör. sadece TV ağı olan platformda Film sekmesi)
        // filtresiz genel popüler listeye düşmesini kesinlikle engelle.
        if (matchedPlatforms.isNotEmpty() && !platformFilterParams.hasAnyPlatformFilter) {
            return DiscoverPageFetchResult(emptyList(), 0, true)
        }
        val watchProviderIds = platformFilterParams.watchProviderIds
        val networkIds = if (watchProviderIds.isEmpty()) platformFilterParams.networkIds else emptyList()
        val companyIds = platformFilterParams.companyIds
        val platformOriginCountry = platformFilterParams.originCountry
        val watchRegion = when {
            watchProviderIds.isNotEmpty() -> {
                if (matchedPlatforms.all { it.watchRegion.equals("US", ignoreCase = true) }) "US" else "TR"
            }
            query.trDubOnly -> "TR"
            else -> null
        }
        val monetization = if (query.trDubOnly && watchProviderIds.isEmpty() && networkIds.isEmpty() && companyIds.isEmpty()) {
            "flatrate|free|ads|rent|buy"
        } else {
            null
        }
        val platformsTag = query.selectedPlatforms.takeIf { it.isNotEmpty() }?.toList()
        val singleGenreLabel = if (effectiveGenres.size == 1) {
            val list = if (query.isSeries) seriesGenres else movieGenres
            list.firstOrNull { it.id == effectiveGenres.first() }?.name
        } else {
            null
        }

        val withOrigLang = when (query.originFilter) {
            OriginFilter.LOCAL -> "tr"
            else -> null
        }
        val withoutOrigLang = when (query.originFilter) {
            OriginFilter.FOREIGN -> "tr"
            else -> null
        }

        val singleFilterPlatform = matchedPlatforms.singleOrNull()
        val singleFilterPlatformLogoUrl = singleFilterPlatform?.let { resolveStreamingPlatformLogoUrl(it) }

        suspend fun runQuery(
            voteCountOverride: Int?,
            origLangOverride: String? = null,
            withoutOrigLangOverride: String? = null,
            watchRegionOverride: String? = watchRegion,
            monetizationOverride: String? = monetization
        ): DiscoverPageFetchResult {
            val effectiveWithLang = origLangOverride ?: withOrigLang
            val effectiveWithoutLang = withoutOrigLangOverride ?: withoutOrigLang
            return if (query.isSeries) {
                val res = tmdbClient.discoverTvShowsPage(
                    genreIds = effectiveGenres,
                    watchProviderIds = watchProviderIds,
                    networkIds = networkIds,
                    companyIds = companyIds,
                    watchRegion = watchRegionOverride,
                    withWatchMonetizationTypes = monetizationOverride,
                    withOriginCountry = platformOriginCountry,
                    withOriginalLanguage = effectiveWithLang,
                    withoutOriginalLanguage = effectiveWithoutLang,
                    firstAirDateGte = dateGte,
                    firstAirDateLte = dateLte,
                    voteCountGte = voteCountOverride,
                    voteAverageGte = voteAverageGte,
                    page = page,
                    sortBy = sortBy
                )
                val body = res.getOrNull() ?: return DiscoverPageFetchResult(emptyList(), 0, false)
                val mapped = body.results.mapNotNull { tv ->
                    if (tv.name.isBlank() || tv.fullPosterUrl.isBlank()) null
                    else ContentItem(
                        id = "tmdb_tv_${tv.id}",
                        title = tv.name,
                        posterUrl = tv.fullPosterUrl,
                        backdropUrl = tv.fullBackdropUrl.takeIf { it.isNotBlank() },
                        detailUrl = "tmdb://tv/${tv.id}?title=${URLEncoder.encode(tv.name, "UTF-8")}",
                        category = singleGenreLabel ?: DiscoveryCatalogs.resolveGenreName(tv.genreIds, isMovie = false),
                        providerName = singleFilterPlatform?.name ?: "TMDb",
                        year = tv.releaseYear,
                        rating = DiscoveryCatalogs.formatImdbScore(tv.voteAverage),
                        genreIds = tv.genreIds,
                        platforms = platformsTag,
                        platformLogoUrl = singleFilterPlatformLogoUrl,
                        isPlatformLogoSquare = singleFilterPlatformLogoUrl != null,
                        isAdult = tv.adult
                    )
                }.distinctBy { it.id }
                    .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                    .let { applyCachedPlatformLogos(it) }
                DiscoverPageFetchResult(
                    items = mapped,
                    totalPages = body.totalPages.coerceIn(1, 500),
                    isSuccess = true
                )
            } else {
                val res = tmdbClient.discoverMoviesPage(
                    genreIds = effectiveGenres,
                    watchProviderIds = watchProviderIds,
                    companyIds = companyIds,
                    watchRegion = watchRegionOverride,
                    withWatchMonetizationTypes = monetizationOverride,
                    withOriginCountry = platformOriginCountry,
                    withOriginalLanguage = effectiveWithLang,
                    withoutOriginalLanguage = effectiveWithoutLang,
                    primaryReleaseDateGte = dateGte,
                    primaryReleaseDateLte = dateLte,
                    voteCountGte = voteCountOverride,
                    voteAverageGte = voteAverageGte,
                    page = page,
                    sortBy = sortBy
                )
                val body = res.getOrNull() ?: return DiscoverPageFetchResult(emptyList(), 0, false)
                val mapped = body.results.mapNotNull { m ->
                    if (m.title.isBlank() || m.fullPosterUrl.isBlank()) null
                    else ContentItem(
                        id = "tmdb_movie_${m.id}",
                        title = m.title,
                        posterUrl = m.fullPosterUrl,
                        backdropUrl = m.fullBackdropUrl.takeIf { it.isNotBlank() },
                        detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                        category = singleGenreLabel ?: DiscoveryCatalogs.resolveGenreName(m.genreIds, isMovie = true),
                        providerName = singleFilterPlatform?.name ?: "TMDb",
                        year = m.releaseYear,
                        rating = DiscoveryCatalogs.formatImdbScore(m.voteAverage),
                        genreIds = m.genreIds,
                        platforms = platformsTag,
                        platformLogoUrl = singleFilterPlatformLogoUrl,
                        isPlatformLogoSquare = singleFilterPlatformLogoUrl != null,
                        isAdult = m.adult
                    )
                }.distinctBy { it.id }
                    .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                    .let { applyCachedPlatformLogos(it) }
                DiscoverPageFetchResult(
                    items = mapped,
                    totalPages = body.totalPages.coerceIn(1, 500),
                    isSuccess = true
                )
            }
        }

        var result = runQuery(voteCountOverride = initialVoteCountGte)
        if (page == 1 && result.isSuccess && result.items.size < 6 && initialVoteCountGte != null) {
            val relaxed = runQuery(voteCountOverride = null)
            if (relaxed.isSuccess && relaxed.items.size > result.items.size) {
                result = relaxed
            }
        }
        if (page == 1 && result.isSuccess && result.items.isEmpty() && query.trDubOnly && monetization != null) {
            val trFallback = runQuery(
                voteCountOverride = null,
                origLangOverride = "tr",
                watchRegionOverride = null,
                monetizationOverride = null
            )
            if (trFallback.isSuccess && trFallback.items.isNotEmpty()) {
                result = trFallback
            }
        }
        return result
    }

    fun selectMovieGenre(genreId: Int) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = false)
        _selectedMovieGenreId.value = normalized
        loadMoviesCatalog(forceRefresh = false)
    }

    fun applyMovieQuickFilter(genreId: Int, filterModifier: (FilterSortState) -> FilterSortState) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = false)
        _selectedMovieGenreId.value = normalized
        _movieFilterState.value = filterModifier(_movieFilterState.value)
        loadMoviesCatalog(forceRefresh = false)
    }

    fun loadMoviesForGenre(genreId: Int) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = false)
        _selectedMovieGenreId.value = normalized
        loadMoviesCatalog(forceRefresh = true)
    }

    fun loadMoviesCatalog(forceRefresh: Boolean = false) {
        val query = buildMovieQueryKey()
        if (!forceRefresh) {
            val cached = movieDiscoverCache[query]
            if (cached != null && cached.items.isNotEmpty()) {
                movieGenreJob?.cancel()
                movieLoadMoreJob?.cancel()
                _movieGenreState.value = CatalogUiState.Success(cached.items)
                _moviePaginationState.value = CatalogPaginationState(
                    currentPage = cached.currentPage,
                    totalPages = cached.totalPages,
                    isLoadingMore = false,
                    hasMore = cached.hasMore
                )
                return
            }
        }

        movieGenreJob?.cancel()
        movieLoadMoreJob?.cancel()
        movieGenreJob = viewModelScope.launch {
            _movieGenreState.value = CatalogUiState.Loading
            _moviePaginationState.value = CatalogPaginationState(
                currentPage = 0,
                totalPages = Int.MAX_VALUE,
                isLoadingMore = false,
                hasMore = true
            )

            val firstPage = fetchDiscoverCatalogPage(query, page = 1)
            if (buildMovieQueryKey() != query) return@launch

            var mergedItems = firstPage.items
            var loadedPage = 1
            var totalPages = firstPage.totalPages

            if (firstPage.isSuccess && mergedItems.size < 12 && totalPages > 1) {
                val secondPage = fetchDiscoverCatalogPage(query, page = 2)
                if (buildMovieQueryKey() != query) return@launch
                if (secondPage.isSuccess) {
                    val seenIds = mergedItems.mapTo(HashSet(mergedItems.size + secondPage.items.size)) { it.id }
                    mergedItems = mergedItems + secondPage.items.filter { seenIds.add(it.id) }
                    loadedPage = 2
                    totalPages = maxOf(totalPages, secondPage.totalPages)
                }
            }

            if (mergedItems.isNotEmpty()) {
                val withCachedLogos = applyCachedPlatformLogos(mergedItems)
                val cachedState = CachedDiscoverPageState(
                    items = withCachedLogos,
                    currentPage = loadedPage,
                    totalPages = totalPages.coerceAtLeast(loadedPage)
                )
                movieDiscoverCache[query] = cachedState
                _movieGenreState.value = CatalogUiState.Success(withCachedLogos)
                _moviePaginationState.value = CatalogPaginationState(
                    currentPage = cachedState.currentPage,
                    totalPages = cachedState.totalPages,
                    isLoadingMore = false,
                    hasMore = cachedState.hasMore
                )
                enrichPlatformLogosForItems(withCachedLogos, maxItems = 12)
            } else {
                _moviePaginationState.value = CatalogPaginationState(
                    currentPage = 0,
                    totalPages = 0,
                    isLoadingMore = false,
                    hasMore = false
                )
                _movieGenreState.value = if (firstPage.isSuccess && query.hasAnyFilter) {
                    CatalogUiState.Error("EMPTY_FILTER")
                } else {
                    CatalogUiState.Error("Bu tür için film listesi yüklenemedi.")
                }
            }
        }
    }

    fun loadNextMoviesPage() {
        val pagination = _moviePaginationState.value
        if (pagination.isLoadingMore || !pagination.hasMore || pagination.currentPage <= 0) return
        val currentSuccess = _movieGenreState.value as? CatalogUiState.Success ?: return
        val expectedQuery = buildMovieQueryKey()
        val nextPage = pagination.currentPage + 1

        _moviePaginationState.value = pagination.copy(isLoadingMore = true)
        movieLoadMoreJob?.cancel()
        movieLoadMoreJob = viewModelScope.launch {
            val pageResult = fetchDiscoverCatalogPage(expectedQuery, page = nextPage)
            if (buildMovieQueryKey() != expectedQuery) return@launch

            if (pageResult.isSuccess) {
                val latestItems = (_movieGenreState.value as? CatalogUiState.Success)?.items ?: currentSuccess.items
                val seenIds = latestItems.mapTo(HashSet(latestItems.size + pageResult.items.size)) { it.id }
                val newUnique = pageResult.items.filter { seenIds.add(it.id) }
                val merged = if (newUnique.isEmpty()) latestItems else latestItems + newUnique
                val effectiveTotal = pageResult.totalPages.coerceAtLeast(nextPage)
                val hasMore = nextPage < pageResult.totalPages

                movieDiscoverCache[expectedQuery] = CachedDiscoverPageState(
                    items = merged,
                    currentPage = nextPage,
                    totalPages = effectiveTotal
                )
                _movieGenreState.value = CatalogUiState.Success(merged)
                _moviePaginationState.value = CatalogPaginationState(
                    currentPage = nextPage,
                    totalPages = effectiveTotal,
                    isLoadingMore = false,
                    hasMore = hasMore
                )
            } else {
                _moviePaginationState.value = pagination.copy(isLoadingMore = false)
            }
        }
    }

    fun selectSeriesGenre(genreId: Int) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = true)
        _selectedSeriesGenreId.value = normalized
        loadSeriesCatalog(forceRefresh = false)
    }

    fun applySeriesQuickFilter(genreId: Int, filterModifier: (FilterSortState) -> FilterSortState) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = true)
        _selectedSeriesGenreId.value = normalized
        _seriesFilterState.value = filterModifier(_seriesFilterState.value)
        loadSeriesCatalog(forceRefresh = false)
    }

    fun loadSeriesForGenre(genreId: Int) {
        val normalized = DiscoveryCatalogs.normalizeGenreIdForMediaType(genreId, isSeries = true)
        _selectedSeriesGenreId.value = normalized
        loadSeriesCatalog(forceRefresh = true)
    }

    fun loadSeriesCatalog(forceRefresh: Boolean = false) {
        val query = buildSeriesQueryKey()
        if (!forceRefresh) {
            val cached = seriesDiscoverCache[query]
            if (cached != null && cached.items.isNotEmpty()) {
                seriesGenreJob?.cancel()
                seriesLoadMoreJob?.cancel()
                _seriesGenreState.value = CatalogUiState.Success(cached.items)
                _seriesPaginationState.value = CatalogPaginationState(
                    currentPage = cached.currentPage,
                    totalPages = cached.totalPages,
                    isLoadingMore = false,
                    hasMore = cached.hasMore
                )
                return
            }
        }

        seriesGenreJob?.cancel()
        seriesLoadMoreJob?.cancel()
        seriesGenreJob = viewModelScope.launch {
            _seriesGenreState.value = CatalogUiState.Loading
            _seriesPaginationState.value = CatalogPaginationState(
                currentPage = 0,
                totalPages = Int.MAX_VALUE,
                isLoadingMore = false,
                hasMore = true
            )

            val firstPage = fetchDiscoverCatalogPage(query, page = 1)
            if (buildSeriesQueryKey() != query) return@launch

            var mergedItems = firstPage.items
            var loadedPage = 1
            var totalPages = firstPage.totalPages

            if (firstPage.isSuccess && mergedItems.size < 12 && totalPages > 1) {
                val secondPage = fetchDiscoverCatalogPage(query, page = 2)
                if (buildSeriesQueryKey() != query) return@launch
                if (secondPage.isSuccess) {
                    val seenIds = mergedItems.mapTo(HashSet(mergedItems.size + secondPage.items.size)) { it.id }
                    mergedItems = mergedItems + secondPage.items.filter { seenIds.add(it.id) }
                    loadedPage = 2
                    totalPages = maxOf(totalPages, secondPage.totalPages)
                }
            }

            if (mergedItems.isNotEmpty()) {
                val withCachedLogos = applyCachedPlatformLogos(mergedItems)
                val cachedState = CachedDiscoverPageState(
                    items = withCachedLogos,
                    currentPage = loadedPage,
                    totalPages = totalPages.coerceAtLeast(loadedPage)
                )
                seriesDiscoverCache[query] = cachedState
                _seriesGenreState.value = CatalogUiState.Success(withCachedLogos)
                _seriesPaginationState.value = CatalogPaginationState(
                    currentPage = cachedState.currentPage,
                    totalPages = cachedState.totalPages,
                    isLoadingMore = false,
                    hasMore = cachedState.hasMore
                )
                enrichPlatformLogosForItems(withCachedLogos, maxItems = 12)
            } else {
                _seriesPaginationState.value = CatalogPaginationState(
                    currentPage = 0,
                    totalPages = 0,
                    isLoadingMore = false,
                    hasMore = false
                )
                _seriesGenreState.value = if (firstPage.isSuccess && query.hasAnyFilter) {
                    CatalogUiState.Error("EMPTY_FILTER")
                } else {
                    CatalogUiState.Error("Bu tür için dizi listesi yüklenemedi.")
                }
            }
        }
    }

    fun loadNextSeriesPage() {
        val pagination = _seriesPaginationState.value
        if (pagination.isLoadingMore || !pagination.hasMore || pagination.currentPage <= 0) return
        val currentSuccess = _seriesGenreState.value as? CatalogUiState.Success ?: return
        val expectedQuery = buildSeriesQueryKey()
        val nextPage = pagination.currentPage + 1

        _seriesPaginationState.value = pagination.copy(isLoadingMore = true)
        seriesLoadMoreJob?.cancel()
        seriesLoadMoreJob = viewModelScope.launch {
            val pageResult = fetchDiscoverCatalogPage(expectedQuery, page = nextPage)
            if (buildSeriesQueryKey() != expectedQuery) return@launch

            if (pageResult.isSuccess) {
                val latestItems = (_seriesGenreState.value as? CatalogUiState.Success)?.items ?: currentSuccess.items
                val seenIds = latestItems.mapTo(HashSet(latestItems.size + pageResult.items.size)) { it.id }
                val newUnique = pageResult.items.filter { seenIds.add(it.id) }
                val merged = if (newUnique.isEmpty()) latestItems else latestItems + newUnique
                val effectiveTotal = pageResult.totalPages.coerceAtLeast(nextPage)
                val hasMore = nextPage < pageResult.totalPages

                seriesDiscoverCache[expectedQuery] = CachedDiscoverPageState(
                    items = merged,
                    currentPage = nextPage,
                    totalPages = effectiveTotal
                )
                _seriesGenreState.value = CatalogUiState.Success(merged)
                _seriesPaginationState.value = CatalogPaginationState(
                    currentPage = nextPage,
                    totalPages = effectiveTotal,
                    isLoadingMore = false,
                    hasMore = hasMore
                )
            } else {
                _seriesPaginationState.value = pagination.copy(isLoadingMore = false)
            }
        }
    }

    fun selectLiveTvCategory(category: String) {
        _selectedLiveTvCategory.value = category
    }

    fun setShowM3uManagerSheet(show: Boolean) {
        if (show) {
            syncManager.checkCloudUpdatesIfDueAsync()
        }
        _showM3uManagerSheet.value = show
    }

    fun setShowEpgManagerSheet(show: Boolean) {
        if (show) {
            _epgSources.value = epgManager.getSources()
        }
        _showEpgManagerSheet.value = show
    }

    fun addEpgSource(
        name: String,
        url: String,
        onResult: (Result<EpgSource>) -> Unit
    ) {
        viewModelScope.launch {
            val addRes = withContext(Dispatchers.IO) {
                epgManager.addSource(name, url).also { res ->
                    if (res.isSuccess) repository.markSyncLocalUpdated()
                }
            }
            addRes.onSuccess { added ->
                _epgSources.value = epgManager.getSources()
                onResult(Result.success(added))
                refreshAllEpgSources()
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
            }.onFailure { err ->
                onResult(Result.failure(err))
            }
        }
    }

    fun toggleEpgSourceEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                epgManager.setSourceEnabled(sourceId, enabled).also {
                    repository.markSyncLocalUpdated()
                }
            }
            _epgSources.value = updated
            if (updated.none { it.enabled }) {
                _liveTvEpgMap.value = emptyMap()
            } else {
                refreshAllEpgSources()
            }
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun removeEpgSource(sourceId: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                epgManager.removeSource(sourceId).also {
                    repository.markSyncLocalUpdated()
                }
            }
            _epgSources.value = updated
            if (updated.none { it.enabled }) {
                _liveTvEpgMap.value = emptyMap()
            } else {
                refreshAllEpgSources()
            }
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun refreshAllEpgSources(onResult: ((Result<Int>) -> Unit)? = null) {
        val sources = _epgSources.value.ifEmpty { epgManager.getSources() }
        val enabled = sources.filter { it.enabled && it.url.isNotBlank() }
        if (enabled.isEmpty()) {
            _liveTvEpgMap.value = emptyMap()
            onResult?.invoke(Result.success(0))
            return
        }
        epgRefreshJob?.cancel()
        epgRefreshJob = viewModelScope.launch {
            _isLoadingEpg.value = true
            try {
                val channelsSnapshot = _liveTvChannels.value
                val summary = epgManager.refreshEnabledSources(channelsSnapshot)
                _epgSources.value = summary.updatedSources
                if (summary.epgByChannelKey.isNotEmpty() || summary.failedSourceErrors.isEmpty()) {
                    _liveTvEpgMap.value = summary.epgByChannelKey
                }
                lastEpgRefreshMs = System.currentTimeMillis()
                if (summary.failedSourceErrors.isNotEmpty() && summary.matchedChannelCount == 0) {
                    onResult?.invoke(Result.failure(IllegalStateException(summary.failedSourceErrors.first())))
                } else {
                    onResult?.invoke(Result.success(summary.matchedChannelCount))
                }
            } catch (e: Exception) {
                onResult?.invoke(Result.failure(e))
            } finally {
                _isLoadingEpg.value = false
            }
        }
    }

    fun refreshEpgIfStale(minIntervalMs: Long = 15L * 60L * 1000L) {
        val sources = _epgSources.value
        if (sources.none { it.enabled && it.url.isNotBlank() }) return
        if (_isLoadingEpg.value) return
        val now = System.currentTimeMillis()
        if (lastEpgRefreshMs == 0L || (now - lastEpgRefreshMs) >= minIntervalMs) {
            refreshAllEpgSources()
        }
    }

    fun refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote: Boolean = false) {
        viewModelScope.launch {
            val payload = withContext(Dispatchers.IO) {
                repository.migrateLegacyM3uIdsIfNeeded()
                val loadedPlaylists = repository.getUserM3uPlaylists()
                val userChannels = repository.getAllEnabledM3uChannels()
                val hiddenDefaultKeys = repository.getHiddenDefaultLiveChannelKeys()
                val hiddenFolders = repository.getHiddenLiveTvFolders()
                val hiddenFolderNormKeys = hiddenFolders
                    .map { DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(it) }
                    .filter { it.isNotBlank() }
                    .toSet()
                val folderRenameMap = repository.getLiveTvFolderRenameMap()
                val visibleDefaultChannels = DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS.filterNot { ch ->
                    DiscoveryCatalogs.liveTvChannelStableKey(ch) in hiddenDefaultKeys
                }
                val combined = (visibleDefaultChannels + userChannels).filterNot { ch ->
                    val normCat = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category)
                    normCat.isNotBlank() && normCat in hiddenFolderNormKeys
                }
                val visibleUserChannels = userChannels.filterNot { ch ->
                    val normCat = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category)
                    normCat.isNotBlank() && normCat in hiddenFolderNormKeys
                }

                val activeCategoryKeys = combined
                    .map { DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(it.category) }
                    .filter { it.isNotBlank() }
                    .toSet()

                val dynamicCategories = LinkedHashSet<String>()
                dynamicCategories.add("Tümü")
                if (visibleUserChannels.isNotEmpty()) {
                    dynamicCategories.add(DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY)
                }
                DiscoveryCatalogs.LIVE_TV_CATEGORIES.forEach { cat ->
                    val normCat = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(cat)
                    if (cat == "Tümü" || (normCat in activeCategoryKeys && normCat !in hiddenFolderNormKeys)) {
                        dynamicCategories.add(cat)
                    }
                }
                visibleUserChannels.forEach { ch ->
                    val normCat = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category)
                    if (ch.category.isNotBlank() && normCat !in hiddenFolderNormKeys) {
                        dynamicCategories.add(ch.category)
                    }
                }

                val savedCategoryOrder = repository.getLiveTvFolderOrder()
                val orderedCategories = DiscoveryCatalogs.applyLiveTvCategoryOrder(
                    dynamicCategories.toList(),
                    savedCategoryOrder
                )
                val savedChannelOrderMap = repository.getLiveTvChannelOrderMap()
                val favoriteOrderedKeys = repository.getFavoriteItems().map {
                    DiscoveryCatalogs.liveTvFavoriteKey(it.detailUrl)
                }
                val orderedChannels = DiscoveryCatalogs.applyLiveTvChannelOrder(
                    channels = combined,
                    categoryOrderMap = savedChannelOrderMap,
                    favoriteOrderedKeys = favoriteOrderedKeys
                )

                val missing = if (fetchMissingRemote) {
                    loadedPlaylists.filter {
                        it.enabled && it.isRemoteUrl && repository.getCachedM3uChannels(it.id).isEmpty()
                    }
                } else {
                    emptyList()
                }
                val excludedCount = repository.getExcludedM3uItemCount()
                LiveTvRefreshPayload(
                    playlists = loadedPlaylists,
                    channels = orderedChannels,
                    categories = orderedCategories,
                    folderRenameMap = folderRenameMap,
                    missingRemote = missing,
                    excludedM3uCount = excludedCount,
                    hiddenDefaultCount = hiddenDefaultKeys.size
                )
            }

            _userM3uPlaylists.value = payload.playlists
            _liveTvChannels.value = payload.channels
            _liveTvCategories.value = payload.categories
            _liveTvFolderRenameMap.value = payload.folderRenameMap
            _excludedM3uCount.value = payload.excludedM3uCount
            _hiddenDefaultLiveChannelsCount.value = payload.hiddenDefaultCount
            if (_selectedLiveTvCategory.value !in payload.categories) {
                _selectedLiveTvCategory.value = "Tümü"
            }
            refreshEpgIfStale()

            if (payload.missingRemote.isNotEmpty()) {
                _isLoadingM3uPlaylist.value = true
                var refreshedAny = false
                try {
                    for (playlist in payload.missingRemote) {
                        var hydrated = hydrateSyncedRemoteM3uPlaylist(playlist)
                        if (hydrated.isFailure) {
                            delay(1_200L)
                            hydrated = hydrateSyncedRemoteM3uPlaylist(playlist)
                        }
                        if (hydrated.isSuccess) {
                            refreshedAny = true
                        }
                    }
                } finally {
                    _isLoadingM3uPlaylist.value = false
                }
                if (refreshedAny) {
                    lastEpgRefreshMs = 0L
                    refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                }
            }
        }
    }

    private data class LiveTvRefreshPayload(
        val playlists: List<UserM3uPlaylist>,
        val channels: List<LiveTvChannel>,
        val categories: List<String>,
        val folderRenameMap: Map<String, String>,
        val missingRemote: List<UserM3uPlaylist>,
        val excludedM3uCount: Int,
        val hiddenDefaultCount: Int
    )

    fun addM3uPlaylistFromUrl(
        rawName: String,
        rawUrl: String,
        onResult: (Result<UserM3uPlaylist>) -> Unit
    ) {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("M3U veya M3U8 bağlantı adresi girin.")))
            return
        }
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            try {
                val resolvedName = rawName.trim().ifBlank { M3uPlaylistParser.derivePlaylistNameFromUrl(trimmedUrl) }
                val normalizedUrl = M3uPlaylistParser.normalizeM3uSourceUrl(trimmedUrl)
                val playlistId = M3uPlaylistParser.canonicalM3uPlaylistId(normalizedUrl)
                val parseRes = repository.fetchAndParseM3uPlaylistFromUrl(
                    rawUrl = normalizedUrl,
                    playlistId = playlistId,
                    playlistName = resolvedName
                )
                val parsed = parseRes.getOrElse { err ->
                    onResult(Result.failure(err))
                    return@launch
                }
                val parsedChannels = parsed.channels
                if (parsedChannels.isEmpty()) {
                    onResult(Result.failure(IllegalStateException("Bu M3U adresinde oynatılabilir canlı kanal bulunamadı.")))
                    return@launch
                }
                val saved = withContext(Dispatchers.IO) {
                    repository.saveUserM3uPlaylist(
                        playlist = UserM3uPlaylist(
                            id = playlistId,
                            name = resolvedName,
                            sourceUrl = normalizedUrl,
                            rawContent = "",
                            channelCount = parsedChannels.size,
                            enabled = true,
                            addedAt = System.currentTimeMillis()
                        ),
                        parsedChannels = parsedChannels
                    )
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                onResult(Result.success(saved))
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    fun addM3uPlaylistFromUri(
        rawName: String,
        uri: android.net.Uri,
        fallbackFileName: String = "",
        onResult: (Result<UserM3uPlaylist>) -> Unit
    ) {
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            try {
                val resolvedName = rawName.trim().ifBlank { fallbackFileName.ifBlank { "Yerel M3U Listem" } }
                val playlistId = java.util.UUID.randomUUID().toString()
                val parseRes = withContext(Dispatchers.IO) {
                    runCatching {
                        val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                            ?: throw IllegalStateException("Seçilen dosya okunamadı.")
                        java.io.BufferedReader(
                            java.io.InputStreamReader(stream.buffered(64 * 1024), Charsets.UTF_8),
                            64 * 1024
                        ).use { reader ->
                            M3uPlaylistParser.parseStream(
                                reader = reader,
                                playlistId = playlistId,
                                playlistName = resolvedName
                            )
                        }
                    }
                }
                val parsed = parseRes.getOrElse { err ->
                    onResult(Result.failure(err))
                    return@launch
                }
                val parsedChannels = parsed.channels
                if (parsedChannels.isEmpty()) {
                    onResult(Result.failure(IllegalStateException("Bu M3U dosyasında oynatılabilir canlı kanal bulunamadı.")))
                    return@launch
                }
                val saved = withContext(Dispatchers.IO) {
                    val compactRaw = M3uPlaylistParser.serializeCompactM3u(parsedChannels, maxChars = 140_000)
                    repository.saveUserM3uPlaylist(
                        playlist = UserM3uPlaylist(
                            id = playlistId,
                            name = resolvedName,
                            sourceUrl = "",
                            rawContent = compactRaw,
                            channelCount = parsedChannels.size,
                            enabled = true,
                            addedAt = System.currentTimeMillis()
                        ),
                        parsedChannels = parsedChannels
                    )
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                onResult(Result.success(saved))
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    fun addM3uPlaylistFromContent(
        rawName: String,
        rawContent: String,
        onResult: (Result<UserM3uPlaylist>) -> Unit
    ) {
        val trimmedContent = rawContent.trim()
        if (trimmedContent.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("M3U / M3U8 içeriği boş olamaz.")))
            return
        }
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            try {
                val resolvedName = rawName.trim().ifBlank { "Kişisel M3U Listem" }
                val playlistId = java.util.UUID.randomUUID().toString()
                val parseRes = withContext(Dispatchers.Default) {
                    runCatching {
                        M3uPlaylistParser.parse(
                            rawText = trimmedContent,
                            playlistId = playlistId,
                            playlistName = resolvedName
                        )
                    }
                }
                val parsedChannels = parseRes.getOrElse { err ->
                    onResult(Result.failure(err))
                    return@launch
                }
                if (parsedChannels.isEmpty()) {
                    onResult(Result.failure(IllegalStateException("Bu M3U içeriğinde oynatılabilir canlı kanal bulunamadı.")))
                    return@launch
                }
                val saved = withContext(Dispatchers.IO) {
                    val storedRaw = if (trimmedContent.length <= 150_000) {
                        trimmedContent
                    } else {
                        M3uPlaylistParser.serializeCompactM3u(parsedChannels, maxChars = 140_000)
                    }
                    repository.saveUserM3uPlaylist(
                        playlist = UserM3uPlaylist(
                            id = playlistId,
                            name = resolvedName,
                            sourceUrl = "",
                            rawContent = storedRaw,
                            channelCount = parsedChannels.size,
                            enabled = true,
                            addedAt = System.currentTimeMillis()
                        ),
                        parsedChannels = parsedChannels
                    )
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                onResult(Result.success(saved))
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    fun refreshM3uPlaylist(
        playlistId: String,
        onResult: (Result<Int>) -> Unit = {}
    ) {
        val target = repository.getUserM3uPlaylists().firstOrNull { it.id == playlistId }
        if (target == null || !target.isRemoteUrl) {
            onResult(Result.failure(IllegalArgumentException("Yalnızca URL tabanlı M3U listeleri yenilenebilir.")))
            return
        }
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            try {
                val res = refreshM3uPlaylistInternal(target)
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                if (res.isSuccess) {
                    syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                }
                onResult(res)
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    fun refreshAllRemoteM3uPlaylists(onComplete: (Int) -> Unit = {}) {
        val remotes = repository.getUserM3uPlaylists().filter { it.enabled && it.isRemoteUrl }
        if (remotes.isEmpty()) {
            onComplete(0)
            return
        }
        viewModelScope.launch {
            _isLoadingM3uPlaylist.value = true
            var updatedCount = 0
            try {
                for (playlist in remotes) {
                    if (refreshM3uPlaylistInternal(playlist).isSuccess) {
                        updatedCount++
                    }
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                if (updatedCount > 0) {
                    syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
                }
                onComplete(updatedCount)
            } finally {
                _isLoadingM3uPlaylist.value = false
            }
        }
    }

    private suspend fun hydrateSyncedRemoteM3uPlaylist(playlist: UserM3uPlaylist): Result<Int> {
        val parsed = repository.fetchAndParseM3uPlaylistFromUrl(
            rawUrl = playlist.sourceUrl,
            playlistId = playlist.id,
            playlistName = playlist.name
        ).getOrElse { err ->
            Log.w(
                "FalconLiveTv",
                "Remote M3U hydration failed for url=${playlist.sourceUrl} (id=${playlist.id}): ${err.message}",
                err
            )
            return Result.failure(err)
        }
        val channels = parsed.channels
        if (channels.isEmpty()) {
            Log.w(
                "FalconLiveTv",
                "Remote M3U hydration returned 0 channels for url=${playlist.sourceUrl} (id=${playlist.id})"
            )
            return Result.failure(IllegalStateException("M3U listesinde kanal bulunamadı."))
        }
        withContext(Dispatchers.IO) {
            repository.cacheHydratedM3uChannels(playlist.id, channels)
        }
        return Result.success(channels.size)
    }

    private suspend fun refreshM3uPlaylistInternal(playlist: UserM3uPlaylist): Result<Int> {
        val parsed = repository.fetchAndParseM3uPlaylistFromUrl(
            rawUrl = playlist.sourceUrl,
            playlistId = playlist.id,
            playlistName = playlist.name
        ).getOrElse {
            return Result.failure(it)
        }
        val channels = parsed.channels
        if (channels.isEmpty()) {
            return Result.failure(IllegalStateException("M3U listesinde kanal bulunamadı."))
        }
        withContext(Dispatchers.IO) {
            repository.saveUserM3uPlaylist(playlist, channels)
        }
        return Result.success(channels.size)
    }

    fun toggleM3uPlaylistEnabled(playlistId: String, enabled: Boolean) {
        repository.setUserM3uPlaylistEnabled(playlistId, enabled)
        refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = enabled)
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
    }

    fun removeM3uPlaylist(playlistId: String) {
        repository.removeUserM3uPlaylist(playlistId)
        refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
    }

    fun deleteLiveTvChannel(channel: LiveTvChannel) {
        if (channel.playlistId.isNotBlank()) {
            deleteM3uChannel(channel)
        } else {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    repository.hideDefaultLiveChannel(channel)
                }
                refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
                syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
            }
        }
    }

    fun restoreHiddenDefaultLiveChannels() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.restoreHiddenDefaultLiveChannels()
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun deleteM3uChannel(channel: LiveTvChannel) {
        if (channel.playlistId.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.excludeM3uChannel(channel.playlistId, channel.id)
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun deleteM3uCategory(categoryName: String) {
        val trimmed = categoryName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.excludeM3uCategory(trimmed)
            }
            if (_selectedLiveTvCategory.value.equals(trimmed, ignoreCase = true)) {
                _selectedLiveTvCategory.value = "Tümü"
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun setShowSelectiveRestoreLiveTvSheet(show: Boolean) {
        _showSelectiveRestoreLiveTvSheet.value = show
        if (show) {
            viewModelScope.launch {
                val hidden = withContext(Dispatchers.IO) {
                    repository.getHiddenLiveTvChannels()
                }
                _hiddenLiveTvChannels.value = hidden
            }
        }
    }

    fun restoreHiddenLiveTvChannelsBatch(selectedItems: List<MediaRepository.HiddenLiveTvChannel>) {
        if (selectedItems.isEmpty()) return
        viewModelScope.launch {
            val remaining = withContext(Dispatchers.IO) {
                repository.restoreHiddenLiveTvChannelsBatch(selectedItems)
                repository.getHiddenLiveTvChannels()
            }
            _hiddenLiveTvChannels.value = remaining
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun restoreAllHiddenLiveTvChannels() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.restoreAllHiddenLiveTvChannels()
            }
            _hiddenLiveTvChannels.value = emptyList()
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun restoreDeletedM3uItems(playlistId: String? = null) {
        viewModelScope.launch {
            val remaining = withContext(Dispatchers.IO) {
                repository.restoreM3uExclusions(playlistId)
                if (_showSelectiveRestoreLiveTvSheet.value) repository.getHiddenLiveTvChannels() else null
            }
            if (remaining != null) {
                _hiddenLiveTvChannels.value = remaining
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun moveLiveTvCategory(fromCategory: String, toCategory: String) {
        val current = _liveTvCategories.value
        val updated = DiscoveryCatalogs.moveLiveTvCategory(current, fromCategory, toCategory)
        if (updated !== current) {
            _liveTvCategories.value = updated
        }
    }

    fun commitLiveTvCategoryOrder() {
        val snapshot = _liveTvCategories.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveLiveTvFolderOrder(snapshot)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun renameLiveTvFolder(rawGroupTitle: String, newName: String) {
        val cleanKey = rawGroupTitle.trim()
        if (cleanKey.isBlank() || DiscoveryCatalogs.isSystemLiveTvCategory(cleanKey)) return
        val cleanValue = newName.trim()
        val normTarget = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(cleanKey)
        val optimistic = LinkedHashMap<String, String>()
        for ((k, v) in _liveTvFolderRenameMap.value) {
            if (k != cleanKey && DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(k) != normTarget) {
                optimistic[k] = v
            }
        }
        if (cleanValue.isNotBlank()) {
            optimistic[cleanKey] = cleanValue
        }
        _liveTvFolderRenameMap.value = optimistic

        viewModelScope.launch {
            val persisted = withContext(Dispatchers.IO) {
                repository.renameLiveTvFolder(cleanKey, cleanValue)
            }
            _liveTvFolderRenameMap.value = persisted
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun moveLiveTvFolder(rawGroupTitle: String, direction: String) {
        val cleanKey = rawGroupTitle.trim()
        if (cleanKey.isBlank() || DiscoveryCatalogs.isSystemLiveTvCategory(cleanKey)) return
        val current = _liveTvCategories.value
        val updated = DiscoveryCatalogs.moveLiveTvFolderByDirection(current, cleanKey, direction)
        if (updated == current) return
        _liveTvCategories.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveLiveTvFolderOrder(updated)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun deleteLiveTvFolder(rawGroupTitle: String) {
        val cleanFolder = rawGroupTitle.trim()
        if (cleanFolder.isBlank() || DiscoveryCatalogs.isSystemLiveTvCategory(cleanFolder)) return
        val normTarget = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(cleanFolder)
        val channelsInFolder = _liveTvChannels.value.filter { ch ->
            if (cleanFolder.equals("Sinema", ignoreCase = true) ||
                cleanFolder.equals("Sinema/Dizi", ignoreCase = true)
            ) {
                ch.category.equals("Sinema", ignoreCase = true) ||
                    ch.category.equals("Sinema/Dizi", ignoreCase = true)
            } else {
                DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category) == normTarget
            }
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteLiveTvFolder(cleanFolder, channelsInFolder)
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun moveLiveTvChannel(fromChannelId: String, toChannelId: String) {
        val current = _liveTvChannels.value
        val updated = DiscoveryCatalogs.moveLiveTvChannel(current, fromChannelId, toChannelId)
        if (updated !== current) {
            _liveTvChannels.value = updated
        }
    }

    fun hideLiveTvChannelsBatch(channels: List<LiveTvChannel>) {
        if (channels.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.hideLiveTvChannelsBatch(channels)
            }
            refreshUserM3uPlaylistsAndLiveTv(fetchMissingRemote = false)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }

    fun moveLiveTvChannelsBatch(channelIds: List<String>, direction: String, selectedCategory: String) {
        val idSet = channelIds.toSet()
        if (idSet.isEmpty()) return
        val current = _liveTvChannels.value
        val movingItems = current.filter { it.id in idSet }
        if (movingItems.isEmpty()) return

        val isAllBucket = selectedCategory == "Tümü" ||
            selectedCategory == DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY ||
            selectedCategory.isBlank()
        val normSelectedCat = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(selectedCategory)
        fun inScope(ch: LiveTvChannel): Boolean = when {
            isAllBucket -> true
            selectedCategory.equals("Sinema", ignoreCase = true) ||
                selectedCategory.equals("Sinema/Dizi", ignoreCase = true) ->
                ch.category.equals("Sinema", ignoreCase = true) ||
                    ch.category.equals("Sinema/Dizi", ignoreCase = true)
            else -> DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category) == normSelectedCat
        }

        val updated = current.toMutableList()
        updated.removeAll(movingItems.toSet())

        when (direction) {
            "TOP" -> {
                val firstInScope = updated.indexOfFirst { inScope(it) }
                val insertIdx = if (firstInScope >= 0) firstInScope else 0
                updated.addAll(insertIdx, movingItems)
            }
            "BOTTOM" -> {
                val lastInScope = updated.indexOfLast { inScope(it) }
                val insertIdx = if (lastInScope >= 0) lastInScope + 1 else updated.size
                updated.addAll(insertIdx, movingItems)
            }
            "UP" -> {
                val firstSelectedIdx = current.indexOfFirst { it.id in idSet }
                val prevPeer = (firstSelectedIdx - 1 downTo 0)
                    .map { current[it] }
                    .firstOrNull { inScope(it) && it.id !in idSet }
                val insertIdx = if (prevPeer != null) {
                    updated.indexOf(prevPeer).coerceAtLeast(0)
                } else {
                    val firstInScope = updated.indexOfFirst { inScope(it) }
                    if (firstInScope >= 0) firstInScope else 0
                }
                updated.addAll(insertIdx, movingItems)
            }
            "DOWN" -> {
                val lastSelectedIdx = current.indexOfLast { it.id in idSet }
                val nextPeer = ((lastSelectedIdx + 1) until current.size)
                    .map { current[it] }
                    .firstOrNull { inScope(it) && it.id !in idSet }
                val insertIdx = if (nextPeer != null) {
                    val idx = updated.indexOf(nextPeer)
                    if (idx >= 0) idx + 1 else updated.size
                } else {
                    val lastInScope = updated.indexOfLast { inScope(it) }
                    if (lastInScope >= 0) lastInScope + 1 else updated.size
                }
                updated.addAll(insertIdx, movingItems)
            }
        }
        _liveTvChannels.value = updated
        commitLiveTvChannelOrder(selectedCategory)
    }

    fun commitLiveTvChannelOrder(selectedCategory: String) {
        val snapshot = _liveTvChannels.value
        val favKeys = _favoriteItems.value
            .map { DiscoveryCatalogs.liveTvFavoriteKey(it.detailUrl) }
            .toSet()
        val isAllBucket = selectedCategory == "Tümü" ||
            selectedCategory == DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY ||
            selectedCategory.isBlank()
        viewModelScope.launch(Dispatchers.IO) {
            val updates = LinkedHashMap<String, List<String>>(2)
            if (favKeys.isNotEmpty()) {
                val orderedFavIds = snapshot
                    .filter { DiscoveryCatalogs.liveTvFavoriteKey(it.streamUrl) in favKeys }
                    .map { it.id }
                updates[DiscoveryCatalogs.LIVE_TV_FAVORITES_ORDER_KEY] = orderedFavIds
            }
            if (isAllBucket) {
                updates[DiscoveryCatalogs.LIVE_TV_ALL_ORDER_KEY] = snapshot.map { it.id }
            } else {
                val catKey = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(selectedCategory)
                val catIds = snapshot
                    .filter { DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(it.category) == catKey }
                    .map { it.id }
                updates[catKey] = catIds
            }
            repository.saveLiveTvChannelOrdersBatch(updates)
            syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
        }
    }
    private fun applyInitialDefaultLiveTvOrder() {
        val hiddenDefaultKeys = repository.getHiddenDefaultLiveChannelKeys()
        _hiddenDefaultLiveChannelsCount.value = hiddenDefaultKeys.size
        val visibleDefaults = DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS.filterNot { ch ->
            DiscoveryCatalogs.liveTvChannelStableKey(ch) in hiddenDefaultKeys
        }
        val favOrderedKeys = _favoriteItems.value.map {
            DiscoveryCatalogs.liveTvFavoriteKey(it.detailUrl)
        }
        val savedChannelOrderMap = repository.getLiveTvChannelOrderMap()
        _liveTvChannels.value = if (favOrderedKeys.isNotEmpty() || savedChannelOrderMap.isNotEmpty()) {
            DiscoveryCatalogs.applyLiveTvChannelOrder(
                channels = visibleDefaults,
                categoryOrderMap = savedChannelOrderMap,
                favoriteOrderedKeys = favOrderedKeys
            )
        } else {
            visibleDefaults
        }
    }

    fun getOrderedLiveTvChannels(): List<LiveTvChannel> {
        val favSet = buildSet(_favoriteItems.value.size * 2) {
            for (fav in _favoriteItems.value) {
                add(WatchProgressHelper.extractContentKey(fav.detailUrl))
                add(DiscoveryCatalogs.liveTvFavoriteKey(fav.detailUrl))
            }
        }
        return DiscoveryCatalogs.orderLiveTvChannelsFavoritesFirst(
            channels = _liveTvChannels.value,
            favoriteKeySet = favSet
        )
    }

    fun playAdjacentLiveTvChannel(offset: Int) {
        if (offset == 0) return
        val ordered = getOrderedLiveTvChannels()
        if (ordered.isEmpty()) return
        val currentId = _activeLiveTvChannelId.value ?: _playingMedia.value?.id
        val currentStreamUrl = _playingMedia.value?.streamUrl.orEmpty()
        val currentIndex = ordered.indexOfFirst { ch ->
            (currentId != null && ch.id == currentId) ||
                (currentStreamUrl.isNotBlank() && ch.streamUrl.equals(currentStreamUrl, ignoreCase = true))
        }
        val targetIndex = if (currentIndex == -1) {
            if (offset > 0) 0 else ordered.lastIndex
        } else {
            val size = ordered.size
            ((currentIndex + offset) % size + size) % size
        }
        playLiveTvChannel(ordered[targetIndex])
    }

    fun playLiveTvChannel(channel: LiveTvChannel) {
        PlayerNetworkPool.prewarmUrl(channel.streamUrl)
        cancelExtraction()
        activeSwitchSourceJob?.cancel()
        activeSwitchSourceJob = null
        resetBackgroundQualityUpgradeState(cancelEnrichment = true)
        activeWatchProgressMeta = null
        _currentPlayingEpisodeUrl.value = ""
        pendingResumePositionMs = 0L
        _isSwitchingSource.value = false
        _streamExtractError.value = null
        _isExtractingStream.value = false
        _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
        _activeLiveTvChannelId.value = channel.id
        _lastLiveTvChannelKey.value = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        _playingMedia.value = MediaItem(
            id = channel.id,
            title = channel.name,
            posterUrl = channel.logoUrl,
            streamUrl = channel.streamUrl,
            category = if (channel.playlistName.isNotBlank()) {
                "${channel.playlistName} • ${channel.category}"
            } else {
                "Canlı TV • ${channel.category}"
            },
            headers = channel.headers,
            userAgent = channel.userAgent,
            referer = channel.referer,
            origin = channel.origin
        )
    }

    private fun refreshPlatformOrder() {
        val savedIds = repository.getPlatformOrderIds()
        _orderedPlatforms.value = DiscoveryCatalogs.applyPlatformOrder(
            DiscoveryCatalogs.DEFAULT_PLATFORMS,
            savedIds
        )
    }

    private fun enrichPlatformLogosIfNeeded() {
        if (didEnrichPlatformLogos) return
        didEnrichPlatformLogos = true
        viewModelScope.launch {
            val logoMap = coroutineScope {
                val trLogos = async { tmdbClient.getWatchProviderLogos("TR").getOrDefault(emptyMap()) }
                val usLogos = async { tmdbClient.getWatchProviderLogos("US").getOrDefault(emptyMap()) }
                usLogos.await() + trLogos.await()
            }
            if (logoMap.isNotEmpty()) {
                _orderedPlatforms.value = _orderedPlatforms.value.map { platform ->
                    val liveLogo = platform.tmdbWatchProviderId?.let { logoMap[it] } ?: platform.logoUrl
                    DiscoveryCatalogs.platformLogoCache[platform.id] = liveLogo
                    DiscoveryCatalogs.platformLogoCache[platform.name.lowercase(Locale.ROOT)] = liveLogo
                    
                    if (platform.localLogoRes != null) {
                        platform
                    } else {
                        val newLogo = platform.tmdbWatchProviderId?.let { logoMap[it] }
                        if (!newLogo.isNullOrBlank()) platform.copy(logoUrl = newLogo) else platform
                    }
                }
            }
        }
    }

    fun selectPlatformCategory(category: String) {
        _selectedPlatformCategory.value = category
    }

    fun movePlatformById(fromId: String, toId: String, persistImmediately: Boolean = true) {
        if (fromId == toId) return
        val current = _orderedPlatforms.value
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx == -1 || toIdx == -1) return
        val updated = DiscoveryCatalogs.movePlatform(current, fromIdx, toIdx)
        _orderedPlatforms.value = updated
        if (persistImmediately) {
            repository.savePlatformOrderIds(updated.map { it.id })
        }
    }

    fun commitPlatformOrder() {
        repository.savePlatformOrderIds(_orderedPlatforms.value.map { it.id })
    }

    fun selectPlatform(platform: StreamingPlatform?) {
        _selectedPlatform.value = platform
        if (platform != null) {
            loadContentForPlatform(platform)
        } else {
            platformContentJob?.cancel()
            platformLoadMoreJob?.cancel()
            _platformPaginationState.value = CatalogPaginationState(hasMore = false)
        }
    }

    fun retrySelectedPlatformContent() {
        val current = _selectedPlatform.value ?: return
        platformContentCache.remove(current.id)
        platformPaginationCache.remove(current.id)
        loadContentForPlatform(current)
    }

    private fun loadContentForPlatform(platform: StreamingPlatform) {
        platformLoadMoreJob?.cancel()
        val cached = platformContentCache[platform.id]
        if (!cached.isNullOrEmpty()) {
            _platformContentState.value = CatalogUiState.Success(cached)
            _platformPaginationState.value = platformPaginationCache[platform.id]
                ?: CatalogPaginationState(currentPage = 2, totalPages = 2, isLoadingMore = false, hasMore = false)
            return
        }
        platformContentJob?.cancel()
        platformContentJob = viewModelScope.launch {
            _platformContentState.value = CatalogUiState.Loading
            _platformPaginationState.value = CatalogPaginationState(currentPage = 0, isLoadingMore = false, hasMore = true)
            val result = fetchInitialPlatformCatalog(platform)
            if (_selectedPlatform.value?.id != platform.id) return@launch
            if (result.items.isNotEmpty()) {
                _platformContentState.value = CatalogUiState.Success(result.items)
                _platformPaginationState.value = result.pagination
            } else {
                _platformPaginationState.value = CatalogPaginationState(hasMore = false)
                _platformContentState.value = CatalogUiState.Error("${platform.name} için başlıca içerikler yüklenemedi.")
            }
        }
    }

    fun loadNextPlatformPage() {
        val platform = _selectedPlatform.value ?: return
        val pagination = _platformPaginationState.value
        if (pagination.isLoadingMore || !pagination.hasMore) return
        val currentSuccess = _platformContentState.value as? CatalogUiState.Success ?: return
        if (platformLoadMoreJob?.isActive == true) return

        platformLoadMoreJob = viewModelScope.launch {
            _platformPaginationState.value = pagination.copy(isLoadingMore = true)
            try {
                val existing = currentSuccess.items
                val seenIds = HashSet<String>(existing.size * 2)
                val seenUrls = HashSet<String>(existing.size * 2)
                existing.forEach {
                    seenIds.add(it.id)
                    seenUrls.add(it.detailUrl)
                }

                var pageToFetch = (pagination.currentPage + 1).coerceAtLeast(1)
                var maxTotalPages = pagination.totalPages
                val newlyAppended = mutableListOf<ContentItem>()
                var attempts = 0

                while (attempts < 2 && newlyAppended.isEmpty() && pageToFetch <= maxTotalPages) {
                    val pageResult = fetchPlatformPage(platform, pageToFetch)
                    maxTotalPages = pageResult.maxTotalPages.coerceAtLeast(pageToFetch)
                    val filtered = KidsContentFilter.filterItems(pageResult.items, isKidsModeActive)
                    for (item in filtered) {
                        if (seenUrls.add(item.detailUrl) && seenIds.add(item.id)) {
                            newlyAppended.add(item)
                        }
                    }
                    if (pageToFetch >= pageResult.maxTotalPages || pageResult.items.isEmpty()) {
                        maxTotalPages = pageToFetch
                        break
                    }
                    if (newlyAppended.isEmpty()) {
                        pageToFetch++
                    }
                    attempts++
                }

                if (_selectedPlatform.value?.id != platform.id) return@launch

                val merged = if (newlyAppended.isNotEmpty()) existing + newlyAppended else existing
                val hasMoreNext = newlyAppended.isNotEmpty() && pageToFetch < maxTotalPages
                val nextPagination = CatalogPaginationState(
                    currentPage = pageToFetch,
                    totalPages = maxTotalPages,
                    isLoadingMore = false,
                    hasMore = hasMoreNext
                )
                platformContentCache[platform.id] = merged
                platformPaginationCache[platform.id] = nextPagination
                _platformContentState.value = CatalogUiState.Success(merged)
                _platformPaginationState.value = nextPagination
                if (_homeSelectedPlatform.value?.id == platform.id) {
                    _homePlatformItems.value = merged
                }
            } catch (_: Exception) {
                if (_selectedPlatform.value?.id == platform.id) {
                    _platformPaginationState.value = pagination.copy(isLoadingMore = false)
                }
            }
        }
    }

    private fun parseTmdbRef(detailUrl: String): Pair<Boolean, Int>? {
        if (!detailUrl.startsWith("tmdb://", ignoreCase = true)) return null
        val path = detailUrl.substringAfter("tmdb://")
        val isTv = path.startsWith("tv/", ignoreCase = true)
        val isMovie = path.startsWith("movie/", ignoreCase = true)
        if (!isTv && !isMovie) return null
        val id = path.substringAfter("/").substringBefore("?").trim().toIntOrNull() ?: return null
        if (id <= 0) return null
        return isTv to id
    }

    private fun recordPlatformLogoCache(isTv: Boolean, tmdbId: Int, info: PlatformLogoInfo) {
        if (tmdbId <= 0) return
        val typedKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
        platformLogoTypedCache[typedKey] = info
        if (info.hasLogo) {
            platformLogoCache[tmdbId] = info
        }
    }

    private fun resolveStreamingPlatformLogoUrl(platform: StreamingPlatform): String? {
        if (getPlatformTransparentLogoRes(platform.id) != null ||
            getPlatformTransparentLogoRes(platform.name) != null
        ) {
            return null
        }
        val rawUrl = DiscoveryCatalogs.platformLogoCache[platform.id]
            ?.takeIf { it.isNotBlank() }
            ?: platform.logoUrl.takeIf { it.isNotBlank() }
            ?: return null
        return rawUrl.replace("/t/p/original/", "/t/p/w185/")
    }

    private fun buildPlatformLogoInfoForStreamingPlatform(platform: StreamingPlatform): PlatformLogoInfo {
        val localRes = getPlatformTransparentLogoRes(platform.id)
            ?: getPlatformTransparentLogoRes(platform.name)
        if (localRes != null) {
            return PlatformLogoInfo(name = platform.name, logoUrl = null, localLogoRes = localRes, isSquareIcon = false)
        }
        val logoUrl = resolveStreamingPlatformLogoUrl(platform)
        return PlatformLogoInfo(
            name = platform.name,
            logoUrl = logoUrl,
            localLogoRes = null,
            isSquareIcon = !logoUrl.isNullOrBlank()
        )
    }

    private fun applyCachedPlatformLogo(item: ContentItem): ContentItem {
        if (resolvePlatformLogoModel(item.providerName, item.platformLogoUrl, item.platforms) != null) {
            return item
        }
        val (isTv, tmdbId) = parseTmdbRef(item.detailUrl) ?: return item
        val typedKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
        val cached = platformLogoTypedCache[typedKey]
            ?: platformLogoCache[tmdbId]?.takeIf { platformLogoTypedCache[typedKey] == null }
            ?: return item
        if (!cached.hasLogo) return item
        val nextProvider = cached.name.ifBlank { item.providerName }
        val nextLogoUrl = if (cached.localLogoRes != null) null else cached.logoUrl
        val nextIsSquare = if (cached.localLogoRes != null) false else cached.isSquareIcon
        if (nextProvider == item.providerName &&
            nextLogoUrl == item.platformLogoUrl &&
            nextIsSquare == item.isPlatformLogoSquare
        ) return item
        return item.copy(
            providerName = nextProvider,
            platformLogoUrl = nextLogoUrl,
            isPlatformLogoSquare = nextIsSquare
        )
    }

    private fun applyCachedPlatformLogos(items: List<ContentItem>): List<ContentItem> {
        if (items.isEmpty()) return items
        var changed = false
        val updated = items.map { item ->
            val next = applyCachedPlatformLogo(item)
            if (next !== item) changed = true
            next
        }
        return if (changed) updated else items
    }

    private fun applyPlatformLogosToCatalogStates() {
        val currentRows = _homeCategoryRows.value
        var rowsChanged = false
        val nextRows = currentRows.mapValues { (_, row) ->
            val updatedItems = applyCachedPlatformLogos(row.items)
            if (updatedItems !== row.items) {
                rowsChanged = true
                row.copy(items = updatedItems)
            } else {
                row
            }
        }
        if (rowsChanged) {
            _homeCategoryRows.value = nextRows
        }

        val currentMovies = _homeFeaturedMovies.value
        val nextMovies = applyCachedPlatformLogos(currentMovies)
        if (nextMovies !== currentMovies) {
            _homeFeaturedMovies.value = nextMovies
        }

        val currentSeries = _homeFeaturedSeries.value
        val nextSeries = applyCachedPlatformLogos(currentSeries)
        if (nextSeries !== currentSeries) {
            _homeFeaturedSeries.value = nextSeries
        }

        val movieState = _movieGenreState.value
        if (movieState is CatalogUiState.Success) {
            val nextItems = applyCachedPlatformLogos(movieState.items)
            if (nextItems !== movieState.items) {
                _movieGenreState.value = CatalogUiState.Success(nextItems)
            }
        }

        val seriesState = _seriesGenreState.value
        if (seriesState is CatalogUiState.Success) {
            val nextItems = applyCachedPlatformLogos(seriesState.items)
            if (nextItems !== seriesState.items) {
                _seriesGenreState.value = CatalogUiState.Success(nextItems)
            }
        }

        val forYouState = _forYouState.value
        if (forYouState is CatalogUiState.Success) {
            val nextItems = applyCachedPlatformLogos(forYouState.items)
            if (nextItems !== forYouState.items) {
                _forYouState.value = CatalogUiState.Success(nextItems)
            }
        }
    }

    fun enrichPlatformLogosForItems(items: List<ContentItem>, maxItems: Int = 12) {
        if (items.isEmpty() || maxItems <= 0) return
        val targets = buildList {
            val seenKeys = HashSet<String>()
            for (item in items) {
                if (size >= maxItems) break
                if (resolvePlatformLogoModel(item.providerName, item.platformLogoUrl, item.platforms) != null) continue
                val (isTv, tmdbId) = parseTmdbRef(item.detailUrl) ?: continue
                val typedKey = "${if (isTv) "tv" else "movie"}:$tmdbId"
                if (!seenKeys.add(typedKey)) continue
                if (platformLogoTypedCache.containsKey(typedKey)) continue
                if (!platformLogoInFlight.add(typedKey)) continue
                add(Triple(isTv, tmdbId, typedKey))
            }
        }
        if (targets.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            var anyResolved = false
            coroutineScope {
                targets.map { (isTv, tmdbId, typedKey) ->
                    async {
                        try {
                            val resolved = platformLogoEnrichSemaphore.withPermit {
                                if (isTv) {
                                    tmdbClient.getTvPlatformSummary(tmdbId).getOrNull()?.resolvedPlatformLogo
                                } else {
                                    tmdbClient.getMovieWatchProviders(tmdbId).getOrNull()?.let { resolveMoviePlatformLogo(it) }
                                }
                            }
                            if (resolved != null && resolved.hasLogo) {
                                recordPlatformLogoCache(isTv = isTv, tmdbId = tmdbId, info = resolved)
                                anyResolved = true
                            } else {
                                platformLogoTypedCache[typedKey] = PlatformLogoInfo.NONE
                            }
                        } catch (_: Exception) {
                            // Ignore transient network errors so item can be retried later
                        } finally {
                            platformLogoInFlight.remove(typedKey)
                        }
                    }
                }.awaitAll()
            }
            if (anyResolved) {
                applyPlatformLogosToCatalogStates()
            }
        }
    }

    private data class PlatformPageResult(
        val items: List<ContentItem>,
        val maxTotalPages: Int
    )

    private data class PlatformInitialCatalogResult(
        val items: List<ContentItem>,
        val pagination: CatalogPaginationState
    )

    private suspend fun fetchPlatformPage(
        platform: StreamingPlatform,
        page: Int
    ): PlatformPageResult {
        val assignedPlatformLogoUrl = resolveStreamingPlatformLogoUrl(platform)
        val assignedPlatformLogoInfo = buildPlatformLogoInfoForStreamingPlatform(platform)
        val queryPlan = DiscoveryCatalogs.buildPlatformTmdbQueryPlan(platform)

        return coroutineScope {
            val moviesDeferred = async {
                if (!queryPlan.shouldQueryMovies) {
                    return@async emptyList<com.example.falcontv.data.tmdb.TmdbMovie>() to 0
                }
                val collected = mutableListOf<com.example.falcontv.data.tmdb.TmdbMovie>()
                var maxMoviePages = 0

                if (queryPlan.movieCompanyIds.isNotEmpty()) {
                    val primaryResp = tmdbClient.discoverMoviesPage(
                        companyIds = queryPlan.movieCompanyIds,
                        withOriginCountry = queryPlan.originCountry,
                        page = page
                    ).getOrNull()
                    if (primaryResp != null) {
                        collected.addAll(primaryResp.results)
                        maxMoviePages = maxOf(maxMoviePages, primaryResp.totalPages)
                    }
                }

                val pid = queryPlan.movieWatchProviderId
                if (pid != null && pid > 0) {
                    val primaryResp = tmdbClient.discoverMoviesPage(
                        watchProviderId = pid,
                        watchRegion = queryPlan.watchRegion,
                        withOriginCountry = queryPlan.originCountry,
                        page = page
                    ).getOrNull()
                    if (primaryResp != null) {
                        collected.addAll(primaryResp.results)
                        maxMoviePages = maxOf(maxMoviePages, primaryResp.totalPages)
                    }
                    if (collected.size < 6 && queryPlan.watchRegion != "US" && queryPlan.originCountry == null) {
                        val usResp = tmdbClient.discoverMoviesPage(
                            watchProviderId = pid,
                            watchRegion = "US",
                            page = page
                        ).getOrNull()
                        if (usResp != null) {
                            collected.addAll(usResp.results)
                            maxMoviePages = maxOf(maxMoviePages, usResp.totalPages)
                        }
                    }
                }
                collected.distinctBy { it.id } to maxMoviePages
            }

            val tvDeferred = async {
                if (!queryPlan.shouldQueryTv) {
                    return@async emptyList<com.example.falcontv.data.tmdb.TmdbTvShow>() to 0
                }
                val collected = mutableListOf<com.example.falcontv.data.tmdb.TmdbTvShow>()
                var maxTvPages = 0

                val pid = queryPlan.tvWatchProviderId
                if (pid != null && pid > 0) {
                    val byProviderResp = tmdbClient.discoverTvShowsPage(
                        watchProviderId = pid,
                        watchRegion = queryPlan.watchRegion,
                        withOriginCountry = queryPlan.originCountry,
                        page = page
                    ).getOrNull()
                    if (byProviderResp != null) {
                        collected.addAll(byProviderResp.results)
                        maxTvPages = maxOf(maxTvPages, byProviderResp.totalPages)
                    }
                }

                if (queryPlan.tvNetworkIds.isNotEmpty() && (collected.size < 12 || queryPlan.tvCompanyIds.isNotEmpty())) {
                    val byNetworkResp = tmdbClient.discoverTvShowsPage(
                        networkIds = queryPlan.tvNetworkIds,
                        withOriginCountry = queryPlan.originCountry,
                        page = page
                    ).getOrNull()
                    if (byNetworkResp != null) {
                        collected.addAll(byNetworkResp.results)
                        maxTvPages = maxOf(maxTvPages, byNetworkResp.totalPages)
                    }
                }

                if (queryPlan.tvCompanyIds.isNotEmpty()) {
                    val byCompanyResp = tmdbClient.discoverTvShowsPage(
                        companyIds = queryPlan.tvCompanyIds,
                        withOriginCountry = queryPlan.originCountry,
                        page = page
                    ).getOrNull()
                    if (byCompanyResp != null) {
                        collected.addAll(byCompanyResp.results)
                        maxTvPages = maxOf(maxTvPages, byCompanyResp.totalPages)
                    }
                }

                if (collected.size < 6 && pid != null && pid > 0 && queryPlan.watchRegion != "US" && queryPlan.originCountry == null) {
                    val usResp = tmdbClient.discoverTvShowsPage(
                        watchProviderId = pid,
                        watchRegion = "US",
                        page = page
                    ).getOrNull()
                    if (usResp != null) {
                        collected.addAll(usResp.results)
                        maxTvPages = maxOf(maxTvPages, usResp.totalPages)
                    }
                }
                collected.distinctBy { it.id } to maxTvPages
            }

            val (movies, maxMoviePages) = moviesDeferred.await()
            val (tvShows, maxTvPages) = tvDeferred.await()

            val scoredItems = mutableListOf<Pair<Double, ContentItem>>()

            tvShows.forEach { tv ->
                if (tv.name.isNotBlank() && tv.fullPosterUrl.isNotBlank()) {
                    if (assignedPlatformLogoInfo.hasLogo) {
                        platformLogoTypedCache.putIfAbsent("tv:${tv.id}", assignedPlatformLogoInfo)
                        platformLogoCache.putIfAbsent(tv.id, assignedPlatformLogoInfo)
                    }
                    scoredItems.add(
                        tv.popularity to ContentItem(
                            id = "plat_tv_${platform.id}_${tv.id}",
                            title = tv.name,
                            posterUrl = tv.fullPosterUrl,
                            backdropUrl = tv.fullBackdropUrl.takeIf { it.isNotBlank() },
                            detailUrl = "tmdb://tv/${tv.id}?title=${URLEncoder.encode(tv.name, "UTF-8")}",
                            category = "Dizi",
                            providerName = platform.name,
                            year = tv.releaseYear,
                            rating = DiscoveryCatalogs.formatImdbScore(tv.voteAverage),
                            genreIds = tv.genreIds,
                            platforms = listOf(platform.id),
                            platformLogoUrl = assignedPlatformLogoUrl,
                            isPlatformLogoSquare = assignedPlatformLogoInfo.isSquareIcon,
                            overview = tv.overview?.trim()?.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            movies.forEach { m ->
                if (m.title.isNotBlank() && m.fullPosterUrl.isNotBlank()) {
                    if (assignedPlatformLogoInfo.hasLogo) {
                        platformLogoTypedCache.putIfAbsent("movie:${m.id}", assignedPlatformLogoInfo)
                        platformLogoCache.putIfAbsent(m.id, assignedPlatformLogoInfo)
                    }
                    scoredItems.add(
                        m.popularity to ContentItem(
                            id = "plat_m_${platform.id}_${m.id}",
                            title = m.title,
                            posterUrl = m.fullPosterUrl,
                            backdropUrl = m.fullBackdropUrl.takeIf { it.isNotBlank() },
                            detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                            category = "Film",
                            providerName = platform.name,
                            year = m.releaseYear,
                            rating = DiscoveryCatalogs.formatImdbScore(m.voteAverage),
                            genreIds = m.genreIds,
                            platforms = listOf(platform.id),
                            platformLogoUrl = assignedPlatformLogoUrl,
                            isPlatformLogoSquare = assignedPlatformLogoInfo.isSquareIcon,
                            overview = m.overview?.trim()?.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            val blended = scoredItems
                .sortedByDescending { it.first }
                .map { it.second }
                .distinctBy { it.detailUrl }
                .distinctBy { it.id }

            PlatformPageResult(
                items = blended,
                maxTotalPages = maxOf(maxMoviePages, maxTvPages).coerceAtMost(500)
            )
        }
    }

    private suspend fun fetchInitialPlatformCatalog(platform: StreamingPlatform): PlatformInitialCatalogResult {
        val cached = platformContentCache[platform.id]
        if (!cached.isNullOrEmpty()) {
            val cachedPagination = platformPaginationCache[platform.id]
                ?: CatalogPaginationState(currentPage = 2, totalPages = 2, isLoadingMore = false, hasMore = false)
            return PlatformInitialCatalogResult(cached, cachedPagination)
        }

        val assignedPlatformLogoUrl = resolveStreamingPlatformLogoUrl(platform)
        val assignedPlatformLogoInfo = buildPlatformLogoInfoForStreamingPlatform(platform)

        val (mergedItems, pagination) = coroutineScope {
            val page1Deferred = async { fetchPlatformPage(platform, page = 1) }
            val page2Deferred = async { fetchPlatformPage(platform, page = 2) }
            val page1 = page1Deferred.await()
            val page2 = page2Deferred.await()

            val maxTotalPages = maxOf(page1.maxTotalPages, page2.maxTotalPages)
            val loadedPages = if (page2.items.isNotEmpty() || maxTotalPages >= 2) 2 else 1
            val combined = (page1.items + page2.items)
                .distinctBy { it.detailUrl }
                .distinctBy { it.id }

            // Yerli / özel platformlarda TMDb discover az içerik döndürürse başlık aramasıyla zenginleştir
            val enriched = if (combined.size < 24 && platform.fallbackSearchQueries.isNotEmpty()) {
                val fallbackItems = platform.fallbackSearchQueries.map { query ->
                    async {
                        val results = tmdbClient.searchMulti(query).getOrDefault(emptyList())
                        val best = results.firstOrNull { r ->
                            (r.mediaType == "tv" || r.mediaType == "movie") &&
                                !r.posterPath.isNullOrBlank() &&
                                (!r.title.isNullOrBlank() || !r.name.isNullOrBlank())
                        } ?: return@async null
                        val isTv = best.mediaType == "tv"
                        val title = (if (isTv) best.name else best.title).orEmpty().ifBlank { query }
                        val year = (if (isTv) best.firstAirDate else best.releaseDate).orEmpty().take(4)
                        val detailPath = if (isTv) "tv" else "movie"
                        if (assignedPlatformLogoInfo.hasLogo) {
                            platformLogoTypedCache.putIfAbsent("$detailPath:${best.id}", assignedPlatformLogoInfo)
                            platformLogoCache.putIfAbsent(best.id, assignedPlatformLogoInfo)
                        }
                        ContentItem(
                            id = "plat_fb_${platform.id}_${detailPath}_${best.id}",
                            title = title,
                            posterUrl = "https://image.tmdb.org/t/p/w500${best.posterPath}",
                            detailUrl = "tmdb://$detailPath/${best.id}?title=${URLEncoder.encode(title, "UTF-8")}",
                            category = if (isTv) "Dizi" else "Film",
                            providerName = platform.name,
                            year = year,
                            rating = DiscoveryCatalogs.formatImdbScore(best.voteAverage),
                            genreIds = best.genreIds,
                            platforms = listOf(platform.id),
                            platformLogoUrl = assignedPlatformLogoUrl,
                            isPlatformLogoSquare = assignedPlatformLogoInfo.isSquareIcon,
                            isAdult = best.adult
                        )
                    }
                }.awaitAll().filterNotNull()

                (combined + fallbackItems)
                    .distinctBy { it.detailUrl }
                    .distinctBy { it.id }
            } else {
                combined
            }

            val finalItems = KidsContentFilter.filterItems(enriched, isKidsModeActive)
            val nextPagination = CatalogPaginationState(
                currentPage = loadedPages,
                totalPages = maxTotalPages,
                isLoadingMore = false,
                hasMore = maxTotalPages > loadedPages
            )
            finalItems to nextPagination
        }

        if (mergedItems.isNotEmpty()) {
            platformContentCache[platform.id] = mergedItems
            platformPaginationCache[platform.id] = pagination
        }
        return PlatformInitialCatalogResult(mergedItems, pagination)
    }

    private suspend fun fetchPlatformItems(platform: StreamingPlatform): List<ContentItem> {
        return fetchInitialPlatformCatalog(platform).items
    }

    fun loadHomeShowcaseData() {
        // 1. Trend Hero Film Kart Şeridi (ağ gecikmelerine karşı otomatik yeniden denemeli)
        if (_heroBannerItems.value.isEmpty()) {
            viewModelScope.launch {
                val retryDelays = longArrayOf(0L, 1_500L, 3_000L)
                var trending = emptyList<com.example.falcontv.data.tmdb.TmdbMovie>()
                for (delayMs in retryDelays) {
                    if (delayMs > 0L) delay(delayMs)
                    trending = tmdbClient.getTrendingMovies().getOrDefault(emptyList())
                        .filter { it.title.isNotBlank() && (it.fullBackdropUrl.isNotBlank() || it.fullPosterUrl.isNotBlank()) }
                        .take(5)
                    if (trending.isNotEmpty()) break
                }
                if (trending.isEmpty()) return@launch

                val initialHeroes = trending.mapIndexed { index, m ->
                    val genreName = DiscoveryCatalogs.resolveGenreName(m.genreIds, isMovie = true)
                    HeroBannerItem(
                        id = "hero_m_${m.id}",
                        tmdbId = m.id,
                        title = m.title,
                        originalTitle = m.originalTitle.orEmpty(),
                        overview = m.overview.orEmpty().ifBlank {
                            "${m.title} yüksek kalitede izlemeye hazır."
                        },
                        backdropUrl = m.fullBackdropUrl.ifBlank { m.fullPosterUrl },
                        posterUrl = m.fullPosterUrl.ifBlank { m.fullBackdropUrl },
                        rating = m.voteAverage,
                        year = m.releaseYear,
                        durationLabel = "",
                        primaryGenre = genreName,
                        badgeLabel = "TREND #${index + 1} • FİLM",
                        detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                        isMovie = true
                    )
                }
                _heroBannerItems.value = initialHeroes

                // Süre (dk) ve tür bilgisini paralel olarak zenginleştir
                val enriched = coroutineScope {
                    initialHeroes.map { hero ->
                        async {
                            val detail = tmdbClient.getMovieDetails(hero.tmdbId).getOrNull() ?: return@async hero
                            detail.resolvedPlatformLogo?.takeIf { it.hasLogo }?.let { logoInfo ->
                                recordPlatformLogoCache(isTv = false, tmdbId = hero.tmdbId, info = logoInfo)
                            }
                            val runtimeText = detail.runtime?.takeIf { it > 0 }?.let { "$it dk" }.orEmpty()
                            val genreText = detail.genres?.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: hero.primaryGenre
                            val overviewText = detail.overview?.takeIf { it.isNotBlank() } ?: hero.overview
                            val backdrop = detail.fullBackdropUrl.ifBlank { hero.backdropUrl }
                            val logo = detail.bestLogoUrl.orEmpty()
                            hero.copy(
                                durationLabel = runtimeText,
                                primaryGenre = genreText,
                                overview = overviewText,
                                originalTitle = detail.originalTitle.orEmpty().ifBlank { hero.originalTitle },
                                backdropUrl = backdrop.ifBlank { hero.posterUrl },
                                logoUrl = logo
                            )
                        }
                    }.awaitAll()
                }
                _heroBannerItems.value = enriched
            }
        }

        // 2. Başlıca Filmler
        if (_homeFeaturedMovies.value.isEmpty()) {
            viewModelScope.launch {
                val retryDelays = longArrayOf(0L, 1_500L, 3_000L)
                var movies = emptyList<ContentItem>()
                var totalPages = 500
                for (delayMs in retryDelays) {
                    if (delayMs > 0L) delay(delayMs)
                    val pageResp = tmdbClient.discoverMoviesPage(page = 1).getOrNull()
                    if (pageResp != null) {
                        totalPages = pageResp.totalPages.coerceIn(1, 500)
                        movies = pageResp.results.mapNotNull { m ->
                            if (m.title.isBlank() || m.fullPosterUrl.isBlank()) null
                            else ContentItem(
                                id = "tmdb_movie_${m.id}",
                                title = m.title,
                                posterUrl = m.fullPosterUrl,
                                backdropUrl = m.fullBackdropUrl.takeIf { it.isNotBlank() },
                                detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                                category = DiscoveryCatalogs.resolveGenreName(m.genreIds, isMovie = true),
                                providerName = "TMDb",
                                year = m.releaseYear,
                                rating = DiscoveryCatalogs.formatImdbScore(m.voteAverage),
                                genreIds = m.genreIds,
                                overview = m.overview?.trim()?.takeIf { it.isNotBlank() },
                                isAdult = m.adult
                            )
                        }.distinctBy { it.id }
                            .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                            .let { applyCachedPlatformLogos(it) }
                    }
                    if (movies.isNotEmpty()) break
                }
                if (movies.isNotEmpty()) {
                    _homeFeaturedMovies.value = movies
                    homeFeaturedMoviesTotalPages = totalPages
                    val defaultMovieKey = buildMovieQueryKey(genreId = 0, filter = FilterSortState())
                    if (movieDiscoverCache[defaultMovieKey] == null) {
                        val cached = CachedDiscoverPageState(
                            items = movies,
                            currentPage = 1,
                            totalPages = totalPages
                        )
                        movieDiscoverCache[defaultMovieKey] = cached
                        if (buildMovieQueryKey() == defaultMovieKey) {
                            _movieGenreState.value = CatalogUiState.Success(movies)
                            _moviePaginationState.value = CatalogPaginationState(
                                currentPage = 1,
                                totalPages = totalPages,
                                isLoadingMore = false,
                                hasMore = cached.hasMore
                            )
                        }
                    }
                    enrichPlatformLogosForItems(movies, maxItems = 12)
                }
            }
        }

        // 3. Başlıca Diziler
        if (_homeFeaturedSeries.value.isEmpty()) {
            viewModelScope.launch {
                val retryDelays = longArrayOf(0L, 1_500L, 3_000L)
                var series = emptyList<ContentItem>()
                var totalPages = 500
                for (delayMs in retryDelays) {
                    if (delayMs > 0L) delay(delayMs)
                    val pageResp = tmdbClient.discoverTvShowsPage(page = 1).getOrNull()
                    if (pageResp != null) {
                        totalPages = pageResp.totalPages.coerceIn(1, 500)
                        series = pageResp.results.mapNotNull { tv ->
                            if (tv.name.isBlank() || tv.fullPosterUrl.isBlank()) null
                            else ContentItem(
                                id = "tmdb_tv_${tv.id}",
                                title = tv.name,
                                posterUrl = tv.fullPosterUrl,
                                backdropUrl = tv.fullBackdropUrl.takeIf { it.isNotBlank() },
                                detailUrl = "tmdb://tv/${tv.id}?title=${URLEncoder.encode(tv.name, "UTF-8")}",
                                category = DiscoveryCatalogs.resolveGenreName(tv.genreIds, isMovie = false),
                                providerName = "TMDb",
                                year = tv.releaseYear,
                                rating = DiscoveryCatalogs.formatImdbScore(tv.voteAverage),
                                genreIds = tv.genreIds,
                                overview = tv.overview?.trim()?.takeIf { it.isNotBlank() },
                                isAdult = tv.adult
                            )
                        }.distinctBy { it.id }
                            .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                            .let { applyCachedPlatformLogos(it) }
                    }
                    if (series.isNotEmpty()) break
                }
                if (series.isNotEmpty()) {
                    _homeFeaturedSeries.value = series
                    homeFeaturedSeriesTotalPages = totalPages
                    val defaultSeriesKey = buildSeriesQueryKey(genreId = 0, filter = FilterSortState())
                    if (seriesDiscoverCache[defaultSeriesKey] == null) {
                        val cached = CachedDiscoverPageState(
                            items = series,
                            currentPage = 1,
                            totalPages = totalPages
                        )
                        seriesDiscoverCache[defaultSeriesKey] = cached
                        if (buildSeriesQueryKey() == defaultSeriesKey) {
                            _seriesGenreState.value = CatalogUiState.Success(series)
                            _seriesPaginationState.value = CatalogPaginationState(
                                currentPage = 1,
                                totalPages = totalPages,
                                isLoadingMore = false,
                                hasMore = cached.hasMore
                            )
                        }
                    }
                    enrichPlatformLogosForItems(series, maxItems = 12)
                }
            }
        }

        // 4. Platform Logoları & İlk Platform İçerikleri
        enrichPlatformLogosIfNeeded()
        val firstPlatform = _orderedPlatforms.value.firstOrNull()
        if (firstPlatform != null) {
            selectHomePlatform(firstPlatform)
        }

        // 5. Ana Sayfa 14 Kategori İlk Prefetch (ilk 4 satır hemen, kalanları görünür oldukça yüklenir)
        prefetchInitialHomeCategories()
    }

    fun prefetchInitialHomeCategories() {
        homeCategoryLoader.clearTransientRecommendationCache()
        HomeCategoryType.ORDERED_LIST.take(4).forEach { cat ->
            ensureHomeCategoryLoaded(cat)
        }
    }

    fun ensureHomeCategoryLoaded(category: HomeCategoryType, forceRefresh: Boolean = false) {
        val current = _homeCategoryRows.value[category] ?: HomeCategoryRowState(category = category)
        val existingJob = homeCategoryJobs[category]
        val hasActiveJob = existingJob?.isActive == true
        if (!forceRefresh) {
            if (current.isCacheFresh()) return
            if ((current.isLoadingInitial || current.isLoadingMore) && hasActiveJob) return
        }
        existingJob?.cancel()
        _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
            put(
                category,
                current.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    items = if (forceRefresh) emptyList() else current.items,
                    nextPageToLoad = if (forceRefresh) 1 else current.nextPageToLoad
                )
            )
        }
        lateinit var job: Job
        job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val result = homeCategoryLoader.fetchCategoryPage(
                    category = category,
                    startPage = 1,
                    existingIds = emptySet()
                )
                val resolvedItems = applyCachedPlatformLogos(result.items)
                val now = System.currentTimeMillis()
                if (homeCategoryJobs[category] === job) {
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category] ?: HomeCategoryRowState(category = category)
                        put(
                            category,
                            latest.copy(
                                items = resolvedItems,
                                nextPageToLoad = result.nextPageToLoad,
                                totalPages = result.totalPages,
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                hasLoadedInitial = resolvedItems.isNotEmpty(),
                                hasMore = result.hasMore,
                                loadedAtMs = if (resolvedItems.isNotEmpty()) now else 0L,
                                errorMessage = result.errorMessage
                            )
                        )
                    }
                    if (resolvedItems.isNotEmpty()) {
                        enrichPlatformLogosForItems(resolvedItems, maxItems = 10)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (homeCategoryJobs[category] === job) {
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category] ?: HomeCategoryRowState(category = category)
                        put(
                            category,
                            latest.copy(
                                isLoadingInitial = false,
                                isLoadingMore = false,
                                errorMessage = t.message?.takeIf { it.isNotBlank() } ?: "İçerikler yüklenemedi."
                            )
                        )
                    }
                }
            } finally {
                if (homeCategoryJobs[category] === job) {
                    homeCategoryJobs.remove(category, job)
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category]
                        if (latest != null && (latest.isLoadingInitial || latest.isLoadingMore)) {
                            put(category, latest.copy(isLoadingInitial = false, isLoadingMore = false))
                        }
                    }
                }
            }
        }
        homeCategoryJobs[category] = job
        job.start()
    }

    fun loadMoreHomeCategory(category: HomeCategoryType) {
        val current = _homeCategoryRows.value[category] ?: return
        val hasActiveJob = homeCategoryJobs[category]?.isActive == true
        if ((current.isLoadingInitial || current.isLoadingMore) && hasActiveJob) return
        if (current.items.isEmpty() || !current.hasLoadedInitial) {
            ensureHomeCategoryLoaded(category)
            return
        }
        if (!current.hasMore) return
        if (current.nextPageToLoad > HOME_CATEGORY_MAX_PAGES) return

        _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
            put(category, current.copy(isLoadingInitial = false, isLoadingMore = true, errorMessage = null))
        }
        lateinit var job: Job
        job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val existingIds = current.items.mapTo(HashSet(current.items.size)) { it.id }
                val result = homeCategoryLoader.fetchCategoryPage(
                    category = category,
                    startPage = current.nextPageToLoad,
                    existingIds = existingIds
                )
                val resolvedNewItems = applyCachedPlatformLogos(result.items)
                if (homeCategoryJobs[category] === job) {
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category] ?: current
                        val merged = if (resolvedNewItems.isEmpty()) {
                            latest.items
                        } else {
                            val seen = latest.items.mapTo(HashSet(latest.items.size + resolvedNewItems.size)) { it.id }
                            latest.items + resolvedNewItems.filter { seen.add(it.id) }
                        }
                        put(
                            category,
                            latest.copy(
                                items = merged,
                                nextPageToLoad = result.nextPageToLoad,
                                totalPages = result.totalPages,
                                isLoadingMore = false,
                                hasMore = result.hasMore,
                                errorMessage = result.errorMessage
                            )
                        )
                    }
                    if (resolvedNewItems.isNotEmpty()) {
                        enrichPlatformLogosForItems(resolvedNewItems, maxItems = 8)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (homeCategoryJobs[category] === job) {
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category] ?: current
                        put(
                            category,
                            latest.copy(
                                isLoadingMore = false,
                                errorMessage = t.message?.takeIf { it.isNotBlank() } ?: latest.errorMessage
                            )
                        )
                    }
                }
            } finally {
                if (homeCategoryJobs[category] === job) {
                    homeCategoryJobs.remove(category, job)
                    _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
                        val latest = this[category]
                        if (latest != null && latest.isLoadingMore) {
                            put(category, latest.copy(isLoadingMore = false))
                        }
                    }
                }
            }
        }
        homeCategoryJobs[category] = job
        job.start()
    }

    fun openHomeCategorySeeAll(category: HomeCategoryType) {
        _activeSeeAllCategory.value = category
        ensureHomeCategoryLoaded(category)
    }

    fun closeHomeCategorySeeAll() {
        _activeSeeAllCategory.value = null
    }

    fun dismissHomeContentItem(item: ContentItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dismissRecommendation(item)
        }
        val targetKey = WatchProgressHelper.extractContentKey(item.detailUrl)
        fun matchesItem(candidate: ContentItem): Boolean {
            if (candidate.id == item.id || candidate.detailUrl == item.detailUrl) return true
            if (targetKey.isNotBlank() && WatchProgressHelper.extractContentKey(candidate.detailUrl) == targetKey) return true
            return false
        }

        _homeCategoryRows.value = _homeCategoryRows.value.mapValues { (_, row) ->
            val filtered = row.items.filterNot(::matchesItem)
            if (filtered.size == row.items.size) row else row.copy(items = filtered)
        }
        val currentForYou = _forYouState.value
        if (currentForYou is CatalogUiState.Success) {
            _forYouState.value = CatalogUiState.Success(currentForYou.items.filterNot(::matchesItem))
        }
    }

    fun invalidatePersonalizedHomeCategories() {
        _homeCategoryRows.value = _homeCategoryRows.value.toMutableMap().apply {
            listOf(HomeCategoryType.FOR_YOU_SERIES, HomeCategoryType.FOR_YOU_MOVIES).forEach { cat ->
                val prev = this[cat]
                if (prev != null) {
                    put(cat, prev.copy(loadedAtMs = 0L))
                }
            }
        }
    }

    fun selectHomePlatform(platform: StreamingPlatform?) {
        _homeSelectedPlatform.value = platform
        if (platform == null) {
            _homePlatformItems.value = emptyList()
            return
        }
        val cached = platformContentCache[platform.id]
        if (!cached.isNullOrEmpty()) {
            _homePlatformItems.value = cached
            _isHomePlatformLoading.value = false
            return
        }
        homePlatformJob?.cancel()
        homePlatformJob = viewModelScope.launch {
            _isHomePlatformLoading.value = true
            val items = fetchPlatformItems(platform)
            if (_homeSelectedPlatform.value?.id == platform.id) {
                _homePlatformItems.value = items
                _isHomePlatformLoading.value = false
            }
        }
    }

    fun quickPlayHeroItem(hero: HeroBannerItem) {
        activeDetailJob?.cancel()
        _isLoadingDetail.value = false
        _detailLoadingPreview.value = null
        val episode = Episode(
            title = hero.title,
            url = hero.detailUrl,
            duration = hero.durationLabel.ifBlank { "2s 10dk" },
            airDate = hero.year,
            thumbnailUrl = hero.posterUrl
        )
        val ratingStr = if (hero.rating > 0) String.format(Locale.US, "%.1f", hero.rating) else "7.5"
        val tmdbPct = if (hero.rating > 0) "%${(hero.rating * 10).toInt()}" else "%75"
        val categoryLabel = hero.primaryGenre.ifBlank { if (hero.isMovie) "Film" else "Dizi" }
        currentContentDetailUrl = hero.detailUrl
        _selectedContentDetailUrl.value = hero.detailUrl
        currentSelectedContentItem = ContentItem(
            id = hero.id,
            title = hero.title,
            posterUrl = hero.posterUrl,
            detailUrl = hero.detailUrl,
            category = categoryLabel,
            providerName = "TMDb",
            year = hero.year
        )
        _selectedContentDetail.value = ContentDetail(
            title = hero.title,
            originalTitle = hero.originalTitle,
            posterUrl = hero.posterUrl,
            backdropUrl = hero.backdropUrl,
            description = hero.overview,
            category = categoryLabel,
            year = hero.year.ifBlank { "2026" },
            duration = hero.durationLabel.ifBlank { "2s 10dk" },
            isSeries = !hero.isMovie,
            episodes = listOf(episode),
            imdbRating = ratingStr,
            tmdbRating = tmdbPct,
            genres = listOfNotNull(hero.primaryGenre.takeIf { it.isNotBlank() })
        )
        playEpisode(episode)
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
        return _activeBottomTab.value == BottomNavTab.HOME &&
            _activeMainTab.value == "Tümü" &&
            _activeFolder.value == null &&
            _activeSeeAllCategory.value == null &&
            _selectedCategory.value == "Tümü" &&
            _searchQuery.value.isEmpty()
    }

    fun resetToHomeRoot() {
        _activeBottomTab.value = BottomNavTab.HOME
        _activeMainTab.value = "Tümü"
        _activeFolder.value = null
        _activeSeeAllCategory.value = null
        _selectedCategory.value = "Tümü"
        _selectedPlatform.value = null
        if (_searchQuery.value.isNotEmpty() || _isRemoteSearchResult.value) {
            _searchQuery.value = ""
            restoreCatalogAfterSearch()
        }
    }

    private fun clearSearchSimilarState() {
        searchSimilarJob?.cancel()
        searchSimilarJob = null
        _searchSimilarItems.value = emptyList()
        _isLoadingSearchSimilar.value = false
    }

    private fun restoreCatalogAfterSearch() {
        searchJob?.cancel()
        clearSearchSimilarState()
        val wasRemoteSearch = _isRemoteSearchResult.value
        _isRemoteSearchResult.value = false
        val cached = cachedActiveCatalogItems
        if (wasRemoteSearch || _catalogState.value is CatalogUiState.Error) {
            if (!cached.isNullOrEmpty()) {
                _catalogState.value = CatalogUiState.Success(cached)
            } else if (_activeProvider.value != null) {
                fetchCatalogForActiveProvider()
            } else {
                loadAllReposAndCatalogs()
            }
        }
    }

    fun loadAllReposAndCatalogs() {
        searchJob?.cancel()
        clearSearchSimilarState()
        activeCatalogJob?.cancel()
        _isRemoteSearchResult.value = false
        activeCatalogJob = viewModelScope.launch {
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
                                detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                                category = "Trend Filmler",
                                providerName = "TMDb",
                                year = m.releaseYear,
                                rating = DiscoveryCatalogs.formatImdbScore(m.voteAverage)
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
                                detailUrl = "tmdb://tv/${tv.id}?title=${URLEncoder.encode(tv.name, "UTF-8")}",
                                category = "Trend Diziler",
                                providerName = "TMDb",
                                year = tv.releaseYear,
                                rating = DiscoveryCatalogs.formatImdbScore(tv.voteAverage)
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
                                detailUrl = "tmdb://movie/${m.id}?title=${URLEncoder.encode(m.title, "UTF-8")}",
                                category = "Popüler Filmler",
                                providerName = "TMDb",
                                year = m.releaseYear,
                                rating = DiscoveryCatalogs.formatImdbScore(m.voteAverage)
                            )
                        )
                    }
                }
            }

            val distinctItems = tmdbItems.distinctBy { it.id }
            if (_activeProvider.value == null) {
                if (distinctItems.isNotEmpty()) {
                    cachedActiveCatalogItems = distinctItems
                    _catalogState.value = CatalogUiState.Success(distinctItems)
                } else {
                    _catalogState.value = CatalogUiState.Error("TMDb vitrin verileri alınamadı.")
                }
            }
        }
    }

    fun loadRepo(url: String) {
        repository.saveJsonUrl(url)
        loadAllReposAndCatalogs()
        syncManager.scheduleDebouncedAutoSync(delayMs = 600L)
    }

    fun selectProvider(provider: SiteProvider) {
        searchJob?.cancel()
        clearSearchSimilarState()
        activeCatalogJob?.cancel()
        _activeProvider.value = provider
        _searchQuery.value = ""
        _selectedCategory.value = "Tümü"
        _activeFolder.value = null
        _isRemoteSearchResult.value = false
        cachedActiveCatalogItems = null
        fetchCatalogForActiveProvider()
    }

    fun clearActiveProvider() {
        searchJob?.cancel()
        clearSearchSimilarState()
        activeCatalogJob?.cancel()
        val pendingQuery = _searchQuery.value.trim()
        _activeProvider.value = null
        _selectedCategory.value = "Tümü"
        _activeFolder.value = null
        _isRemoteSearchResult.value = false
        cachedActiveCatalogItems = null
        if (pendingQuery.length >= 2) {
            searchActiveProvider(pendingQuery)
        } else {
            _searchQuery.value = ""
            loadAllReposAndCatalogs()
        }
    }

    fun fetchCatalogForActiveProvider() {
        searchJob?.cancel()
        clearSearchSimilarState()
        activeCatalogJob?.cancel()
        _isRemoteSearchResult.value = false
        val provider = _activeProvider.value
        if (provider == null) {
            loadAllReposAndCatalogs()
            return
        }
        activeCatalogJob = viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            val result = repository.fetchProviderCatalog(provider)
            if (_activeProvider.value?.mainUrl != provider.mainUrl) return@launch
            result.onSuccess { items ->
                cachedActiveCatalogItems = items
                _catalogState.value = CatalogUiState.Success(items)
                updateForYouRecommendations(items)
            }.onFailure { err ->
                if (err.message?.startsWith("CLOUDFLARE_REQUIRED:") == true) {
                    val cfUrl = err.message?.substringAfter("CLOUDFLARE_REQUIRED:")
                    if (!requestCloudflareDialog(cfUrl) { fetchCatalogForActiveProvider() }) {
                        _catalogState.value = CatalogUiState.Error(
                            "Site güvenlik doğrulaması otomatik geçilemedi. Lütfen başka bir kaynak seçin."
                        )
                    }
                } else {
                    _catalogState.value = CatalogUiState.Error(err.localizedMessage ?: "Site kataloğu çekilemedi.")
                }
            }
        }
    }

    fun healActiveProvider() {
        val provider = _activeProvider.value ?: return
        activeCatalogJob?.cancel()
        activeCatalogJob = viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            try {
                val aiRepo = com.example.falcontv.data.repository.AiSettingsRepository(getApplication())
                val apiKey = aiRepo.getApiKey()
                if (apiKey.isNullOrBlank()) {
                    _catalogState.value = CatalogUiState.Error("Lütfen Ayarlar -> Yapay Zeka menüsünden Gemini API Anahtarınızı girin.")
                    return@launch
                }

                val dynRepo = com.example.falcontv.data.repository.DynamicSelectorRepository(getApplication())
                val healer = com.example.falcontv.data.scraper.SelfHealingService(apiKey)
                
                // 1. Fetch raw HTML
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val targetUrl = repository.resolveProviderUrl(provider)
                val request = okhttp3.Request.Builder().url(targetUrl).build()
                val response = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { client.newCall(request).execute() }
                val html = response.body?.string() ?: ""

                if (html.isBlank()) {
                    _catalogState.value = CatalogUiState.Error("Ağ hatası: HTML alınamadı.")
                    return@launch
                }

                val doc = org.jsoup.Jsoup.parse(html)
                if (com.example.falcontv.data.scraper.CloudflarePageInspector.isChallengePage(doc.title(), doc.body().text(), html)) {
                    _catalogState.value = CatalogUiState.Error("Site şu anda bot koruması (Cloudflare vb.) altında olduğu için AI onarımı boşa istek atmamak adına iptal edildi. Lütfen sayfayı yenileyin.")
                    return@launch
                }

                // 2. Identify broken selectors
                val broken = mapOf(
                    "catalog_card" to dynRepo.getSelector(provider.name, "catalog_card", "article, .movie-card, .item, .poster-item, .card"),
                    "catalog_title" to dynRepo.getSelector(provider.name, "catalog_title", ".title, h2, h3, h4, .name"),
                    "catalog_link" to dynRepo.getSelector(provider.name, "catalog_link", "a"),
                    "catalog_img" to dynRepo.getSelector(provider.name, "catalog_img", "img")
                )

                // 3. Heal
                val newSelectors = healer.healSelectors(html, broken)

                // 4. Test & Save
                if (newSelectors != null) {
                    dynRepo.saveMultiple(provider.name, newSelectors)
                    // Retry
                    fetchCatalogForActiveProvider()
                } else {
                    _catalogState.value = CatalogUiState.Error("Bot koruması veya ağ hatası nedeniyle onarılamadı.")
                }

            } catch (e: Exception) {
                _catalogState.value = CatalogUiState.Error("Onarım başarısız: ${e.message}")
            }
        }
    }

    private fun updateForYouRecommendations(catalogItems: List<ContentItem>) {
        viewModelScope.launch {
            val watchHistory = repository.getAllWatchProgress()
            val favorites = repository.getFavoriteItems()
            val dismissed = repository.getDismissedRecommendations()

            val recommendations = RecommendationEngine.generateRecommendations(
                catalog = catalogItems,
                watchHistory = watchHistory,
                favorites = favorites,
                dismissed = dismissed,
                maxResults = 15
            )

            if (recommendations.isNotEmpty()) {
                _forYouState.value = CatalogUiState.Success(recommendations)
            } else {
                _forYouState.value = CatalogUiState.Success(emptyList())
            }
        }
    }

    fun dismissForYouItem(item: ContentItem) {
        repository.dismissRecommendation(item)
        val currentState = _forYouState.value
        if (currentState is CatalogUiState.Success) {
            val updated = currentState.items.filter { it.id != item.id && it.detailUrl != item.detailUrl }
            _forYouState.value = CatalogUiState.Success(updated)
        }
    }

    fun searchActiveProvider(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        clearSearchSimilarState()

        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            restoreCatalogAfterSearch()
            return
        }

        if (_activeMainTab.value == "Listem" || _selectedCategory.value == "❤️ Listem") {
            _isRemoteSearchResult.value = false
            return
        }

        if (_activeBottomTab.value == BottomNavTab.LIVE_TV ||
            _activeBottomTab.value == BottomNavTab.PLATFORMS ||
            _activeBottomTab.value == BottomNavTab.MY_LIST ||
            _activeBottomTab.value == BottomNavTab.SETTINGS
        ) {
            _isRemoteSearchResult.value = false
            return
        }

        val activeProvider = _activeProvider.value
        if (activeProvider != null && repository.isDirectPlaylistProvider(activeProvider)) {
            _isRemoteSearchResult.value = false
            val cached = cachedActiveCatalogItems
            if (!cached.isNullOrEmpty() && _catalogState.value !is CatalogUiState.Success) {
                _catalogState.value = CatalogUiState.Success(cached)
            }
            return
        }

        if (trimmed.length < 2) {
            return
        }

        if (_activeFolder.value != null) {
            _activeFolder.value = null
        }

        searchJob = viewModelScope.launch {
            delay(300)
            _catalogState.value = CatalogUiState.Loading

            try {
                if (activeProvider != null) {
                    val providerResult = repository.searchProvider(activeProvider, trimmed)
                    providerResult.onSuccess { items ->
                        val uniqueItems = items.distinctBy { item ->
                            item.detailUrl.trim().lowercase(Locale.ROOT).ifBlank {
                                "${item.title.trim().lowercase(Locale.ROOT)}_${item.category.trim().lowercase(Locale.ROOT)}"
                            }
                        }
                        val relevantItems = ProviderContentMatcher.filterAndSortByRelevance(uniqueItems, trimmed)
                            .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                        _isRemoteSearchResult.value = true
                        _catalogState.value = CatalogUiState.Success(relevantItems)
                        if (relevantItems.isNotEmpty()) {
                            loadSearchSimilarItems(trimmed, relevantItems)
                        } else {
                            clearSearchSimilarState()
                        }
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        clearSearchSimilarState()
                        if (err.message?.startsWith("CLOUDFLARE_REQUIRED:") == true) {
                            val cfUrl = err.message?.substringAfter("CLOUDFLARE_REQUIRED:")
                            if (!requestCloudflareDialog(cfUrl) { searchActiveProvider(query) }) {
                                _catalogState.value = CatalogUiState.Error(
                                    "${activeProvider.name} araması güvenlik doğrulamasına takıldı."
                                )
                            }
                        } else {
                            _catalogState.value = CatalogUiState.Error(
                                err.localizedMessage ?: "${activeProvider.name} araması başarısız oldu."
                            )
                        }
                    }
                } else {
                    val enabledCustomSites = repository.getCustomSiteProviders()
                        .filter { it.isEnabled && !repository.isDirectPlaylistProvider(it) }
                        .distinctBy { repository.resolveProviderUrl(it).lowercase(Locale.ROOT) }
                        .take(5)

                    val (tmdbItems, providerItems) = coroutineScope {
                        val tmdbDeferred = async {
                            try {
                                searchTmdbMultiAsContentItems(trimmed)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        val hdFilmDeferred = async {
                            try {
                                val hdFilmProvider = repository.getHdFilmCehennemiProvider()
                                if (!hdFilmProvider.isEnabled) {
                                    emptyList()
                                } else {
                                    withTimeoutOrNull(4_500L) {
                                        repository.searchProvider(hdFilmProvider, trimmed).getOrDefault(emptyList())
                                    }.orEmpty()
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        val customDeferreds = enabledCustomSites.map { customProvider ->
                            async {
                                try {
                                    withTimeoutOrNull(4_500L) {
                                        repository.searchProvider(customProvider, trimmed).getOrDefault(emptyList())
                                    }.orEmpty()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    emptyList()
                                }
                            }
                        }
                        val hdItems = hdFilmDeferred.await()
                        val customItems = customDeferreds.awaitAll().flatten()
                        tmdbDeferred.await() to (hdItems + customItems)
                    }

                    val merged = ProviderContentMatcher.mergeGlobalSearchResults(
                        tmdbItems = tmdbItems,
                        providerItems = providerItems,
                        query = trimmed
                    ).let { KidsContentFilter.filterItems(it, isKidsModeActive) }
                    _isRemoteSearchResult.value = true
                    _catalogState.value = CatalogUiState.Success(merged)
                    if (merged.isNotEmpty()) {
                        loadSearchSimilarItems(trimmed, merged)
                    } else {
                        clearSearchSimilarState()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                clearSearchSimilarState()
                _catalogState.value = CatalogUiState.Error(
                    e.localizedMessage ?: "Arama sırasında beklenmeyen bir hata oluştu."
                )
            }
        }
    }

    private fun loadSearchSimilarItems(
        query: String,
        primaryResults: List<ContentItem>
    ) {
        searchSimilarJob?.cancel()
        val topMatch = primaryResults.firstOrNull() ?: return
        _isLoadingSearchSimilar.value = true

        searchSimilarJob = viewModelScope.launch {
            try {
                val similar = withContext(Dispatchers.IO) {
                    val tmdbRegex = Regex("""^tmdb://(movie|tv)/(\d+)""", RegexOption.IGNORE_CASE)
                    var tmdbId = 0
                    var isTv = ProviderContentMatcher.isSeriesContent(topMatch)
                    var seedGenreIds = topMatch.genreIds.orEmpty()

                    val directMatch = tmdbRegex.find(topMatch.detailUrl)
                    if (directMatch != null) {
                        isTv = directMatch.groupValues[1].equals("tv", ignoreCase = true)
                        tmdbId = directMatch.groupValues[2].toIntOrNull() ?: 0
                    } else {
                        val tmdbLookup = tmdbClient.searchMulti(topMatch.title).getOrNull().orEmpty()
                            .filter { res ->
                                val mt = res.mediaType?.lowercase(Locale.ROOT)
                                (mt == "movie" || mt == "tv") &&
                                    (!isKidsModeActive || KidsContentFilter.isAllowedTmdbSearchResult(res))
                            }
                        val bestTmdb = tmdbLookup.maxByOrNull { res ->
                            val mt = res.mediaType?.lowercase(Locale.ROOT)
                            val resTitle = (if (mt == "tv") res.name else res.title)
                                ?: res.title ?: res.name ?: ""
                            val resOrig = if (mt == "tv") res.originalName else res.originalTitle
                            ProviderContentMatcher.scoreSearchRelevance(resTitle, resOrig, topMatch.title)
                        }
                        if (bestTmdb != null) {
                            val mt = bestTmdb.mediaType?.lowercase(Locale.ROOT)
                            val bestTitle = (if (mt == "tv") bestTmdb.name else bestTmdb.title)
                                ?: bestTmdb.title ?: bestTmdb.name ?: ""
                            val bestOrig = if (mt == "tv") bestTmdb.originalName else bestTmdb.originalTitle
                            if (ProviderContentMatcher.scoreSearchRelevance(bestTitle, bestOrig, topMatch.title) > 0) {
                                tmdbId = bestTmdb.id
                                isTv = mt == "tv"
                                if (seedGenreIds.isEmpty()) {
                                    seedGenreIds = bestTmdb.genreIds.orEmpty()
                                }
                            }
                        }
                    }

                    val collected = mutableListOf<ContentItem>()
                    if (tmdbId > 0) {
                        val recs = if (isTv) {
                            tmdbClient.getTvRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                        } else {
                            tmdbClient.getMovieRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                        }
                        collected.addAll(recs)

                        if (collected.size < 8) {
                            val sim = if (isTv) {
                                tmdbClient.getTvSimilar(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                            } else {
                                tmdbClient.getMovieSimilar(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                            }
                            collected.addAll(sim)
                        }
                    }

                    // Fallback to same-genre TMDB discovery only when both /recommendations and /similar returned empty
                    if (collected.isEmpty()) {
                        val primaryGenreId = seedGenreIds.firstOrNull { it > 0 }
                        if (primaryGenreId != null) {
                            val byGenre = if (isTv) {
                                tmdbClient.discoverTvShows(genreId = primaryGenreId, page = 1)
                                    .getOrNull()?.map { it.toContentItem() }.orEmpty()
                            } else {
                                tmdbClient.discoverMovies(genreId = primaryGenreId, page = 1)
                                    .getOrNull()?.map { it.toContentItem() }.orEmpty()
                            }
                            collected.addAll(byGenre)
                        }
                    }

                    val excludedUrls = primaryResults.mapNotNull {
                        HiddenContentHelper.canonicalKey(it.detailUrl).takeIf { k -> k.isNotBlank() }
                    }.toSet()
                    val excludedIds = primaryResults.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }.toSet()
                    val excludedTitles = primaryResults.mapNotNull {
                        ProviderContentMatcher.normalizeForFilter(it.title).takeIf { t -> t.isNotBlank() }
                    }.toSet()
                    val hidden = _hiddenItems.value

                    val seenUrls = mutableSetOf<String>()
                    val seenTitles = mutableSetOf<String>()
                    val filtered = collected.filter { item ->
                        if (item.title.isBlank() || item.posterUrl.isBlank()) return@filter false
                        if (HiddenContentHelper.isHidden(item, hidden)) return@filter false
                        val canonUrl = HiddenContentHelper.canonicalKey(item.detailUrl)
                        if (canonUrl.isNotBlank() && canonUrl in excludedUrls) return@filter false
                        if (item.id.isNotBlank() && item.id in excludedIds) return@filter false
                        val normTitle = ProviderContentMatcher.normalizeForFilter(item.title)
                        if (normTitle.isNotBlank() && normTitle in excludedTitles) return@filter false
                        if (canonUrl.isNotBlank() && !seenUrls.add(canonUrl)) return@filter false
                        if (normTitle.isNotBlank() && !seenTitles.add(normTitle)) return@filter false
                        true
                    }

                    KidsContentFilter.filterItems(
                        items = filtered,
                        isKidsMode = isKidsModeActive,
                        prioritizeKids = false
                    ).take(18)
                }

                if (_searchQuery.value.trim() == query && _isRemoteSearchResult.value) {
                    _searchSimilarItems.value = similar
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (_searchQuery.value.trim() == query) {
                    _searchSimilarItems.value = emptyList()
                }
            } finally {
                if (_searchQuery.value.trim() == query) {
                    _isLoadingSearchSimilar.value = false
                }
            }
        }
    }

    private suspend fun searchTmdbMultiAsContentItems(query: String): List<ContentItem> {
        val result = tmdbClient.searchMulti(query).getOrNull() ?: return emptyList()
        val mapped = result.mapNotNull { item ->
            val mediaType = item.mediaType?.lowercase(Locale.ROOT) ?: return@mapNotNull null
            if (mediaType != "movie" && mediaType != "tv") return@mapNotNull null
            if (isKidsModeActive && !KidsContentFilter.isAllowedTmdbSearchResult(item)) return@mapNotNull null

            val title = (if (mediaType == "tv") item.name else item.title)
                ?.takeIf { it.isNotBlank() }
                ?: item.title?.takeIf { it.isNotBlank() }
                ?: item.name?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val originalTitle = (if (mediaType == "tv") item.originalName else item.originalTitle)
                ?.takeIf { it.isNotBlank() }

            val posterUrl = item.posterPath
                ?.takeIf { it.isNotBlank() }
                ?.let { "https://image.tmdb.org/t/p/w500$it" }
                .orEmpty()
            if (posterUrl.isBlank()) return@mapNotNull null

            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            val year = (if (mediaType == "tv") item.firstAirDate else item.releaseDate)
                ?.take(4)
                .orEmpty()
            val detailPath = if (mediaType == "tv") "tv" else "movie"

            ContentItem(
                id = "tmdb_s_${detailPath}_${item.id}",
                title = title,
                originalTitle = originalTitle,
                posterUrl = posterUrl,
                detailUrl = "tmdb://$detailPath/${item.id}?title=$encodedTitle",
                category = if (mediaType == "tv") "Dizi" else "Film",
                providerName = "TMDb",
                year = year,
                rating = DiscoveryCatalogs.formatImdbScore(item.voteAverage),
                genreIds = item.genreIds,
                isAdult = item.adult
            )
        }.distinctBy { it.detailUrl }

        return ProviderContentMatcher.filterAndSortByRelevance(mapped, query)
            .let { KidsContentFilter.filterItems(it, isKidsModeActive) }
    }

    fun getAllCatalogItems(): List<ContentItem> {
        val itemsList = LinkedHashSet<ContentItem>()

        (_catalogState.value as? CatalogUiState.Success)?.items?.let { itemsList.addAll(it) }
        (_movieGenreState.value as? CatalogUiState.Success)?.items?.let { itemsList.addAll(it) }
        (_seriesGenreState.value as? CatalogUiState.Success)?.items?.let { itemsList.addAll(it) }
        (_forYouState.value as? CatalogUiState.Success)?.items?.let { itemsList.addAll(it) }
        (_platformContentState.value as? CatalogUiState.Success)?.items?.let { itemsList.addAll(it) }

        _homeCategoryRows.value.values.forEach { rowState ->
            itemsList.addAll(rowState.items)
        }

        runCatching { itemsList.addAll(repository.getFavoriteItems()) }
        runCatching { itemsList.addAll(repository.getSavedItems()) }

        return itemsList.distinctBy { item ->
            val key = HiddenContentHelper.canonicalKey(item.detailUrl)
            if (key.isNotBlank()) key else HiddenContentHelper.normalizeTitle(item.title)
        }.let { KidsContentFilter.filterItems(it, isKidsModeActive, prioritizeKids = false) }
    }

    fun getSimilarItems(
        currentItem: ContentItem,
        currentDetail: ContentDetail? = null,
        tmdbRecommendations: List<ContentItem> = emptyList()
    ): List<ContentItem> {
        val hidden = _hiddenItems.value
        val catalog = getAllCatalogItems()

        val targetIsSeries = currentDetail?.isSeries == true ||
                (currentDetail?.episodes?.size ?: 0) > 1 ||
                currentItem.category.contains("dizi", ignoreCase = true) ||
                currentItem.category.contains("anime", ignoreCase = true) ||
                currentItem.detailUrl.contains("tmdb://tv/", ignoreCase = true)

        fun isSelf(cand: ContentItem): Boolean {
            if (cand.id.isNotBlank() && currentItem.id.isNotBlank() && cand.id == currentItem.id) return true
            if (cand.detailUrl.isNotBlank() && currentItem.detailUrl.isNotBlank()) {
                val keyCand = HiddenContentHelper.canonicalKey(cand.detailUrl)
                val keyTarget = HiddenContentHelper.canonicalKey(currentItem.detailUrl)
                if (keyCand.isNotBlank() && keyCand == keyTarget) return true
            }
            val normCand = HiddenContentHelper.normalizeTitle(cand.title)
            val normTarget = HiddenContentHelper.normalizeTitle(currentItem.title)
            return normCand.isNotBlank() && normCand == normTarget
        }

        fun extractGenreTokens(rawCategory: String?, genreList: List<String>?): Set<String> {
            val tokens = mutableSetOf<String>()
            genreList?.forEach { g ->
                g.split(",", "/", "•", "&", "|", "-").forEach { sub ->
                    val norm = sub.trim().lowercase(Locale("tr", "TR"))
                    if (norm.isNotBlank()) tokens.add(norm)
                }
            }
            rawCategory?.split(",", "/", "•", "&", "|", "-")?.forEach { sub ->
                val norm = sub.trim().lowercase(Locale("tr", "TR"))
                if (norm.isNotBlank() && norm != "genel" && norm != "film" && norm != "dizi") {
                    tokens.add(norm)
                }
            }
            return tokens
        }

        val targetGenres = extractGenreTokens(currentDetail?.category ?: currentItem.category, currentDetail?.genres)
        val targetCountry = (currentDetail?.country ?: "").lowercase(Locale("tr", "TR"))
        val isTargetTr = targetCountry.contains("tr") ||
                targetCountry.contains("türkiye") ||
                currentItem.title.contains("yerli", ignoreCase = true) ||
                currentItem.category.contains("yerli", ignoreCase = true)
        val targetYearInt = Regex("""\b(19\d{2}|20\d{2})\b""").find(currentDetail?.year ?: currentItem.year)?.value?.toIntOrNull()

        val validCandidates = catalog.filter { cand ->
            !isSelf(cand) && !HiddenContentHelper.isHidden(cand, hidden)
        }

        val (sameTypeCandidates, otherTypeCandidates) = validCandidates.partition { cand ->
            val candIsSeries = cand.category.contains("dizi", ignoreCase = true) ||
                    cand.category.contains("anime", ignoreCase = true) ||
                    cand.detailUrl.contains("tmdb://tv/", ignoreCase = true)
            candIsSeries == targetIsSeries
        }

        val resultList = mutableListOf<ContentItem>()
        val addedKeys = mutableSetOf<String>()

        fun addItem(item: ContentItem): Boolean {
            val key = HiddenContentHelper.canonicalKey(item.detailUrl).ifBlank {
                HiddenContentHelper.normalizeTitle(item.title)
            }
            if (key.isBlank() || addedKeys.contains(key)) return false
            addedKeys.add(key)
            resultList.add(item)
            return true
        }

        // 1. Prioritize TMDB recommendations (preferring catalog matches)
        if (tmdbRecommendations.isNotEmpty()) {
            for (rec in tmdbRecommendations) {
                if (resultList.size >= 12) break
                if (isSelf(rec) || HiddenContentHelper.isHidden(rec, hidden)) continue

                val catalogMatch = sameTypeCandidates.firstOrNull { cand ->
                    val candKey = HiddenContentHelper.canonicalKey(cand.detailUrl)
                    val recKey = HiddenContentHelper.canonicalKey(rec.detailUrl)
                    (candKey.isNotBlank() && candKey == recKey) ||
                            HiddenContentHelper.normalizeTitle(cand.title) == HiddenContentHelper.normalizeTitle(rec.title)
                }
                if (catalogMatch != null) {
                    addItem(catalogMatch)
                } else {
                    addItem(rec)
                }
            }
        }

        fun calculateScore(cand: ContentItem): Double {
            var score = 0.0

            val candGenres = extractGenreTokens(cand.category, null)
            val commonCount = candGenres.count { targetGenres.contains(it) }
            score += commonCount * 30.0

            val candCatLower = cand.category.lowercase(Locale("tr", "TR"))
            val candTitleLower = cand.title.lowercase(Locale("tr", "TR"))
            val isCandTr = candCatLower.contains("tr") ||
                    candCatLower.contains("türkiye") ||
                    candCatLower.contains("yerli") ||
                    candTitleLower.contains("yerli")
            if (isTargetTr == isCandTr) {
                score += 15.0
            }

            val candYearInt = Regex("""\b(19\d{2}|20\d{2})\b""").find(cand.year)?.value?.toIntOrNull()
            if (targetYearInt != null && candYearInt != null) {
                if (kotlin.math.abs(targetYearInt - candYearInt) <= 3) {
                    score += 10.0
                }
            }

            val ratingStr = DiscoveryCatalogs.sanitizeImdbScoreText(cand.rating)
            val ratingVal = ratingStr.toDoubleOrNull() ?: 0.0
            if (ratingVal > 0) {
                score += ratingVal * 2.0
            }

            return score
        }

        // 2. Score and append same content type candidates
        if (resultList.size < 12) {
            val scoredSameType = sameTypeCandidates
                .filter { cand ->
                    val key = HiddenContentHelper.canonicalKey(cand.detailUrl).ifBlank {
                        HiddenContentHelper.normalizeTitle(cand.title)
                    }
                    !addedKeys.contains(key)
                }
                .map { it to calculateScore(it) }
                .sortedByDescending { it.second }

            for ((item, _) in scoredSameType) {
                if (resultList.size >= 12) break
                addItem(item)
            }
        }

        // 3. Fallback if still under 12: score and append other type candidates
        if (resultList.size < 12) {
            val scoredOtherType = otherTypeCandidates
                .filter { cand ->
                    val key = HiddenContentHelper.canonicalKey(cand.detailUrl).ifBlank {
                        HiddenContentHelper.normalizeTitle(cand.title)
                    }
                    !addedKeys.contains(key)
                }
                .map { it to calculateScore(it) }
                .sortedByDescending { it.second }

            for ((item, _) in scoredOtherType) {
                if (resultList.size >= 12) break
                addItem(item)
            }
        }

        return resultList.take(12)
    }

    fun openContentDetail(contentItem: ContentItem) {
        if (isKidsModeActive && !KidsContentFilter.isAllowedContentItem(contentItem)) {
            _kidsContentBlockedNotice.value = "\"${contentItem.title}\" içeriği 13+ yaş sınırı veya türü nedeniyle Çocuk Profili'nde engellendi."
            return
        }
        // 1) If this item is a favorited/saved Live TV or M3U channel, play it directly without scraping HTML
        val matchedLiveChannel = _liveTvChannels.value.firstOrNull { ch ->
            ch.id == contentItem.id ||
                (ch.streamUrl.isNotBlank() && ch.streamUrl.equals(contentItem.detailUrl, ignoreCase = true))
        }
        if (matchedLiveChannel != null) {
            playLiveTvChannel(matchedLiveChannel)
            return
        }
        if (DiscoveryCatalogs.isDirectLiveOrStreamContentItem(contentItem)) {
            playLiveTvChannel(
                LiveTvChannel(
                    id = contentItem.id,
                    name = contentItem.title,
                    category = contentItem.category.ifBlank { "Canlı TV" },
                    logoUrl = contentItem.posterUrl,
                    streamUrl = contentItem.detailUrl,
                    playlistName = contentItem.providerName.takeUnless {
                        it.equals("Canlı TV", ignoreCase = true)
                    }.orEmpty()
                )
            )
            return
        }

        val isDirectUrl = contentItem.detailUrl.endsWith(".m3u8") ||
                contentItem.detailUrl.endsWith(".mp4") ||
                contentItem.detailUrl.contains(".m3u8?") ||
                (contentItem.detailUrl.contains("vixolity", ignoreCase = true) &&
                        contentItem.detailUrl.contains("/vs/", ignoreCase = true))
        val isTvCategory = contentItem.category.lowercase().contains("tv") ||
                           contentItem.category.lowercase().contains("canlı")

        if (isTvCategory && !isDirectUrl && !contentItem.detailUrl.startsWith("tmdb://", ignoreCase = true)) {
            val episode = Episode(title = contentItem.title, url = contentItem.detailUrl)
            _currentPlayingEpisodeTitle.value = contentItem.title
            cancelExtraction()
            resetBackgroundQualityUpgradeState(cancelEnrichment = true)
            activeWatchProgressMeta = null
            pendingResumePositionMs = 0L

            activePlayJob = viewModelScope.launch {
                startImmediatePlayerLoading(
                    title = contentItem.title,
                    posterUrl = contentItem.posterUrl,
                    category = _activeProvider.value?.name ?: "Video"
                )
                _playerLoadingStage.value = PlayerLoadingStage.RESOLVING_STREAM

                val result = repository.extractEpisodeStream(episode.url)
                result.onSuccess { media ->
                    _isExtractingStream.value = false
                    _sniffingPageUrl.value = null
                    _activeLiveTvChannelId.value = null
                    _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
                    val preservedId = _playingMedia.value?.takeIf { it.streamUrl.isBlank() }?.id
                    _playingMedia.value = media.copy(
                        id = preservedId ?: media.id,
                        title = contentItem.title,
                        category = _activeProvider.value?.name ?: "Video"
                    )
                }.onFailure {
                    _isExtractingStream.value = false
                    _sniffingPageUrl.value = null
                    clearPreparingPlayerIfStillLoading()
                    _playingWebPage.value = contentItem.title to episode.url
                }
            }
            return
        }

        activeDetailJob?.cancel()
        cancelPreExtraction()
        if (currentContentDetailUrl != contentItem.detailUrl) {
            cancelDetailSourcePreScan(clearState = true)
        } else {
            cancelDetailSourcePreScan(clearState = false)
        }
        val previewBackdropUrl = contentItem.backdropUrl
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: _heroBannerItems.value
                .firstOrNull { it.detailUrl == contentItem.detailUrl && it.backdropUrl.isNotBlank() }
                ?.backdropUrl
                ?.trim()

        currentContentDetailUrl = contentItem.detailUrl
        _selectedContentDetailUrl.value = contentItem.detailUrl
        currentSelectedContentItem = contentItem
        _detailLoadingPreview.value = DetailLoadingPreview(
            title = contentItem.title.trim(),
            backdropUrl = previewBackdropUrl,
            posterUrl = contentItem.posterUrl.trim(),
            detailUrl = contentItem.detailUrl
        )
        _isLoadingDetail.value = true
        _streamExtractError.value = null

        activeDetailJob = viewModelScope.launch {
            val initialCatalogSimilar = getSimilarItems(contentItem)

            if (contentItem.detailUrl.startsWith("tmdb://")) {
                val uriStr = contentItem.detailUrl.substringAfter("tmdb://")
                val isTv = uriStr.startsWith("tv/")
                val idStr = uriStr.substringAfter("/").substringBefore("?")
                val tmdbId = idStr.toIntOrNull() ?: 0

                var title = contentItem.title
                var originalTitle = ""
                var overview = ""
                var posterUrl = contentItem.posterUrl
                var backdropUrl = previewBackdropUrl ?: contentItem.posterUrl
                var year = contentItem.year.ifBlank { "2024" }
                var rating = "8.2"
                var resolvedTmdbId: Int? = tmdbId.takeIf { it > 0 }
                var resolvedImdbId: String? = null
                var tmdbVoteAverage: Double? = null
                var tmdbVoteCount: Int? = null
                var realImdbRating: String? = null
                var duration = ""
                var genres = listOf("Aksiyon", "Dram", "Sinema")
                var castList = emptyList<CastMember>()
                var trailerUrl = ""
                var tvEpisodes = emptyList<Episode>()
                var logoUrl: String? = null
                var tmdbLastAiredKey: String? = null
                var resolvedPlatformInfo: PlatformLogoInfo? = null
                var ageRating = contentItem.safeAgeRating
                var resolvedAdultFlag = contentItem.isAdult
                var smartSigns = emptyList<com.example.falcontv.data.model.SmartSign>()
                var movieCollection: ContentCollection? = null

                var tmdbRecs = emptyList<ContentItem>()

                if (tmdbId > 0) {
                    if (isTv) {
                        tmdbClient.getTvDetails(tmdbId).onSuccess { tv ->
                            title = tv.name
                            originalTitle = tv.originalName.orEmpty()
                            val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                            tmdbLastAiredKey = tv.lastEpisodeToAir
                                ?.takeIf { ep ->
                                    ep.seasonNumber > 0 && ep.episodeNumber > 0 &&
                                        (ep.airDate.isNullOrBlank() || EpisodeTrackingHelper.isAiredOnOrBefore(ep.airDate, todayIso))
                                }
                                ?.let { "S${it.seasonNumber}E${it.episodeNumber}" }
                            if (tv.fullPosterUrl.isNotBlank()) posterUrl = tv.fullPosterUrl
                            logoUrl = tv.bestLogoUrl
                            tv.resolvedPlatformLogo?.takeIf { it.hasLogo }?.let { info ->
                                resolvedPlatformInfo = info
                                recordPlatformLogoCache(isTv = true, tmdbId = tmdbId, info = info)
                            }
                            val orderedSeasons = tv.seasons.orEmpty()
                                .filter { it.seasonNumber > 0 }
                                .sortedBy { it.seasonNumber }
                            val (resolvedEpisodes, fetchedImdbRating) = coroutineScope {
                                val imdbDeferred = async {
                                    fetchOmdbImdbRating(tv.externalIds?.imdbId)
                                }
                                val episodesList = orderedSeasons.map { season ->
                                    async {
                                        tmdbClient.getTvSeasonDetails(tmdbId, season.seasonNumber)
                                            .getOrNull()
                                            ?.episodes
                                            .orEmpty()
                                            .sortedBy { it.episodeNumber }
                                            .map { episode ->
                                                Episode(
                                                    title = episode.name?.takeIf { it.isNotBlank() }
                                                        ?: "Bölüm " + episode.episodeNumber,
                                                    url = "tmdb://tv/$tmdbId?season=${season.seasonNumber}&episode=${episode.episodeNumber}",
                                                    episodeCode = "S" + season.seasonNumber + " B" + episode.episodeNumber,
                                                    duration = episode.runtime?.let { it.toString() + " dk" } ?: "",
                                                    airDate = episode.airDate.orEmpty().take(4),
                                                    thumbnailUrl = episode.fullStillUrl.ifBlank { posterUrl },
                                                    voteAverage = episode.voteAverage ?: 0.0
                                                )
                                            }
                                    }
                                }.awaitAll().flatten()
                                episodesList to imdbDeferred.await()
                            }
                            tvEpisodes = resolvedEpisodes
                            realImdbRating = fetchedImdbRating
                            resolvedTmdbId = tv.id.takeIf { it > 0 } ?: resolvedTmdbId
                            resolvedImdbId = tv.externalIds?.imdbId?.trim()?.takeIf { it.isNotBlank() }
                            overview = tv.overview ?: ""
                            if (tv.fullPosterUrl.isNotBlank()) posterUrl = tv.fullPosterUrl
                            if (tv.fullBackdropUrl.isNotBlank()) backdropUrl = tv.fullBackdropUrl
                            if (tv.releaseYear.isNotBlank()) year = tv.releaseYear
                            
                            val avgRuntime = tv.episodeRunTime?.firstOrNull { it > 0 }
                                ?: tv.lastEpisodeToAir?.runtime?.takeIf { it > 0 }
                            val firstEpisodeDuration = resolvedEpisodes.firstOrNull { it.duration.isNotBlank() }?.duration
                            duration = when {
                                avgRuntime != null -> "$avgRuntime dk"
                                !firstEpisodeDuration.isNullOrBlank() -> firstEpisodeDuration
                                tv.numberOfSeasons != null && tv.numberOfSeasons > 0 -> "${tv.numberOfSeasons} Sezon"
                                else -> ""
                            }
                            
                            rating = String.format(Locale.US, "%.1f", tv.voteAverage)
                            tmdbVoteAverage = tv.voteAverage
                            tmdbVoteCount = tv.voteCount
                            if (!tv.genres.isNullOrEmpty()) genres = tv.genres.map { it.name }
                            ageRating = tv.computedAgeRating.ifBlank { ageRating }
                            resolvedAdultFlag = resolvedAdultFlag || (tv.adult == true)
                            smartSigns = tv.getComputedSmartSigns()
                            castList = tv.credits?.cast?.take(14)?.map {
                                CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl, personId = it.id)
                            } ?: emptyList()
                            var key = tv.youtubeTrailerKey
                            if (key == null) {
                                key = tmdbClient.getTvVideos(tmdbId).getOrNull()?.let { com.example.falcontv.data.tmdb.findBestYoutubeTrailerKey(it) }
                            }
                            if (key != null) {
                                trailerUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                            } else {
                                val searchQ = java.net.URLEncoder.encode("${tv.name} ${tv.releaseYear} resmi fragman", "UTF-8")
                                trailerUrl = "https://www.youtube.com/results?search_query=$searchQ"
                            }
                        }
                        tmdbRecs = runCatching {
                            tmdbClient.getTvRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                        }.getOrDefault(emptyList())
                    } else {
                        tmdbClient.getMovieDetails(tmdbId).onSuccess { m ->
                            title = m.title
                            originalTitle = m.originalTitle.orEmpty()
                            overview = m.overview ?: ""
                            if (m.fullPosterUrl.isNotBlank()) posterUrl = m.fullPosterUrl
                            if (m.fullBackdropUrl.isNotBlank()) backdropUrl = m.fullBackdropUrl
                            logoUrl = m.bestLogoUrl
                            m.resolvedPlatformLogo?.takeIf { it.hasLogo }?.let { info ->
                                resolvedPlatformInfo = info
                                recordPlatformLogoCache(isTv = false, tmdbId = tmdbId, info = info)
                            }
                            if (m.releaseYear.isNotBlank()) year = m.releaseYear
                            rating = String.format(Locale.US, "%.1f", m.voteAverage)
                            tmdbVoteAverage = m.voteAverage
                            tmdbVoteCount = m.voteCount
                            duration = m.formattedDuration
                            if (!m.genres.isNullOrEmpty()) genres = m.genres.map { it.name }
                            ageRating = m.computedAgeRating.ifBlank { ageRating }
                            resolvedAdultFlag = resolvedAdultFlag || (m.adult == true)
                            smartSigns = m.getComputedSmartSigns()
                            castList = m.credits?.cast?.take(14)?.map {
                                CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl, personId = it.id)
                            } ?: emptyList()
                            val (key, resolvedCollection, fetchedImdbRating) = coroutineScope {
                                val trailerDeferred = async {
                                    m.youtubeTrailerKey ?: tmdbClient.getMovieVideos(tmdbId).getOrNull()
                                        ?.let { com.example.falcontv.data.tmdb.findBestYoutubeTrailerKey(it) }
                                }
                                val collectionDeferred = async {
                                    fetchMovieCollection(m)
                                }
                                val imdbDeferred = async {
                                    fetchOmdbImdbRating(m.externalIds?.imdbId)
                                }
                                Triple(trailerDeferred.await(), collectionDeferred.await(), imdbDeferred.await())
                            }
                            movieCollection = resolvedCollection
                            realImdbRating = fetchedImdbRating
                            resolvedTmdbId = m.id.takeIf { it > 0 } ?: resolvedTmdbId
                            resolvedImdbId = m.externalIds?.imdbId?.trim()?.takeIf { it.isNotBlank() }
                            if (key != null) {
                                trailerUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                            } else {
                                val searchQ = java.net.URLEncoder.encode("${m.title} ${m.releaseYear} resmi fragman", "UTF-8")
                                trailerUrl = "https://www.youtube.com/results?search_query=$searchQ"
                            }
                        }
                        tmdbRecs = runCatching {
                            tmdbClient.getMovieRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                        }.getOrDefault(emptyList())
                    }
                }

                val cachedFallbackPlatform = if (resolvedPlatformInfo == null && tmdbId > 0) {
                    platformLogoTypedCache["${if (isTv) "tv" else "movie"}:$tmdbId"]?.takeIf { it.hasLogo }
                } else {
                    null
                }
                val effectivePlatformInfo = resolvedPlatformInfo ?: cachedFallbackPlatform
                val itemFallbackProvider = contentItem.providerName
                    .takeUnless { it.isBlank() || it.equals("TMDb", ignoreCase = true) }
                    .orEmpty()
                val finalProviderName = effectivePlatformInfo?.name?.takeIf { it.isNotBlank() }
                    ?: itemFallbackProvider.ifBlank { contentItem.platforms?.firstOrNull().orEmpty() }
                val finalPlatformLogoUrl = when {
                    effectivePlatformInfo != null -> if (effectivePlatformInfo.localLogoRes != null) null else effectivePlatformInfo.logoUrl
                    else -> contentItem.platformLogoUrl
                }
                val finalIsPlatformLogoSquare = when {
                    effectivePlatformInfo != null -> if (effectivePlatformInfo.localLogoRes != null) false else effectivePlatformInfo.isSquareIcon
                    else -> contentItem.isPlatformLogoSquare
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

                val baseTmdbDetail = ContentDetail(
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
                    imdbId = resolvedImdbId,
                    tmdbId = resolvedTmdbId,
                    imdbRating = realImdbRating,
                    tmdbVoteAverage = tmdbVoteAverage,
                    tmdbVoteCount = tmdbVoteCount,
                    tmdbRating = "%${((rating.toDoubleOrNull() ?: 8.0) * 10).toInt()}",
                    ageRating = ageRating.takeIf { it.isNotBlank() },
                    providerName = finalProviderName,
                    contentWarnings = smartSigns,
                    genres = genres,
                    trailerUrl = trailerUrl,
                    logoUrl = logoUrl,
                    platformLogoUrl = finalPlatformLogoUrl,
                    isPlatformLogoSquare = finalIsPlatformLogoSquare,
                    similarItems = emptyList(),
                    collection = movieCollection
                )

                if (!isActive || currentContentDetailUrl != contentItem.detailUrl) return@launch

                if (isKidsModeActive && !KidsContentFilter.isAllowedContentDetail(baseTmdbDetail, isAdultFlag = resolvedAdultFlag)) {
                    _selectedContentDetail.value = null
                    _detailLoadingPreview.value = null
                    _isLoadingDetail.value = false
                    _kidsContentBlockedNotice.value = "\"${baseTmdbDetail.title}\" içeriği 13+ yaş sınırı nedeniyle Çocuk Profili'nde engellendi."
                    return@launch
                }

                val resolvedTmdbDetail = baseTmdbDetail.copy(
                    similarItems = KidsContentFilter.filterItems(
                        getSimilarItems(contentItem, baseTmdbDetail, tmdbRecs),
                        isKidsMode = isKidsModeActive,
                        prioritizeKids = false
                    )
                )
                if (!isActive || currentContentDetailUrl != contentItem.detailUrl) return@launch
                _selectedContentDetail.value = resolvedTmdbDetail
                _detailLoadingPreview.value = null
                _isLoadingDetail.value = false
                if (resolvedPlatformInfo?.hasLogo == true) {
                    applyPlatformLogosToCatalogStates()
                }
                if (isTv) {
                    syncSeriesEpisodeBaselineOnDetailOpened(
                        detailUrl = contentItem.detailUrl,
                        latestAiredKey = tmdbLastAiredKey,
                        episodes = if (tmdbLastAiredKey == null) episodes else emptyList()
                    )
                }

                startDetailBackgroundPreScan(
                    detail = resolvedTmdbDetail,
                    detailUrl = contentItem.detailUrl
                )
                return@launch
            }

            // Web Scraper or Site Provider Content
            val fetchResult = repository.fetchContentDetail(contentItem.detailUrl)
            if (!isActive || currentContentDetailUrl != contentItem.detailUrl) return@launch
            fetchResult.onSuccess { scrapedDetail ->
                var finalDetail = scrapedDetail.copy(
                    posterUrl = scrapedDetail.posterUrl.ifBlank { contentItem.posterUrl },
                    backdropUrl = scrapedDetail.backdropUrl.orEmpty()
                        .ifBlank { previewBackdropUrl.orEmpty() }
                        .ifBlank { null }
                )

                finalDetail = finalDetail.copy(
                    similarItems = getSimilarItems(contentItem, finalDetail)
                )

                var tmdbRecs = emptyList<ContentItem>()

                // Try enriching with TMDB Search for real cast, backdrop, and overview
                tmdbClient.searchMulti(contentItem.title).onSuccess { searchResults ->
                    val topResult = searchResults.firstOrNull()
                    if (topResult != null) {
                        val isTv = topResult.mediaType == "tv"
                        val tmdbId = topResult.id
                        if (isTv) {
                            tmdbClient.getTvDetails(tmdbId).onSuccess { tv ->
                                var tUrl = finalDetail.trailerUrl
                                val (key, fetchedImdbRating) = coroutineScope {
                                    val trailerDeferred = async {
                                        tv.youtubeTrailerKey ?: tmdbClient.getTvVideos(tmdbId).getOrNull()
                                            ?.let { com.example.falcontv.data.tmdb.findBestYoutubeTrailerKey(it) }
                                    }
                                    val imdbDeferred = async {
                                        fetchOmdbImdbRating(tv.externalIds?.imdbId)
                                    }
                                    trailerDeferred.await() to imdbDeferred.await()
                                }
                                if (key != null) {
                                    tUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                                } else if (tUrl.isBlank()) {
                                    val searchQ = java.net.URLEncoder.encode("${tv.name} ${tv.releaseYear} resmi fragman", "UTF-8")
                                    tUrl = "https://www.youtube.com/results?search_query=$searchQ"
                                }
                                val resolvedPlatform = tv.resolvedPlatformLogo?.takeIf { it.hasLogo }
                                if (resolvedPlatform != null) {
                                    recordPlatformLogoCache(isTv = true, tmdbId = tmdbId, info = resolvedPlatform)
                                }
                                val tvAvgRuntime = tv.episodeRunTime?.firstOrNull { it > 0 }
                                    ?: tv.lastEpisodeToAir?.runtime?.takeIf { it > 0 }
                                val resolvedTvDuration = when {
                                    tvAvgRuntime != null -> "$tvAvgRuntime dk"
                                    tv.numberOfSeasons != null && tv.numberOfSeasons > 0 -> "${tv.numberOfSeasons} Sezon"
                                    else -> ""
                                }
                                finalDetail = finalDetail.copy(
                                    title = tv.name.ifBlank { finalDetail.title },
                                    backdropUrl = if (tv.fullBackdropUrl.isNotBlank()) tv.fullBackdropUrl else finalDetail.backdropUrl,
                                    description = if (finalDetail.description.length < 20 && !tv.overview.isNullOrBlank()) tv.overview else finalDetail.description,
                                    imdbId = tv.externalIds?.imdbId?.trim()?.takeIf { it.isNotBlank() } ?: finalDetail.imdbId,
                                    tmdbId = tv.id.takeIf { it > 0 } ?: tmdbId.takeIf { it > 0 } ?: finalDetail.tmdbId,
                                    imdbRating = fetchedImdbRating ?: finalDetail.imdbRating,
                                    tmdbVoteAverage = tv.voteAverage,
                                    tmdbVoteCount = tv.voteCount,
                                    tmdbRating = "%${(tv.voteAverage * 10).toInt()}",
                                    duration = resolvedTvDuration.ifBlank {
                                        finalDetail.duration.takeUnless {
                                            it.equals("2s 15dk", ignoreCase = true) ||
                                                it.equals("2s 40dk", ignoreCase = true) ||
                                                it.equals("2s 42dk", ignoreCase = true)
                                        }.orEmpty()
                                    },
                                    genres = if (!tv.genres.isNullOrEmpty()) tv.genres.map { it.name } else finalDetail.genres,
                                    cast = if (!tv.credits?.cast.isNullOrEmpty()) {
                                        tv.credits?.cast?.take(14)?.map {
                                            CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl, personId = it.id)
                                        } ?: finalDetail.cast
                                    } else finalDetail.cast,
                                    trailerUrl = tUrl,
                                    logoUrl = tv.bestLogoUrl ?: finalDetail.logoUrl,
                                    providerName = resolvedPlatform?.name?.ifBlank { finalDetail.providerName } ?: finalDetail.providerName,
                                    platformLogoUrl = when {
                                        resolvedPlatform != null -> if (resolvedPlatform.localLogoRes != null) null else resolvedPlatform.logoUrl
                                        else -> finalDetail.platformLogoUrl
                                    },
                                    isPlatformLogoSquare = when {
                                        resolvedPlatform != null -> if (resolvedPlatform.localLogoRes != null) false else resolvedPlatform.isSquareIcon
                                        else -> finalDetail.isPlatformLogoSquare
                                    }
                                )
                            }
                            tmdbRecs = runCatching {
                                tmdbClient.getTvRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                            }.getOrDefault(emptyList())
                        } else {
                            tmdbClient.getMovieDetails(tmdbId).onSuccess { m ->
                                var tUrl = finalDetail.trailerUrl
                                val (key, movieCollection, fetchedImdbRating) = coroutineScope {
                                    val trailerDeferred = async {
                                        m.youtubeTrailerKey ?: tmdbClient.getMovieVideos(tmdbId).getOrNull()
                                            ?.let { com.example.falcontv.data.tmdb.findBestYoutubeTrailerKey(it) }
                                    }
                                    val collectionDeferred = async {
                                        fetchMovieCollection(m)
                                    }
                                    val imdbDeferred = async {
                                        fetchOmdbImdbRating(m.externalIds?.imdbId)
                                    }
                                    Triple(trailerDeferred.await(), collectionDeferred.await(), imdbDeferred.await())
                                }
                                if (key != null) {
                                    tUrl = "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                                } else if (tUrl.isBlank()) {
                                    val searchQ = java.net.URLEncoder.encode("${m.title} ${m.releaseYear} resmi fragman", "UTF-8")
                                    tUrl = "https://www.youtube.com/results?search_query=$searchQ"
                                }
                                val resolvedPlatform = m.resolvedPlatformLogo?.takeIf { it.hasLogo }
                                if (resolvedPlatform != null) {
                                    recordPlatformLogoCache(isTv = false, tmdbId = tmdbId, info = resolvedPlatform)
                                }
                                finalDetail = finalDetail.copy(
                                    title = m.title.ifBlank { finalDetail.title },
                                    backdropUrl = if (m.fullBackdropUrl.isNotBlank()) m.fullBackdropUrl else finalDetail.backdropUrl,
                                    description = if (finalDetail.description.length < 20 && !m.overview.isNullOrBlank()) m.overview else finalDetail.description,
                                    imdbId = m.externalIds?.imdbId?.trim()?.takeIf { it.isNotBlank() } ?: finalDetail.imdbId,
                                    tmdbId = m.id.takeIf { it > 0 } ?: tmdbId.takeIf { it > 0 } ?: finalDetail.tmdbId,
                                    imdbRating = fetchedImdbRating ?: finalDetail.imdbRating,
                                    tmdbVoteAverage = m.voteAverage,
                                    tmdbVoteCount = m.voteCount,
                                    tmdbRating = "%${(m.voteAverage * 10).toInt()}",
                                    duration = m.formattedDuration,
                                    genres = if (!m.genres.isNullOrEmpty()) m.genres.map { it.name } else finalDetail.genres,
                                    cast = if (!m.credits?.cast.isNullOrEmpty()) {
                                        m.credits?.cast?.take(14)?.map {
                                            CastMember(it.name, it.character ?: "Oyuncu", it.fullProfileUrl, personId = it.id)
                                        } ?: finalDetail.cast
                                    } else finalDetail.cast,
                                    trailerUrl = tUrl,
                                    logoUrl = m.bestLogoUrl ?: finalDetail.logoUrl,
                                    providerName = resolvedPlatform?.name?.ifBlank { finalDetail.providerName } ?: finalDetail.providerName,
                                    platformLogoUrl = when {
                                        resolvedPlatform != null -> if (resolvedPlatform.localLogoRes != null) null else resolvedPlatform.logoUrl
                                        else -> finalDetail.platformLogoUrl
                                    },
                                    isPlatformLogoSquare = when {
                                        resolvedPlatform != null -> if (resolvedPlatform.localLogoRes != null) false else resolvedPlatform.isSquareIcon
                                        else -> finalDetail.isPlatformLogoSquare
                                    },
                                    collection = movieCollection ?: finalDetail.collection
                                )
                            }
                            tmdbRecs = runCatching {
                                tmdbClient.getMovieRecommendations(tmdbId).getOrNull()?.map { it.toContentItem() }.orEmpty()
                            }.getOrDefault(emptyList())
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

                val updatedSimilar = getSimilarItems(contentItem, finalDetail, tmdbRecs)

                val finalResolvedDetail = finalDetail.copy(
                    description = cleanDescription,
                    isSeries = detectedIsSeries,
                    similarItems = KidsContentFilter.filterItems(
                        updatedSimilar,
                        isKidsMode = isKidsModeActive,
                        prioritizeKids = false
                    )
                )

                if (!isActive || currentContentDetailUrl != contentItem.detailUrl) return@launch

                if (isKidsModeActive && !KidsContentFilter.isAllowedContentDetail(finalResolvedDetail, isAdultFlag = contentItem.isAdult)) {
                    _selectedContentDetail.value = null
                    _detailLoadingPreview.value = null
                    _isLoadingDetail.value = false
                    _kidsContentBlockedNotice.value = "\"${finalResolvedDetail.title}\" içeriği 13+ yaş sınırı nedeniyle Çocuk Profili'nde engellendi."
                    return@launch
                }

                _selectedContentDetail.value = finalResolvedDetail
                _detailLoadingPreview.value = null
                _isLoadingDetail.value = false
                if (detectedIsSeries && finalDetail.episodes.isNotEmpty()) {
                    syncSeriesEpisodeBaselineOnDetailOpened(
                        detailUrl = contentItem.detailUrl,
                        episodes = finalDetail.episodes
                    )
                }

                startDetailBackgroundPreScan(
                    detail = finalResolvedDetail,
                    detailUrl = contentItem.detailUrl
                )
            }.onFailure { err ->
                if (err is CancellationException || !isActive || currentContentDetailUrl != contentItem.detailUrl) {
                    return@onFailure
                }
                if (err.message?.startsWith("CLOUDFLARE_REQUIRED:") == true) {
                    _detailLoadingPreview.value = null
                    _isLoadingDetail.value = false
                    val cfUrl = err.message?.substringAfter("CLOUDFLARE_REQUIRED:")
                    if (!requestCloudflareDialog(cfUrl) { openContentDetail(contentItem) }) {
                        _streamExtractError.value = "Site güvenlik doğrulaması otomatik geçilemedi."
                    }
                } else {
                    _streamExtractError.value = "Detaylar çekilemedi: ${err.localizedMessage}"
                    _detailLoadingPreview.value = null
                    _isLoadingDetail.value = false
                }
            }
        }
    }

    private suspend fun fetchOmdbImdbRating(imdbId: String?): String? {
        val cleanId = imdbId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return omdbClient.getImdbRating(cleanId)
    }

    private suspend fun fetchMovieCollection(movie: TmdbMovieDetail): ContentCollection? {
        val colRef = movie.belongsToCollection?.takeIf { it.id > 0 } ?: return null
        val colDetail = runCatching {
            tmdbClient.getCollectionDetails(colRef.id).getOrNull()
        }.getOrNull()
        val parts = colDetail?.parts.orEmpty().map { it.toContentItem() }
        if (parts.size < 2) return null
        return ContentCollection(
            id = colDetail?.id ?: colRef.id,
            name = colDetail?.name?.takeIf { it.isNotBlank() } ?: colRef.name.orEmpty(),
            posterUrl = colDetail?.fullPosterUrl?.ifBlank { colRef.fullPosterUrl } ?: colRef.fullPosterUrl,
            backdropUrl = colDetail?.fullBackdropUrl?.ifBlank { colRef.fullBackdropUrl } ?: colRef.fullBackdropUrl,
            currentMovieTmdbId = movie.id,
            items = parts
        )
    }

    suspend fun loadActorFilmography(actor: CastMember): Result<List<ContentItem>> {
        return tmdbClient.getActorFilmography(
            personId = actor.personId,
            actorName = actor.name
        )
    }

    fun dismissContentDetail() {
        activeDetailJob?.cancel()
        activeDetailJob = null
        currentContentDetailUrl = ""
        _selectedContentDetail.value = null
        _selectedContentDetailUrl.value = ""
        _detailLoadingPreview.value = null
        currentSelectedContentItem = null
        _isLoadingDetail.value = false
        cancelPreExtraction()
        cancelDetailSourcePreScan(clearState = true)
        cancelExtraction()
    }

    private fun startDetailBackgroundPreScan(
        detail: ContentDetail,
        detailUrl: String
    ) {
        val isSeries = detail.isSeries || detail.episodes.size > 1
        val contentKey = WatchProgressHelper.extractContentKey(detailUrl, detailUrl)
        val targetEpisode = if (isSeries) {
            resolveNextTargetEpisode(
                seriesId = contentKey,
                episodes = detail.episodes,
                watchHistory = _watchProgressByEpisodeKey.value
            )
        } else {
            detail.episodes.firstOrNull() ?: Episode(
                title = detail.title,
                url = detailUrl,
                duration = detail.duration,
                airDate = detail.year,
                thumbnailUrl = detail.posterUrl
            )
        }

        val targetUrl = targetEpisode?.url?.takeIf { it.isNotBlank() } ?: detailUrl
        val episodeKey = WatchProgressHelper.normalizeEpisodeKey(targetUrl)
        val scanCacheKey = PlaybackSourceScanCoordinator.buildDetailScanCacheKey(contentKey, episodeKey)
        val targetEpisodeLabel = formatTargetEpisodeLabel(targetEpisode, isSeries)
        val preferredAudio = _playbackSettings.value.preferredAudioLanguage

        val cached = sourceScanCoordinator.getCachedDetailScan(scanCacheKey)
        if (cached != null && !cached.isScanning) {
            val resorted = PlaybackSourceScanCoordinator.sortDetailSources(cached.sources, preferredAudio)
            _detailSourceScanState.value = cached.copy(
                contentTitle = detail.title,
                targetEpisodeLabel = targetEpisodeLabel,
                targetEpisode = targetEpisode,
                sources = resorted
            )
            return
        }
        if (sourceScanCoordinator.isDetailScanRunning && sourceScanCoordinator.activeDetailCacheKey == scanCacheKey) {
            return
        }

        val enabledProviders = repository.getManagedSiteProviders(_providers.value)
            .filter { prov ->
                val resolvedUrl = repository.resolveProviderUrl(prov)
                prov.isEnabled &&
                    !SiteDomainHelper.isDirectPlaylistUrl(resolvedUrl) &&
                    (isSeries || !prov.name.equals("Dizibox", ignoreCase = true))
            }
            .distinctBy { repository.resolveProviderUrl(it).lowercase(Locale.ROOT).ifBlank { it.name.lowercase(Locale.ROOT) } }
            .sortedByDescending { prov ->
                when {
                    prov.name.contains("hdfilmcehennemi", ignoreCase = true) -> 5
                    isSeries && prov.name.equals("Dizibox", ignoreCase = true) -> 4
                    prov.isCustom -> 3
                    repository.isInatBoxProvider(prov) -> 2
                    repository.hasDomainOverride(prov) -> 1
                    else -> 0
                }
            }

        val searchTitle = detail.title.trim()
        val originalTitle = detail.originalTitle.trim()
        val year = detail.year.trim()
        val parsedSe = targetEpisode?.let { parseEpisodeSeasonAndNumber(it) }
        val episodeCode = if (isSeries) {
            targetEpisode?.episodeCode?.trim()?.takeIf { it.isNotBlank() }
                ?: parsedSe?.let { (s, e) -> "S$s B$e" }
                ?: "S1 B1"
        } else {
            ""
        }
        val tmdbMatchKey = if (detailUrl.startsWith("tmdb://", ignoreCase = true)) {
            val idStr = detailUrl.substringAfter("tmdb://").substringAfter("/").substringBefore("?")
            if (idStr.isNotBlank()) "${if (isSeries) "tv" else "movie"}:$idStr" else ""
        } else {
            ""
        }
        val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
        val directTargetHost = if (targetUrl.startsWith("http", ignoreCase = true)) {
            StreamPlaybackUtils.extractHost(targetUrl)
        } else {
            ""
        }

        sourceScanCoordinator.startDetailPreScan(
            scope = viewModelScope,
            dispatcher = Dispatchers.IO,
            cacheKey = scanCacheKey,
            contentTitle = detail.title,
            targetEpisodeLabel = targetEpisodeLabel,
            targetEpisode = targetEpisode,
            providers = enabledProviders,
            preferredAudioLanguage = preferredAudio,
            initialDelayMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_PRE_SCAN_INITIAL_DELAY_MS,
            perSiteTimeoutMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_PRE_SCAN_SITE_TIMEOUT_MS,
            m3u8ProbeTimeoutMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_PRE_SCAN_M3U8_TIMEOUT_MS,
            totalTimeoutMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_PRE_SCAN_TOTAL_TIMEOUT_MS,
            stateEmitMinIntervalMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_STATE_EMIT_INTERVAL_MS,
            findMatch = { provider ->
                val providerResolvedUrl = repository.resolveProviderUrl(provider)
                val providerHost = StreamPlaybackUtils.extractHost(providerResolvedUrl)
                if (targetUrl.startsWith("http", ignoreCase = true) &&
                    directTargetHost.isNotBlank() &&
                    providerHost.isNotBlank() &&
                    directTargetHost.equals(providerHost, ignoreCase = true)
                ) {
                    ProviderPlaybackOption(provider.name, targetUrl)
                } else if (tmdbMatchKey.isNotBlank() &&
                    !provider.isCustom &&
                    (provider.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                        providerResolvedUrl.contains("hdfilmcehennemi", ignoreCase = true))
                ) {
                    val (hdUrl, _) = getOrStartHdFilmMatch(
                        cacheKey = tmdbMatchKey,
                        title = searchTitle,
                        originalTitle = originalTitle,
                        year = year,
                        expectSeries = isSeries,
                        allowWebViewSniffing = false
                    )
                    if (hdUrl.isNullOrBlank()) {
                        null
                    } else if (!isSeries) {
                        ProviderPlaybackOption(provider.name, hdUrl)
                    } else {
                        val (epUrl, _) = resolveTvEpisodeFromSeries(
                            seriesUrl = hdUrl,
                            episodeCode = episodeCode,
                            allowWebViewSniffing = false
                        )
                        epUrl?.takeIf { it.isNotBlank() }?.let { ProviderPlaybackOption(provider.name, it) }
                    }
                } else if (isSeries && tmdbMatchKey.isNotBlank() &&
                    !provider.isCustom &&
                    provider.name.equals("Dizibox", ignoreCase = true)
                ) {
                    val (dbxUrl, _) = getOrStartDiziboxMatch(
                        cacheKey = tmdbMatchKey,
                        title = searchTitle,
                        originalTitle = originalTitle,
                        year = year,
                        allowWebViewSniffing = false
                    )
                    if (dbxUrl.isNullOrBlank()) {
                        null
                    } else {
                        val (epUrl, _) = resolveTvEpisodeFromSeries(
                            seriesUrl = dbxUrl,
                            episodeCode = episodeCode,
                            allowWebViewSniffing = false
                        )
                        epUrl?.takeIf { it.isNotBlank() }?.let { ProviderPlaybackOption(provider.name, it) }
                    }
                } else {
                    val providerQueries = if (repository.isInatBoxProvider(provider)) queries else queries.take(2)
                    val (matchedOpt, _) = findMatchForProvider(
                        provider = provider,
                        queries = providerQueries,
                        searchTitle = searchTitle,
                        originalTitle = originalTitle,
                        year = year,
                        isTv = isSeries,
                        episodeCode = episodeCode,
                        allowWebViewSniffing = false
                    )
                    matchedOpt
                }
            },
            extractStream = { _, matchedOpt ->
                val pageUrl = matchedOpt.pageUrl
                val cachedMedia = preExtractedStreamCache[pageUrl]
                    ?.takeIf { (System.currentTimeMillis() - it.first) < PRE_EXTRACT_CACHE_TTL_MS }
                    ?.second
                if (cachedMedia != null) {
                    Result.success(cachedMedia)
                } else {
                    val extracted = repository.extractEpisodeStream(
                        episodeUrl = pageUrl,
                        allowWebViewSniffing = false
                    )
                    extracted.onSuccess { media ->
                        putPreExtractedStreamCache(pageUrl, media)
                    }
                    extracted
                }
            },
            probeM3u8ResolutionHeight = { media ->
                val (w, h) = repository.probeStreamMaxResolution(
                    mediaItem = media,
                    timeoutSeconds = 2L,
                    timeoutMs = PlaybackSourceScanCoordinator.DEFAULT_DETAIL_PRE_SCAN_M3U8_TIMEOUT_MS
                )
                PlaybackSourceScanCoordinator.normalizeResolutionHeight(w, h)
            },
            onStateUpdated = { newState ->
                if (_detailSourceScanState.value.cacheKey.isBlank() ||
                    _detailSourceScanState.value.cacheKey == scanCacheKey ||
                    activePlayerScanCacheKey == scanCacheKey
                ) {
                    _detailSourceScanState.value = newState
                }
            },
            onSourceFound = { verifiedSource ->
                if (activePlayerScanCacheKey == scanCacheKey &&
                    activePlayerExpectedTitle.isNotBlank() &&
                    _playingMedia.value != null
                ) {
                    attachUnifiedSourceOption(
                        option = verifiedSource.sourceOption,
                        expectedTitle = activePlayerExpectedTitle,
                        currentProviderFallback = resolveActiveProviderName(_playingMedia.value)
                    )
                }
            }
        )
    }

    fun playSelectedDetailSource(source: VerifiedDetailSource) {
        val detail = _selectedContentDetail.value
        val scanState = _detailSourceScanState.value
        val isSeries = detail?.isSeries == true || (detail?.episodes?.size ?: 0) > 1
        val detailUrl = currentContentDetailUrl.ifBlank { _selectedContentDetailUrl.value }
        val targetEpisode = scanState.targetEpisode
            ?: detail?.let {
                if (isSeries) {
                    resolveNextTargetEpisode(
                        seriesId = WatchProgressHelper.extractContentKey(detailUrl, detailUrl),
                        episodes = it.episodes,
                        watchHistory = _watchProgressByEpisodeKey.value
                    )
                } else {
                    it.episodes.firstOrNull()
                }
            }
            ?: Episode(
                title = detail?.title.orEmpty().ifBlank { source.mediaItem.title },
                url = source.pageUrl
            )

        activePlayJob?.cancel()
        activePlayJob = null
        cancelDetailSourcePreScan(clearState = false)
        cancelPreExtraction()
        returnDetailOnPlayerDismiss = null
        continueWatchingDetailPreloadJob?.cancel()
        continueWatchingDetailPreloadJob = null
        resetBackgroundQualityUpgradeState(cancelEnrichment = true)
        resetPlaybackRecoverySession()

        synchronized(qualityUpgradeLock) {
            activePlaybackManualSource = true
            activePlaybackManualQuality = false
        }

        val overrideTitle = detail?.title.orEmpty()
        val baseTitle = overrideTitle.ifBlank {
            targetEpisode.title.takeUnless { it.equals("OYNAT", ignoreCase = true) } ?: "Video"
        }
        val displayTitle = if (overrideTitle.isNotBlank()) {
            if (targetEpisode.title.equals("OYNAT", ignoreCase = true) ||
                targetEpisode.title.equals(overrideTitle, ignoreCase = true) ||
                targetEpisode.title.isBlank()
            ) {
                overrideTitle
            } else {
                "$overrideTitle - ${targetEpisode.title}"
            }
        } else {
            baseTitle
        }

        val episodeKey = WatchProgressHelper.normalizeEpisodeKey(targetEpisode.url)
        val contentKey = WatchProgressHelper.extractContentKey(targetEpisode.url, detailUrl)
        val savedProgress = repository.getWatchProgressForEpisode(targetEpisode.url)
        pendingResumePositionMs = if (savedProgress?.isResumable == true) savedProgress.positionMs else 0L
        activePlaybackOriginalTitle = detail?.originalTitle.orEmpty()
        activeWatchProgressMeta = WatchProgress(
            episodeKey = episodeKey,
            contentKey = contentKey,
            title = baseTitle,
            episodeTitle = if (isSeries) targetEpisode.title else "",
            episodeCode = targetEpisode.episodeCode,
            episodeUrl = targetEpisode.url,
            contentDetailUrl = detailUrl.ifBlank { targetEpisode.url },
            posterUrl = detail?.posterUrl.orEmpty().ifBlank { targetEpisode.thumbnailUrl },
            backdropUrl = detail?.backdropUrl.orEmpty().ifBlank { detail?.posterUrl.orEmpty() },
            category = detail?.category.orEmpty(),
            year = detail?.year.orEmpty(),
            isSeries = isSeries,
            positionMs = pendingResumePositionMs,
            durationMs = savedProgress?.durationMs ?: 0L
        )

        val scanCacheKey = scanState.cacheKey.ifBlank {
            PlaybackSourceScanCoordinator.buildDetailScanCacheKey(contentKey, episodeKey)
        }
        activePlayerScanCacheKey = scanCacheKey
        activePlayerExpectedTitle = displayTitle

        val allSources = scanState.sources.ifEmpty {
            sourceScanCoordinator.getCachedDetailScan(scanCacheKey)?.sources.orEmpty()
        }.let { list ->
            if (list.any { it.id == source.id }) list else listOf(source) + list
        }

        val selectionResult = PlaybackSourceScanCoordinator.buildManualSelectionPlaybackMedia(
            selected = source,
            allSources = allSources,
            displayTitle = displayTitle,
            resumePositionMs = pendingResumePositionMs
        )

        PlayerNetworkPool.prewarmUrl(selectionResult.mediaItem.streamUrl)
        _activeLiveTvChannelId.value = null
        _streamExtractError.value = null
        _playingWebPage.value = null
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _currentPlayingEpisodeTitle.value = displayTitle
        _currentPlayingEpisodeUrl.value = targetEpisode.url
        _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
        if (selectionResult.providerName.isNotBlank()) {
            updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = selectionResult.providerName) }
        }
        _playingMedia.value = selectionResult.mediaItem
    }

    private fun putPreExtractedStreamCache(pageUrl: String, media: MediaItem) {
        val now = System.currentTimeMillis()
        if (preExtractedStreamCache.size >= 30 && !preExtractedStreamCache.containsKey(pageUrl)) {
            val expired = preExtractedStreamCache.entries
                .filter { (now - it.value.first) >= PRE_EXTRACT_CACHE_TTL_MS }
                .map { it.key }
            expired.forEach { preExtractedStreamCache.remove(it) }
            if (preExtractedStreamCache.size >= 30) {
                val oldestKey = preExtractedStreamCache.entries.minByOrNull { it.value.first }?.key
                if (oldestKey != null) preExtractedStreamCache.remove(oldestKey)
            }
        }
        preExtractedStreamCache[pageUrl] = now to media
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
        activePreExtractDeferred = viewModelScope.async(Dispatchers.IO) {
            val result = repository.extractEpisodeStream(pageUrl, allowWebViewSniffing = false)
            result.onSuccess { media ->
                PlayerNetworkPool.prewarmUrl(media.streamUrl)
                putPreExtractedStreamCache(pageUrl, media)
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
        viewModelScope.launch(Dispatchers.IO) {
            getOrFetchSeriesDetail(seriesUrl, allowWebViewSniffing = false)
        }
    }

    private suspend fun getOrFetchSeriesDetail(
        seriesUrl: String,
        allowWebViewSniffing: Boolean = true
    ): Result<ContentDetail> {
        tmdbHdFilmSeriesDetailCache[seriesUrl]?.let { return Result.success(it) }
        val inFlightKey = "$seriesUrl|$allowWebViewSniffing"
        val deferred = inFlightSeriesDetails.computeIfAbsent(inFlightKey) {
            viewModelScope.async(Dispatchers.IO) {
                val res = repository.fetchContentDetail(seriesUrl, allowWebViewSniffing = allowWebViewSniffing)
                res.onSuccess { detail ->
                    if (tmdbHdFilmSeriesDetailCache.size >= 40 && !tmdbHdFilmSeriesDetailCache.containsKey(seriesUrl)) {
                        val firstKey = tmdbHdFilmSeriesDetailCache.keys.firstOrNull()
                        if (firstKey != null) tmdbHdFilmSeriesDetailCache.remove(firstKey)
                    }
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
            inFlightSeriesDetails.remove(inFlightKey, deferred)
        }
    }

    private suspend fun getOrStartHdFilmMatch(
        cacheKey: String,
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean,
        allowWebViewSniffing: Boolean = true
    ): Pair<String?, String?> {
        tmdbHdFilmMatchCache[cacheKey]?.let { return it to null }
        val inFlightKey = "$cacheKey|$allowWebViewSniffing"
        val deferred = inFlightHdFilmMatches.computeIfAbsent(inFlightKey) {
            viewModelScope.async(Dispatchers.IO) {
                val match = findHdFilmCehennemiMatch(
                    title = title,
                    originalTitle = originalTitle,
                    year = year,
                    expectSeries = expectSeries,
                    allowWebViewSniffing = allowWebViewSniffing
                )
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
            inFlightHdFilmMatches.remove(inFlightKey, deferred)
        }
    }

    private suspend fun findHdFilmCehennemiMatch(
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean,
        allowWebViewSniffing: Boolean = true
    ): Pair<String?, String?> {
        val hdFilmProvider = repository.getHdFilmCehennemiProvider()
        if (!hdFilmProvider.isEnabled) return null to null

        val queries = ProviderContentMatcher.buildSearchQueries(title, originalTitle)
        if (queries.isEmpty()) return null to null
        val collected = mutableListOf<ContentItem>()
        var cloudflareUrl: String? = null

        val initialBatch = queries.take(2)
        val initialResults = coroutineScope {
            initialBatch.map { q ->
                async(Dispatchers.IO) {
                    repository.searchProvider(hdFilmProvider, q, allowWebViewSniffing = allowWebViewSniffing)
                }
            }.awaitAll()
        }
        for (searchRes in initialResults) {
            val cf = searchRes.exceptionOrNull()?.message
                ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                ?.substringAfter("CLOUDFLARE_REQUIRED:")
            if (cloudflareUrl == null && !cf.isNullOrBlank()) {
                cloudflareUrl = cf
            }
            collected.addAll(searchRes.getOrNull().orEmpty())
        }
        ProviderContentMatcher.findBestMatch(
            candidates = collected.distinctBy { it.detailUrl },
            title = title,
            originalTitle = originalTitle,
            year = year,
            expectSeries = expectSeries
        )?.let { return it.detailUrl to null }

        for (query in queries.drop(initialBatch.size)) {
            val searchRes = repository.searchProvider(hdFilmProvider, query, allowWebViewSniffing = allowWebViewSniffing)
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
        year: String,
        allowWebViewSniffing: Boolean = true
    ): Pair<String?, String?> {
        tmdbDiziboxMatchCache[cacheKey]?.let { return it to null }
        val inFlightKey = "$cacheKey|$allowWebViewSniffing"
        val deferred = inFlightDiziboxMatches.computeIfAbsent(inFlightKey) {
            viewModelScope.async(Dispatchers.IO) {
                val match = findDiziboxMatch(
                    title = title,
                    originalTitle = originalTitle,
                    year = year,
                    allowWebViewSniffing = allowWebViewSniffing
                )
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
            inFlightDiziboxMatches.remove(inFlightKey, deferred)
        }
    }

    private suspend fun findDiziboxMatch(
        title: String,
        originalTitle: String,
        year: String,
        allowWebViewSniffing: Boolean = true
    ): Pair<String?, String?> {
        val diziboxProvider = repository.getDiziboxProvider()
        if (!diziboxProvider.isEnabled) return null to null

        val queries = ProviderContentMatcher.buildSearchQueries(title, originalTitle)
        if (queries.isEmpty()) return null to null
        val collected = mutableListOf<ContentItem>()
        var cloudflareUrl: String? = null

        val initialBatch = queries.take(2)
        val initialResults = coroutineScope {
            initialBatch.map { q ->
                async(Dispatchers.IO) {
                    repository.searchProvider(diziboxProvider, q, allowWebViewSniffing = allowWebViewSniffing)
                }
            }.awaitAll()
        }
        for (searchRes in initialResults) {
            val cf = searchRes.exceptionOrNull()?.message
                ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                ?.substringAfter("CLOUDFLARE_REQUIRED:")
            if (cloudflareUrl == null && !cf.isNullOrBlank()) {
                cloudflareUrl = cf
            }
            collected.addAll(searchRes.getOrNull().orEmpty())
        }
        ProviderContentMatcher.findBestMatch(
            candidates = collected.distinctBy { it.detailUrl },
            title = title,
            originalTitle = originalTitle,
            year = year,
            expectSeries = true
        )?.let { return it.detailUrl to null }

        for (query in queries.drop(initialBatch.size)) {
            val searchRes = repository.searchProvider(diziboxProvider, query, allowWebViewSniffing = allowWebViewSniffing)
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
        episodeCode: String,
        isCustomProvider: Boolean = false,
        allowWebViewSniffing: Boolean = true
    ): Pair<String?, String?> {
        val detailRes = getOrFetchSeriesDetail(seriesUrl, allowWebViewSniffing = allowWebViewSniffing)
        val detailCf = detailRes.exceptionOrNull()?.message
            ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
            ?.substringAfter("CLOUDFLARE_REQUIRED:")
        if (!detailCf.isNullOrBlank()) {
            return null to detailCf
        }
        val episodes = detailRes.getOrNull()?.episodes.orEmpty()
        val normalizedTarget = episodeCode.replace(" ", "")
        val exactMatch = episodes.firstOrNull {
            it.episodeCode.replace(" ", "").equals(normalizedTarget, ignoreCase = true)
        }
        if (exactMatch != null) {
            return exactMatch.url to null
        }

        val parsedTarget = Regex("""(?i)S(\d+)\s*B(\d+)""").find(episodeCode)
        val targetSeason = parsedTarget?.groupValues?.getOrNull(1)?.toIntOrNull()
        val targetEpisode = parsedTarget?.groupValues?.getOrNull(2)?.toIntOrNull()

        if (targetSeason == 1 && targetEpisode != null) {
            val epRegex = Regex("""(?i)(?:^|[^0-9])0*$targetEpisode\s*[.\-_/\s]+\s*(?:bölüm|bolum|episode|ep)\b|(?:bölüm|bolum|episode|ep)[\s.\-_/]+0*$targetEpisode\b""")
            val otherSeasonRegex = Regex("""(?i)(?:^|[^0-9])([2-9]|[1-4]\d)\s*[.\-_/\s]+\s*sezon\b|(?:sezon|season)[\s.\-_/]+([2-9]|[1-4]\d)\b""")
            val fallbackMatch = episodes.firstOrNull { ep ->
                val sample = "${ep.title} ${ep.url}"
                epRegex.containsMatchIn(sample) && !otherSeasonRegex.containsMatchIn(sample)
            }
            if (fallbackMatch != null) {
                return fallbackMatch.url to null
            }
        }

        if (isCustomProvider && targetSeason != null && targetEpisode != null) {
            val probedUrl = repository.probeCustomSiteEpisodeUrl(
                seriesUrl = seriesUrl,
                season = targetSeason,
                episode = targetEpisode,
                allowWebViewSniffing = allowWebViewSniffing
            )
            if (!probedUrl.isNullOrBlank()) {
                return probedUrl to null
            }
        }

        return null to null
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

    private fun cancelBackground1080pScanAndClearPending() {
        background1080pScanJob?.cancel()
        background1080pScanJob = null
        _pendingQualityUpgrade.value = null
    }

    private fun resetBackgroundQualityUpgradeState(cancelEnrichment: Boolean = true) {
        if (cancelEnrichment) {
            backgroundEnrichmentJob?.cancel()
            backgroundEnrichmentJob = null
            background1080pScanJob?.cancel()
            background1080pScanJob = null
        }
        synchronized(qualityUpgradeLock) {
            activePlaybackVideoWidth = 0
            activePlaybackVideoHeight = 0
            activePlaybackMaxTrackTier = 0
            activePlaybackManualQuality = false
            activePlaybackManualSource = false
            activePlaybackPositionMs = 0L
            activePlaybackDurationMs = 0L
            activePlaybackAudioLabel = ""
            highestQueuedUpgradeTier = 0
            rolledBackUpgradeUrls.clear()
        }
        _pendingQualityUpgrade.value = null
    }

    private fun resolveActiveProviderName(media: MediaItem?): String {
        if (media == null) return ""
        val activeOptProvider = media.activeSourceId?.let { activeId ->
            media.sourceOptions.firstOrNull { it.id == activeId }?.providerName?.trim()
        }.orEmpty()
        if (activeOptProvider.isNotBlank()) return activeOptProvider
        val categoryHead = media.category.substringBefore(" • ").trim()
        if (categoryHead.isNotBlank() && !categoryHead.equals("Video", ignoreCase = true)) {
            return categoryHead
        }
        return media.sourcePageUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
            ?.let { SiteDomainHelper.deriveSiteName(it) }
            .orEmpty()
    }

    private fun isBackground1080pScanEligibleLocked(): Boolean {
        return PlayerPlaybackHelper.shouldStartBackground1080pScan(
            preference = _playbackSettings.value.videoQuality,
            activeWidth = activePlaybackVideoWidth,
            activeHeight = activePlaybackVideoHeight,
            maxAvailableTrackTier = activePlaybackMaxTrackTier,
            isManualQualityOverride = activePlaybackManualQuality,
            isManualSourceSelection = activePlaybackManualSource
        )
    }

    /**
     * Fire TV Stick dostu arka plan kaynak keşfi + tek sıralı (sequential) 1080p taraması:
     * - Ağır paralel WebView açmaz; yalnızca hafif HTTP/API çıkarıcılarını tek sıralı çalıştırır.
     * - En fazla 20 saniyelik zaman aşımı penceresinde çalışır.
     * - 1080p taraması yalnızca 4 ön koşulun tamamı sağlanıyorsa devreye girer:
     *   (1) aktif kalite < 1080p, (2) AUTO veya HIGHEST, (3) manuel override/kaynak yok,
     *   (4) mevcut akışta zaten 1080p track yok.
     */
    private fun launchCustomSiteUnifiedSources(
        searchTitle: String,
        originalTitle: String,
        year: String,
        isTv: Boolean,
        episodeCode: String,
        expectedTitle: String,
        currentProviderFallback: String,
        excludeProviders: Set<String> = emptySet()
    ) {
        val excludedLower = buildSet {
            add(currentProviderFallback.lowercase())
            excludeProviders.forEach { add(it.lowercase()) }
        }
        val secondarySites = repository.getManagedSiteProviders(_providers.value)
            .filter { prov ->
                val resolved = repository.resolveProviderUrl(prov)
                val isPlaylist = SiteDomainHelper.isDirectPlaylistUrl(resolved)
                val isExcluded = prov.name.lowercase() in excludedLower ||
                    (excludedLower.any { it.contains("hdfilmcehennemi") } &&
                        (prov.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                            resolved.contains("hdfilmcehennemi", ignoreCase = true))) ||
                    (excludedLower.any { it == "dizibox" } &&
                        !repository.isInatBoxProvider(prov) &&
                        !resolved.contains("ddizibox", ignoreCase = true) &&
                        (prov.name.equals("Dizibox", ignoreCase = true) ||
                            (resolved.contains("dizibox", ignoreCase = true) && !resolved.contains("diziboxen", ignoreCase = true))))
                prov.isEnabled && !isPlaylist && !isExcluded && (isTv || !prov.name.equals("Dizibox", ignoreCase = true))
            }
            .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }
            .sortedByDescending { prov ->
                when {
                    prov.isCustom -> 3
                    repository.isInatBoxProvider(prov) -> 2
                    repository.hasDomainOverride(prov) -> 1
                    else -> 0
                }
            }
            .take(6)

        val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
        backgroundEnrichmentJob?.cancel()
        background1080pScanJob?.cancel()
        background1080pScanJob = viewModelScope.launch {
            withTimeoutOrNull(20_000L) {
                // 1) Aktif oynatıcının gerçek video boyutunu ve track listesini bildirmesini kısa süre bekle
                val readyForScan = waitForActivePlaybackQualityBeforeScan(expectedTitle)
                if (!readyForScan) return@withTimeoutOrNull

                // 2) Önce aynı içerikte halihazırda mevcut alternatif kaynak seçeneklerini (varsa) hafif HTTP ile tara
                val initialPlaying = _playingMedia.value ?: return@withTimeoutOrNull
                if (initialPlaying.title != expectedTitle) return@withTimeoutOrNull
                val existingAltOptions = initialPlaying.sourceOptions
                    .filter { it.id != initialPlaying.activeSourceId }
                    .take(2)
                for (existingOpt in existingAltOptions) {
                    val stillEligible = synchronized(qualityUpgradeLock) { isBackground1080pScanEligibleLocked() }
                    if (!stillEligible || _pendingQualityUpgrade.value != null) return@withTimeoutOrNull
                    if (probeOptionFor1080pUpgrade(existingOpt, expectedTitle)) {
                        return@withTimeoutOrNull
                    }
                }

                // 3) İkincil siteleri Fire TV Stick'i yormadan tek sıralı (sequential) tara
                for (provider in secondarySites) {
                    val currentPlaying = _playingMedia.value ?: return@withTimeoutOrNull
                    if (currentPlaying.title != expectedTitle) return@withTimeoutOrNull
                    val stillEligible = synchronized(qualityUpgradeLock) { isBackground1080pScanEligibleLocked() }
                    if (!stillEligible || _pendingQualityUpgrade.value != null) return@withTimeoutOrNull

                    try {
                        val isInat = repository.isInatBoxProvider(provider)
                        val (matchedOption, _) = findMatchForProvider(
                            provider = provider,
                            queries = if (isInat) queries else queries.take(1),
                            searchTitle = searchTitle,
                            originalTitle = originalTitle,
                            year = year,
                            isTv = isTv,
                            episodeCode = episodeCode
                        )
                        val targetPageUrl = matchedOption?.pageUrl ?: continue

                        val hostLabel = SiteDomainHelper.extractHostDisplay(targetPageUrl)
                        val labelText = if (isInat) {
                            "InatBox • Yayın"
                        } else {
                            "${provider.name} • $hostLabel"
                        }
                        val sourceOption = StreamSourceOption(
                            id = "site_${provider.name.hashCode()}_${targetPageUrl.hashCode()}",
                            label = labelText,
                            languageLabel = if (isInat) "Dublaj / Altyazı" else provider.name,
                            embedUrl = targetPageUrl,
                            referer = targetPageUrl,
                            providerName = provider.name,
                            isEpisodePage = true
                        )
                        attachUnifiedSourceOption(
                            option = sourceOption,
                            expectedTitle = expectedTitle,
                            currentProviderFallback = currentProviderFallback
                        )
                        if (probeOptionFor1080pUpgrade(sourceOption, expectedTitle)) {
                            return@withTimeoutOrNull
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Non-blocking enrichment: ignore unreachable sites quietly
                    }
                }
            }
        }
        backgroundEnrichmentJob = background1080pScanJob
    }

    /**
     * Önceden toplanmış alternatif kaynak listesi için tek sıralı, 20 sn zaman aşımlı hafif 1080p taraması.
     */
    private fun launchSequential1080pScanForOptions(
        options: List<StreamSourceOption>,
        expectedTitle: String
    ) {
        if (options.isEmpty()) return
        background1080pScanJob?.cancel()
        background1080pScanJob = viewModelScope.launch {
            withTimeoutOrNull(20_000L) {
                val readyForScan = waitForActivePlaybackQualityBeforeScan(expectedTitle)
                if (!readyForScan) return@withTimeoutOrNull
                for (opt in options.take(5)) {
                    val stillEligible = synchronized(qualityUpgradeLock) { isBackground1080pScanEligibleLocked() }
                    if (!stillEligible || _pendingQualityUpgrade.value != null) return@withTimeoutOrNull
                    try {
                        if (probeOptionFor1080pUpgrade(opt, expectedTitle)) {
                            return@withTimeoutOrNull
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            }
        }
        backgroundEnrichmentJob = background1080pScanJob
    }

    private suspend fun waitForActivePlaybackQualityBeforeScan(expectedTitle: String): Boolean {
        val preference = _playbackSettings.value.videoQuality
        if (preference == VideoQualityPreference.LOW) return false

        var waitedMs = 0L
        while (waitedMs < 5_500L) {
            val playing = _playingMedia.value ?: return false
            if (playing.title != expectedTitle) return false
            val state = synchronized(qualityUpgradeLock) {
                when {
                    activePlaybackManualQuality || activePlaybackManualSource -> -1
                    activePlaybackMaxTrackTier >= 1080 -> -1
                    activePlaybackVideoHeight > 0 || activePlaybackVideoWidth > 0 -> 1
                    else -> 0
                }
            }
            if (state == -1) return false
            if (state == 1) break
            kotlinx.coroutines.delay(300L)
            waitedMs += 300L
        }

        return synchronized(qualityUpgradeLock) {
            val playing = _playingMedia.value
            playing != null && playing.title == expectedTitle && isBackground1080pScanEligibleLocked()
        }
    }

    /**
     * Tek bir aday kaynağı WebView açmadan (hafif HTTP/API) çözer, çözünürlük + süre + dil uyumunu
     * doğrular ve güvenli geçiş kuralına göre `SILENT_AUTO_SWITCH` veya `PROMPT_USER` olarak kuyruğa alır.
     * Geçerli bir >= 1080p aday kuyruğa alındıysa `true` döner.
     */
    private suspend fun probeOptionFor1080pUpgrade(
        option: StreamSourceOption,
        expectedTitle: String
    ): Boolean {
        val eligibleBefore = synchronized(qualityUpgradeLock) { isBackground1080pScanEligibleLocked() }
        if (!eligibleBefore) return false

        val playingBeforeExtract = _playingMedia.value ?: return false
        if (playingBeforeExtract.title != expectedTitle || _isSwitchingSource.value) return false

        // Hafif HTTP/API çıkarıcı: Fire TV Stick'te video oynarken ASLA WebView açmaz
        val extracted = repository.extractStreamForSourceOptionLightweight(option, playingBeforeExtract.sourceOptions)
            .getOrNull() ?: return false
        if (extracted.streamUrl.isBlank() || extracted.streamUrl == playingBeforeExtract.streamUrl) return false
        val alreadyRolledBack = synchronized(qualityUpgradeLock) {
            extracted.streamUrl in rolledBackUpgradeUrls
        }
        if (alreadyRolledBack) return false

        val probe = repository.probeStreamQualityAndDuration(extracted, fetchVariantDuration = true)
        val candW = probe.width
        val candH = probe.height
        val candTier = PlayerPlaybackHelper.effectiveQualityTier(candW, candH)
        if (candTier < 1080) return false

        val latestPlaying = _playingMedia.value ?: return false
        if (latestPlaying.title != expectedTitle || _isSwitchingSource.value) return false

        val activeSourceOption = latestPlaying.sourceOptions.firstOrNull { it.id == latestPlaying.activeSourceId }
        val activeAudioLabelSnap = synchronized(qualityUpgradeLock) { activePlaybackAudioLabel }
        val currentAudioKind = PlayerPlaybackHelper.classifyStreamAudioKind(
            activeAudioLabelSnap,
            activeSourceOption?.languageLabel,
            activeSourceOption?.label,
            latestPlaying.category,
            latestPlaying.audioTrackHints.joinToString(" ")
        )
        val candidateActiveOpt = extracted.sourceOptions.firstOrNull { it.id == extracted.activeSourceId }
        val candidateAudioKind = PlayerPlaybackHelper.classifyStreamAudioKind(
            candidateActiveOpt?.languageLabel,
            candidateActiveOpt?.label,
            option.languageLabel,
            option.label,
            extracted.audioTrackHints.joinToString(" ")
        )

        val decision = synchronized(qualityUpgradeLock) {
            val latestNow = _playingMedia.value
            if (latestNow == null || latestNow.title != expectedTitle || _isSwitchingSource.value) {
                QualityUpgradeDecision.REJECT
            } else if (candTier <= highestQueuedUpgradeTier) {
                QualityUpgradeDecision.REJECT
            } else {
                val evaluated = PlayerPlaybackHelper.decideBackground1080pUpgrade(
                    preference = _playbackSettings.value.videoQuality,
                    currentWidth = activePlaybackVideoWidth,
                    currentHeight = activePlaybackVideoHeight,
                    maxAvailableTrackTier = activePlaybackMaxTrackTier,
                    candidateWidth = candW,
                    candidateHeight = candH,
                    isManualQualityOverride = activePlaybackManualQuality,
                    isManualSourceSelection = activePlaybackManualSource,
                    currentPositionMs = activePlaybackPositionMs,
                    currentDurationMs = activePlaybackDurationMs,
                    candidateDurationMs = probe.durationMs,
                    currentAudioKind = currentAudioKind,
                    candidateAudioKind = candidateAudioKind
                )
                if (evaluated != QualityUpgradeDecision.REJECT) {
                    highestQueuedUpgradeTier = candTier
                }
                evaluated
            }
        }
        if (decision == QualityUpgradeDecision.REJECT) return false

        val providerLabel = option.providerName.ifBlank { resolveActiveProviderName(latestPlaying) }
        val mergedSources = (latestPlaying.sourceOptions + extracted.sourceOptions).distinctBy { it.id }
        val mergedSubtitles = (latestPlaying.subtitles + extracted.subtitles).distinctBy { it.url }
        val upgradedMedia = extracted.copy(
            id = latestPlaying.id,
            title = latestPlaying.title,
            category = "$providerLabel • ${option.languageLabel}",
            subtitles = mergedSubtitles,
            sourceOptions = mergedSources,
            activeSourceId = extracted.activeSourceId ?: option.id
        )
        android.util.Log.d(
            "FalconTV",
            "1080p background candidate ready ($decision): ${candW}x$candH (${candTier}p, dur=${probe.durationMs}ms) via $providerLabel"
        )
        _pendingQualityUpgrade.value = PendingQualityUpgrade(
            mediaItem = upgradedMedia,
            providerName = providerLabel,
            candidateTier = candTier,
            decision = decision,
            candidateDurationMs = probe.durationMs
        )
        return true
    }

    private suspend fun findMatchForProvider(
        provider: SiteProvider,
        queries: List<String>,
        searchTitle: String,
        originalTitle: String,
        year: String,
        isTv: Boolean,
        episodeCode: String,
        allowWebViewSniffing: Boolean = true
    ): Pair<ProviderPlaybackOption?, String?> {
        val collected = mutableListOf<ContentItem>()
        var cfUrl: String? = null
        var matched: ContentItem? = null

        for (q in queries.ifEmpty { listOf(searchTitle) }) {
            val searchRes = repository.searchProvider(provider, q, allowWebViewSniffing = allowWebViewSniffing)
            if (cfUrl == null) {
                cfUrl = searchRes.exceptionOrNull()?.message
                    ?.takeIf { it.startsWith("CLOUDFLARE_REQUIRED:") }
                    ?.substringAfter("CLOUDFLARE_REQUIRED:")
            }
            collected.addAll(searchRes.getOrNull().orEmpty())
            matched = ProviderContentMatcher.findBestMatch(
                candidates = collected.distinctBy { it.detailUrl },
                title = searchTitle,
                originalTitle = originalTitle,
                year = year,
                expectSeries = isTv
            )
            if (matched != null) break
        }
        if (matched == null && provider.isCustom) {
            val (directMatched, directCf) = repository.probeCustomSiteDirectMatch(
                provider = provider,
                title = searchTitle,
                originalTitle = originalTitle,
                year = year,
                expectSeries = isTv,
                allowWebViewSniffing = allowWebViewSniffing
            )
            if (directMatched != null) {
                matched = directMatched
            } else if (cfUrl == null && !directCf.isNullOrBlank()) {
                cfUrl = directCf
            }
        }
        val best = matched ?: return null to cfUrl
        if (!isTv) {
            return ProviderPlaybackOption(provider.name, best.detailUrl) to null
        }
        val (epUrl, epCf) = resolveTvEpisodeFromSeries(
            seriesUrl = best.detailUrl,
            episodeCode = episodeCode,
            isCustomProvider = provider.isCustom,
            allowWebViewSniffing = allowWebViewSniffing
        )
        return if (!epUrl.isNullOrBlank()) {
            ProviderPlaybackOption(provider.name, epUrl) to null
        } else {
            null to (epCf ?: cfUrl)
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
            val cfUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
            _isExtractingStream.value = false
            clearPreparingPlayerIfStillLoading()
            if (!requestCloudflareDialog(cfUrl, retryAction)) {
                _playingWebPage.value = null
                _streamExtractError.value = "Kaynak site güvenlik doğrulaması otomatik geçilemedi. Lütfen başka bir kaynak deneyin."
            }
        } else if (allowWebFallback && !msg.startsWith("NO_VIDEO_AVAILABLE:")) {
            _isExtractingStream.value = false
            clearPreparingPlayerIfStillLoading()
            _playingWebPage.value = displayTitle to pageUrl
        } else {
            _isExtractingStream.value = false
            clearPreparingPlayerIfStillLoading()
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
        forceRefresh: Boolean = false,
        retryAction: () -> Unit
    ): Result<MediaItem> {
        _playerLoadingStage.value = PlayerLoadingStage.RESOLVING_STREAM
        if (forceRefresh) {
            preExtractedStreamCache.remove(pageUrl)
            if (activePreExtractUrl == pageUrl) {
                cancelPreExtraction()
            }
        }
        val cached = if (forceRefresh) null else preExtractedStreamCache[pageUrl]
        var loadedFromCache = false
        val result: Result<MediaItem> = when {
            cached != null && (System.currentTimeMillis() - cached.first) < PRE_EXTRACT_CACHE_TTL_MS -> {
                loadedFromCache = true
                android.util.Log.d("FalconTV", "Using pre-extracted stream cache (instant launch): $pageUrl")
                Result.success(cached.second)
            }
            !forceRefresh && activePreExtractUrl == pageUrl && activePreExtractDeferred != null -> {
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
            PlayerNetworkPool.prewarmUrl(media.streamUrl)
            _isExtractingStream.value = false
            _sniffingPageUrl.value = null
            _playingWebPage.value = null
            _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
            if (providerName.isNotBlank()) {
                updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = providerName) }
            }
            val taggedOptions = media.sourceOptions.map { opt ->
                if (opt.providerName.isBlank()) opt.copy(providerName = providerName) else opt
            }
            val resumeMs = pendingResumePositionMs.coerceAtLeast(0L)
            _activeLiveTvChannelId.value = null
            val preservedId = _playingMedia.value?.takeIf { it.streamUrl.isBlank() }?.id
            _playingMedia.value = media.copy(
                id = preservedId ?: media.id,
                title = displayTitle,
                category = providerName,
                sourceOptions = taggedOptions,
                startPositionMs = resumeMs,
                sourcePageUrl = pageUrl,
                isFromCache = loadedFromCache
            )
        }.onFailure { err ->
            StreamPlaybackUtils.logSourceFailure(
                stage = "ProviderExtract",
                sourceLabel = providerName.ifBlank { SiteDomainHelper.deriveSiteName(pageUrl) },
                targetUrl = pageUrl,
                referer = pageUrl,
                error = err
            )
            if (!deferFailureHandling) {
                handleDirectExtractionFailure(err, pageUrl, displayTitle, allowWebFallback, retryAction)
            }
        }
        return result
    }

    fun playEpisode(episode: Episode, startFromBeginning: Boolean = false) {
        returnDetailOnPlayerDismiss = null
        continueWatchingDetailPreloadJob?.cancel()
        continueWatchingDetailPreloadJob = null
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
        resetBackgroundQualityUpgradeState(cancelEnrichment = true)
        resetPlaybackRecoverySession()
        activePlaybackOriginalTitle = overrideOriginalTitle
        activePlayJob = viewModelScope.launch {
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
            _currentPlayingEpisodeUrl.value = episode.url
            startImmediatePlayerLoading(
                title = title,
                posterUrl = overridePosterUrl.ifBlank { episode.thumbnailUrl },
                category = overrideCategory,
                startPositionMs = pendingResumePositionMs
            )
            android.util.Log.d(
                "FalconTV",
                "playEpisode started for: $title, url: ${episode.url}, resumeMs=$pendingResumePositionMs"
            )

            // Instant playback from already-discovered Detail pre-scan cache, and immediately cancel pre-scan Job
            val scanCacheKey = PlaybackSourceScanCoordinator.buildDetailScanCacheKey(contentKey, episodeKey)
            activePlayerScanCacheKey = scanCacheKey
            activePlayerExpectedTitle = title

            val liveScanState = _detailSourceScanState.value.takeIf { it.cacheKey == scanCacheKey }
            val preScannedSources = liveScanState?.sources?.takeIf { it.isNotEmpty() }
                ?: sourceScanCoordinator.getCachedDetailScan(scanCacheKey)?.sources.orEmpty()

            // Cancel detail pre-scan immediately on Play without blocking/waiting
            cancelDetailSourcePreScan(clearState = false)

            if (preScannedSources.isNotEmpty()) {
                val preservedId = _playingMedia.value?.takeIf { it.streamUrl.isBlank() }?.id
                val bestPlayback = PlaybackSourceScanCoordinator.buildAutoBestPlaybackMedia(
                    allSources = preScannedSources,
                    preferredAudioLanguage = _playbackSettings.value.preferredAudioLanguage,
                    videoQualityPreference = _playbackSettings.value.videoQuality,
                    displayTitle = title,
                    resumePositionMs = pendingResumePositionMs,
                    preservedMediaId = preservedId
                )
                if (bestPlayback != null) {
                    PlayerNetworkPool.prewarmUrl(bestPlayback.mediaItem.streamUrl)
                    _isExtractingStream.value = false
                    _sniffingPageUrl.value = null
                    _playingWebPage.value = null
                    _activeLiveTvChannelId.value = null
                    _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
                    if (bestPlayback.providerName.isNotBlank()) {
                        updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = bestPlayback.providerName) }
                    }
                    _playingMedia.value = bestPlayback.mediaItem
                    android.util.Log.d(
                        "FalconTV",
                        "Instant playback from pre-scan cache (${preScannedSources.size} sources, scanning=${sourceScanCoordinator.isDetailScanRunning}): ${bestPlayback.providerName}"
                    )
                    return@launch
                }
            }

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

                val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)
                val allEnabledWebProviders = repository.getManagedSiteProviders(_providers.value)
                    .filter { prov ->
                        val resolvedUrl = repository.resolveProviderUrl(prov)
                        prov.isEnabled && !SiteDomainHelper.isDirectPlaylistUrl(resolvedUrl)
                    }
                    .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }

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

                // 0A. CONTENT / SERIES 1080P SOURCE MEMORY:
                // Aynı dizinin/içeriğin daha önce 1080p verdiği site kaynağını ilk sırada dene ki
                // sıradaki bölümler arka plan taramasına gerek kalmadan doğrudan 1080p başlasın.
                val remembered1080pProvider = repository.getPreferred1080pProviderForContent(contentKey)
                if (!remembered1080pProvider.isNullOrBlank() &&
                    !remembered1080pProvider.contains("hdfilmcehennemi", ignoreCase = true)
                ) {
                    if (isTv && remembered1080pProvider.equals("Dizibox", ignoreCase = true) && diziboxEpisodeDeferred != null) {
                        val (diziboxEpUrl, _) = diziboxEpisodeDeferred.await()
                        if (!diziboxEpUrl.isNullOrBlank()) {
                            val diziboxRes = extractAndPlayDirect(
                                pageUrl = diziboxEpUrl,
                                providerName = "Dizibox",
                                displayTitle = title,
                                deferFailureHandling = true
                            ) { playEpisode(episode) }
                            if (diziboxRes.isSuccess) {
                                android.util.Log.d("FalconTV", "Started directly from remembered 1080p provider: Dizibox ($contentKey)")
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
                            } else {
                                val remErr = diziboxRes.exceptionOrNull()
                                android.util.Log.w("FalconTV", "Hatırlanan 1080p kaynağı Dizibox zaman aşımına uğradı/hatalı, atlanıyor. Hata: ${remErr?.message}")
                                repository.removePreferred1080pProviderForContent(contentKey, "Dizibox")
                            }
                        }
                    } else {
                        val rememberedProvider = allEnabledWebProviders.firstOrNull {
                            it.name.equals(remembered1080pProvider, ignoreCase = true)
                        }
                        if (rememberedProvider != null) {
                            val rememberedTimeoutMs = if (rememberedProvider.isCustom) 18_000L else 12_000L
                            val (rememberedOption, _) = withTimeoutOrNull(rememberedTimeoutMs) {
                                findMatchForProvider(
                                    provider = rememberedProvider,
                                    queries = if (repository.isInatBoxProvider(rememberedProvider)) queries else queries.take(2),
                                    searchTitle = searchTitle,
                                    originalTitle = originalTitle,
                                    year = year,
                                    isTv = isTv,
                                    episodeCode = episodeCode
                                )
                            } ?: (null to null)
                            if (rememberedOption != null) {
                                val remRes = extractAndPlayDirect(
                                    pageUrl = rememberedOption.pageUrl,
                                    providerName = rememberedProvider.name,
                                    displayTitle = title,
                                    deferFailureHandling = true
                                ) { playEpisode(episode) }
                                if (remRes.isSuccess) {
                                    android.util.Log.d(
                                        "FalconTV",
                                        "Started directly from remembered 1080p provider: ${rememberedProvider.name} ($contentKey)"
                                    )
                                    launchCustomSiteUnifiedSources(
                                        searchTitle = searchTitle,
                                        originalTitle = originalTitle,
                                        year = year,
                                        isTv = isTv,
                                        episodeCode = episodeCode,
                                        expectedTitle = title,
                                        currentProviderFallback = rememberedProvider.name
                                    )
                                    return@launch
                                } else {
                                    val remErr = remRes.exceptionOrNull()
                                    android.util.Log.w("FalconTV", "Hatırlanan 1080p kaynağı ${rememberedProvider.name} zaman aşımına uğradı/hatalı, atlanıyor. Hata: ${remErr?.message}")
                                    repository.removePreferred1080pProviderForContent(contentKey, rememberedProvider.name)
                                }
                            }
                        }
                    }
                }

                // 0B. LAST_CONNECTION PREFERENCE: honor whichever enabled provider the user played from last
                val lastUsedProviderName = _playbackSettings.value.lastUsedProviderName
                val useLastConnection = _playbackSettings.value.sourceSelectionMode == SourceSelectionMode.LAST_CONNECTION &&
                    lastUsedProviderName.isNotBlank() &&
                    !lastUsedProviderName.equals(remembered1080pProvider, ignoreCase = true) &&
                    !lastUsedProviderName.contains("hdfilmcehennemi", ignoreCase = true)

                if (useLastConnection) {
                    if (isTv && lastUsedProviderName.equals("Dizibox", ignoreCase = true) && diziboxEpisodeDeferred != null) {
                        val (diziboxEpUrl, _) = diziboxEpisodeDeferred.await()
                        if (!diziboxEpUrl.isNullOrBlank()) {
                            val diziboxRes = extractAndPlayDirect(
                                pageUrl = diziboxEpUrl,
                                providerName = "Dizibox",
                                displayTitle = title,
                                deferFailureHandling = true
                            ) { playEpisode(episode) }
                            if (diziboxRes.isSuccess) {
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
                    } else {
                        val preferredProvider = allEnabledWebProviders.firstOrNull {
                            it.name.equals(lastUsedProviderName, ignoreCase = true)
                        }
                        if (preferredProvider != null) {
                            val preferredTimeoutMs = if (preferredProvider.isCustom) 24_000L else 14_000L
                            val (preferredOption, _) = withTimeoutOrNull(preferredTimeoutMs) {
                                findMatchForProvider(
                                    provider = preferredProvider,
                                    queries = if (repository.isInatBoxProvider(preferredProvider)) queries else queries.take(2),
                                    searchTitle = searchTitle,
                                    originalTitle = originalTitle,
                                    year = year,
                                    isTv = isTv,
                                    episodeCode = episodeCode
                                )
                            } ?: (null to null)
                            if (preferredOption != null) {
                                val prefRes = extractAndPlayDirect(
                                    pageUrl = preferredOption.pageUrl,
                                    providerName = preferredProvider.name,
                                    displayTitle = title,
                                    deferFailureHandling = true
                                ) { playEpisode(episode) }
                                if (prefRes.isSuccess) {
                                    launchCustomSiteUnifiedSources(
                                        searchTitle = searchTitle,
                                        originalTitle = originalTitle,
                                        year = year,
                                        isTv = isTv,
                                        episodeCode = episodeCode,
                                        expectedTitle = title,
                                        currentProviderFallback = preferredProvider.name
                                    )
                                    return@launch
                                }
                            }
                        }
                    }
                }

                var deferredFailure: Pair<Throwable, String>? = null
                var deferredCloudflareUrl: String? = null

                // 1. PRIORITY DIRECT SOURCE: https://www.hdfilmcehennemi.nl/
                // Joins any in-flight background match started when the detail sheet opened.
                val (hdFilmUrl, hdFilmCfUrl) = getOrStartHdFilmMatch(
                    cacheKey = cacheKey,
                    title = searchTitle,
                    originalTitle = originalTitle,
                    year = year,
                    expectSeries = isTv
                )
                if (!hdFilmCfUrl.isNullOrBlank()) {
                    deferredCloudflareUrl = hdFilmCfUrl
                }

                if (!hdFilmUrl.isNullOrBlank()) {
                    if (!isTv) {
                        android.util.Log.d("FalconTV", "Direct TMDb -> HDFilmCehennemi movie playback: $hdFilmUrl")
                        val movieRes = extractAndPlayDirect(
                            pageUrl = hdFilmUrl,
                            providerName = "HdFilmCehennemi",
                            displayTitle = title,
                            deferFailureHandling = true
                        ) { playEpisode(episode) }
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
                            return@launch
                        }
                        movieRes.exceptionOrNull()?.let { err ->
                            val msg = err.message.orEmpty()
                            if (msg.startsWith("CLOUDFLARE_REQUIRED:")) {
                                deferredCloudflareUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                            }
                            deferredFailure = err to hdFilmUrl
                        }
                    } else {
                        val (matchedEpUrl, detailCf) = resolveTvEpisodeFromSeries(hdFilmUrl, episodeCode)
                        if (deferredCloudflareUrl == null && !detailCf.isNullOrBlank()) {
                            deferredCloudflareUrl = detailCf
                        }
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
                                    currentProviderFallback = "HdFilmCehennemi",
                                    excludeProviders = setOf("Dizibox")
                                )
                                return@launch
                            }

                            hdPlayResult.exceptionOrNull()?.let { err ->
                                val msg = err.message.orEmpty()
                                if (msg.startsWith("CLOUDFLARE_REQUIRED:")) {
                                    deferredCloudflareUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                                }
                                deferredFailure = err to matchedEpUrl
                            }

                            // HDFilmCehennemi failed: try Dizibox seamlessly before falling through to other sites
                            val (diziboxEpUrl, dbxCf) = diziboxEpisodeDeferred?.await() ?: (null to null)
                            if (deferredCloudflareUrl == null && !dbxCf.isNullOrBlank()) {
                                deferredCloudflareUrl = dbxCf
                            }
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
                                        currentProviderFallback = "Dizibox",
                                        excludeProviders = setOf("HdFilmCehennemi")
                                    )
                                    return@launch
                                }
                                dbxRes.exceptionOrNull()?.let { err ->
                                    val msg = err.message.orEmpty()
                                    if (msg.startsWith("CLOUDFLARE_REQUIRED:") && deferredCloudflareUrl == null) {
                                        deferredCloudflareUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                                    }
                                }
                            }
                        }
                    }
                }

                // 1B. PARALLEL DIRECT TV SOURCE: https://www.dizibox.live/ (when HdFilmCehennemi had no match)
                if (isTv && diziboxEpisodeDeferred != null && deferredFailure == null) {
                    val (diziboxEpUrl, dbxCf) = diziboxEpisodeDeferred.await()
                    if (deferredCloudflareUrl == null && !dbxCf.isNullOrBlank()) {
                        deferredCloudflareUrl = dbxCf
                    }
                    if (!diziboxEpUrl.isNullOrBlank()) {
                        android.util.Log.d("FalconTV", "Direct TMDb -> Dizibox TV episode playback: $diziboxEpUrl")
                        val dbxRes = extractAndPlayDirect(
                            pageUrl = diziboxEpUrl,
                            providerName = "Dizibox",
                            displayTitle = title,
                            deferFailureHandling = true
                        ) { playEpisode(episode) }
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
                            return@launch
                        }
                        dbxRes.exceptionOrNull()?.let { err ->
                            val msg = err.message.orEmpty()
                            if (msg.startsWith("CLOUDFLARE_REQUIRED:") && deferredCloudflareUrl == null) {
                                deferredCloudflareUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                            }
                            deferredFailure = err to diziboxEpUrl
                        }
                    }
                }

                // 2. SEAMLESS MULTI-PROVIDER FALLBACK:
                // Tier 1 (Priority): User-added custom sites + InatBox + domain-overridden sites run FIRST
                // so custom sites NEVER stall waiting for unrelated built-in anime/Asian drama sites.
                // Tier 2 (Secondary): Remaining built-in sites run only if Tier 1 yields no playable stream.
                val otherProviders = allEnabledWebProviders
                    .filterNot {
                        val resolvedUrl = repository.resolveProviderUrl(it)
                        val isInat = repository.isInatBoxProvider(it)
                        val isCustom = it.isCustom
                        (!isCustom && (it.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                            resolvedUrl.contains("hdfilmcehennemi", ignoreCase = true))) ||
                            (!isInat && !isCustom && !resolvedUrl.contains("ddizibox", ignoreCase = true) &&
                                (it.name.equals("Dizibox", ignoreCase = true) ||
                                    (resolvedUrl.contains("dizibox", ignoreCase = true) &&
                                        !resolvedUrl.contains("diziboxen", ignoreCase = true))))
                    }
                    .sortedByDescending { prov ->
                        when {
                            prov.isCustom -> 3
                            repository.isInatBoxProvider(prov) -> 2
                            repository.hasDomainOverride(prov) -> 1
                            else -> 0
                        }
                    }

                val priorityProviders = otherProviders.filter {
                    it.isCustom || repository.isInatBoxProvider(it) || repository.hasDomainOverride(it)
                }
                val secondaryProviders = otherProviders.filterNot { prov ->
                    priorityProviders.any { it === prov }
                }

                var firstCloudflareUrl = deferredCloudflareUrl

                suspend fun tryProviderBatch(batch: List<SiteProvider>): Boolean {
                    if (batch.isEmpty()) return false
                    // First-winner racing: start playback the instant the fastest provider resolves a match
                    // instead of waiting for slow/offline providers in awaitAll().
                    val resultChannel = Channel<Pair<ProviderPlaybackOption?, String?>>(Channel.UNLIMITED)
                    val producerJobs = batch.map { provider ->
                        viewModelScope.launch {
                            val providerQueries = if (repository.isInatBoxProvider(provider)) queries else queries.take(2)
                            val providerTimeoutMs = if (provider.isCustom) 14_000L else 8_000L
                            val result = try {
                                withTimeoutOrNull(providerTimeoutMs) {
                                    findMatchForProvider(
                                        provider = provider,
                                        queries = providerQueries,
                                        searchTitle = searchTitle,
                                        originalTitle = originalTitle,
                                        year = year,
                                        isTv = isTv,
                                        episodeCode = episodeCode
                                    )
                                } ?: (null to null)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null to null
                            }
                            android.util.Log.d(
                                "FalconTV",
                                "Fallback search [${provider.name}] (custom=${provider.isCustom}): match=${result.first?.pageUrl}"
                            )
                            resultChannel.trySend(result)
                        }
                    }

                    val seenUrls = hashSetOf<String>()
                    val collectedOptions = mutableListOf<ProviderPlaybackOption>()
                    var remaining = producerJobs.size
                    var playedOption: ProviderPlaybackOption? = null

                    try {
                        while (remaining > 0) {
                            val (opt, cfUrl) = resultChannel.receive()
                            remaining--
                            if (firstCloudflareUrl == null && !cfUrl.isNullOrBlank()) {
                                firstCloudflareUrl = cfUrl
                            }
                            if (opt == null || !seenUrls.add(opt.pageUrl)) continue
                            collectedOptions.add(opt)

                            val res = extractAndPlayDirect(
                                pageUrl = opt.pageUrl,
                                providerName = opt.providerName,
                                displayTitle = title,
                                deferFailureHandling = true
                            ) { playEpisode(episode) }
                            if (res.isSuccess) {
                                playedOption = opt
                                break
                            }
                            res.exceptionOrNull()?.let { err ->
                                val msg = err.message.orEmpty()
                                if (msg.startsWith("CLOUDFLARE_REQUIRED:") && firstCloudflareUrl == null) {
                                    firstCloudflareUrl = msg.substringAfter("CLOUDFLARE_REQUIRED:")
                                }
                                if (deferredFailure == null) {
                                    deferredFailure = err to opt.pageUrl
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        producerJobs.forEach { it.cancel() }
                        resultChannel.close()
                        throw e
                    }

                    if (playedOption != null) {
                        val winner = playedOption
                        val collectedAltSourceOptions = mutableListOf<StreamSourceOption>()
                        fun attachAlt(alt: ProviderPlaybackOption): StreamSourceOption? {
                            if (alt.pageUrl == winner.pageUrl) return null
                            val hostLabel = SiteDomainHelper.extractHostDisplay(alt.pageUrl)
                            val altOpt = StreamSourceOption(
                                id = "site_${alt.providerName.hashCode()}_${alt.pageUrl.hashCode()}",
                                label = "${alt.providerName} • $hostLabel",
                                languageLabel = alt.providerName,
                                embedUrl = alt.pageUrl,
                                referer = alt.pageUrl,
                                providerName = alt.providerName,
                                isEpisodePage = true
                            )
                            attachUnifiedSourceOption(
                                option = altOpt,
                                expectedTitle = title,
                                currentProviderFallback = winner.providerName
                            )
                            return altOpt
                        }

                        // Attach any alternate options already collected, and launch ONE sequential 1080p scan
                        collectedOptions.filterNot { it.pageUrl == winner.pageUrl }.forEach { alt ->
                            attachAlt(alt)?.let { collectedAltSourceOptions.add(it) }
                        }
                        if (collectedAltSourceOptions.isNotEmpty()) {
                            launchSequential1080pScanForOptions(collectedAltSourceOptions, title)
                        }
                        if (remaining > 0) {
                            viewModelScope.launch {
                                val lateOptions = mutableListOf<StreamSourceOption>()
                                var left = remaining
                                while (left > 0) {
                                    val (lateOpt, _) = resultChannel.receiveCatching().getOrNull() ?: break
                                    left--
                                    if (lateOpt != null && seenUrls.add(lateOpt.pageUrl)) {
                                        attachAlt(lateOpt)?.let { lateOptions.add(it) }
                                    }
                                }
                                resultChannel.close()
                                if (lateOptions.isNotEmpty() &&
                                    _pendingQualityUpgrade.value == null &&
                                    (background1080pScanJob == null || background1080pScanJob?.isActive != true)
                                ) {
                                    launchSequential1080pScanForOptions(lateOptions, title)
                                }
                            }
                        } else {
                            resultChannel.close()
                        }
                        return true
                    }

                    resultChannel.close()
                    return false
                }

                if (tryProviderBatch(priorityProviders)) return@launch
                if (tryProviderBatch(secondaryProviders)) return@launch

                // Never pop open a visible third-party website (e.g. a site homepage/search page)
                // during automatic background multi-provider search. Keep site searches strictly invisible
                // and surface a clean error if no playable stream was resolved silently.
                if (deferredFailure != null) {
                    val deferredMsg = deferredFailure!!.first.message.orEmpty()
                    if (deferredMsg.startsWith("CLOUDFLARE_REQUIRED:")) {
                        _isExtractingStream.value = false
                        clearPreparingPlayerIfStillLoading()
                        _playingWebPage.value = null
                        _streamExtractError.value = if (isTv) {
                            "Bu bölüm için oynatılabilir kaynak bulunamadı."
                        } else {
                            "Video kaynağı bulunamadı."
                        }
                        return@launch
                    }
                    handleDirectExtractionFailure(
                        deferredFailure!!.first,
                        deferredFailure!!.second,
                        title,
                        false
                    ) { playEpisode(episode) }
                    return@launch
                }

                if (!firstCloudflareUrl.isNullOrBlank()) {
                    android.util.Log.d(
                        "FalconTV",
                        "Suppressing visible CloudflareDialog during background multi-provider search: $firstCloudflareUrl"
                    )
                }

                _isExtractingStream.value = false
                clearPreparingPlayerIfStillLoading()
                _streamExtractError.value = if (isTv) {
                    "Bu bölüm için oynatılabilir kaynak bulunamadı."
                } else {
                    "Video kaynağı bulunamadı."
                }
                return@launch
            }

            val directProviderName = _activeProvider.value?.name
                ?: SiteDomainHelper.deriveSiteName(episode.url).ifBlank { "Video" }
            val directRes = extractAndPlayDirect(
                pageUrl = episode.url,
                providerName = directProviderName,
                displayTitle = title,
                deferFailureHandling = true
            ) { playEpisode(episode) }
            if (directRes.isSuccess) {
                if (baseTitle.isNotBlank() && !baseTitle.equals("Video", ignoreCase = true)) {
                    launchCustomSiteUnifiedSources(
                        searchTitle = baseTitle,
                        originalTitle = overrideOriginalTitle,
                        year = overrideYear,
                        isTv = overrideIsSeries,
                        episodeCode = episode.episodeCode,
                        expectedTitle = title,
                        currentProviderFallback = directProviderName
                    )
                }
                return@launch
            }

            // Primary direct site timed out or failed: automatically try all other enabled site providers
            // sequentially before surfacing an error to the user.
            val directErr = directRes.exceptionOrNull()
            val directErrMsg = directErr?.message.orEmpty()
            val directHost = StreamPlaybackUtils.extractHost(episode.url)
            sessionFailedEmbedUrls.add(episode.url)
            if (directProviderName.isNotBlank()) {
                sessionFailedProviders.add(directProviderName.lowercase(Locale.ROOT))
            }

            if (!directErrMsg.startsWith("NO_VIDEO_AVAILABLE:") &&
                baseTitle.isNotBlank() &&
                !baseTitle.equals("Video", ignoreCase = true)
            ) {
                val (parsedSeason, parsedEpisode) = ExternalSubtitleClient.extractSeasonEpisodeHint(
                    episode.episodeCode,
                    episode.url,
                    episode.title
                )
                val effectiveIsSeries = overrideIsSeries || parsedEpisode != null
                val effectiveEpisodeCode = episode.episodeCode.takeIf { it.isNotBlank() }
                    ?: parsedEpisode?.let { epNum -> "S${parsedSeason ?: 1} B$epNum" }.orEmpty()
                val queries = ProviderContentMatcher.buildSearchQueries(baseTitle, overrideOriginalTitle)

                val fallbackProviders = repository.getManagedSiteProviders(_providers.value)
                    .filter { prov ->
                        val resolvedUrl = repository.resolveProviderUrl(prov)
                        val provHost = StreamPlaybackUtils.extractHost(resolvedUrl)
                        val sameAsFailed = prov.name.equals(directProviderName, ignoreCase = true) ||
                            (directHost != "(none)" && provHost != "(none)" &&
                                (provHost == directHost || provHost.endsWith(".$directHost") || directHost.endsWith(".$provHost")))
                        prov.isEnabled &&
                            !SiteDomainHelper.isDirectPlaylistUrl(resolvedUrl) &&
                            !sameAsFailed &&
                            (effectiveIsSeries || !prov.name.equals("Dizibox", ignoreCase = true))
                    }
                    .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }
                    .sortedByDescending { prov ->
                        when {
                            prov.isCustom -> 4
                            repository.isInatBoxProvider(prov) -> 3
                            prov.name.contains("hdfilmcehennemi", ignoreCase = true) -> 2
                            effectiveIsSeries && prov.name.equals("Dizibox", ignoreCase = true) -> 2
                            repository.hasDomainOverride(prov) -> 1
                            else -> 0
                        }
                    }

                for (provider in fallbackProviders) {
                    val providerQueries = if (repository.isInatBoxProvider(provider)) queries else queries.take(2)
                    val providerTimeoutMs = if (provider.isCustom) 14_000L else 10_000L
                    val (matchedOpt, _) = try {
                        withTimeoutOrNull(providerTimeoutMs) {
                            findMatchForProvider(
                                provider = provider,
                                queries = providerQueries,
                                searchTitle = baseTitle,
                                originalTitle = overrideOriginalTitle,
                                year = overrideYear,
                                isTv = effectiveIsSeries,
                                episodeCode = effectiveEpisodeCode
                            )
                        } ?: (null to null)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        StreamPlaybackUtils.logSourceFailure(
                            stage = "DirectFallbackSearch",
                            sourceLabel = provider.name,
                            targetUrl = repository.resolveProviderUrl(provider),
                            referer = repository.resolveProviderUrl(provider),
                            error = e
                        )
                        null to null
                    }
                    val targetUrl = matchedOpt?.pageUrl ?: continue
                    if (!sessionFailedEmbedUrls.add(targetUrl)) continue

                    val altRes = extractAndPlayDirect(
                        pageUrl = targetUrl,
                        providerName = provider.name,
                        displayTitle = title,
                        deferFailureHandling = true
                    ) { playEpisode(episode) }
                    if (altRes.isSuccess) {
                        launchCustomSiteUnifiedSources(
                            searchTitle = baseTitle,
                            originalTitle = overrideOriginalTitle,
                            year = overrideYear,
                            isTv = effectiveIsSeries,
                            episodeCode = effectiveEpisodeCode,
                            expectedTitle = title,
                            currentProviderFallback = provider.name,
                            excludeProviders = setOf(directProviderName, provider.name)
                        )
                        return@launch
                    }
                }
            }

            handleDirectExtractionFailure(
                directErr ?: Exception("Video akışı çıkarılamadı."),
                episode.url,
                title,
                false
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
            startImmediatePlayerLoading(
                title = episodeTitle,
                category = option.providerName
            )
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
        _playerLoadingStage.value = PlayerLoadingStage.BUFFERING

        val headers = mutableMapOf<String, String>()
        cookieHeader?.let { headers["Cookie"] = it }
        pageUrl?.let { headers["Referer"] = it }

        _playingWebPage.value = null
        _activeLiveTvChannelId.value = null
        val preservedId = _playingMedia.value?.takeIf { it.streamUrl.isBlank() }?.id
        _playingMedia.value = MediaItem(
            id = preservedId ?: java.util.UUID.randomUUID().toString(),
            title = _currentPlayingEpisodeTitle.value.ifBlank { "Video" },
            streamUrl = streamUrl,
            headers = headers,
            referer = pageUrl
        )
    }

    private fun requestCloudflareDialog(url: String?, retryAction: () -> Unit): Boolean {
        val target = url?.trim().orEmpty()
        if (!target.startsWith("http://") && !target.startsWith("https://")) return false
        val host = SiteDomainHelper.extractHostDisplay(target).lowercase(Locale.ROOT)
        val now = System.currentTimeMillis()
        if (host.isNotBlank() && host == lastCloudflareResolvedHost && (now - lastCloudflareResolvedAtMs) < 20_000L) {
            android.util.Log.w("FalconTV", "Skipping repeated CloudflareDialog loop for $host")
            return false
        }
        pendingRetryAction = retryAction
        _cloudflareUrlToResolve.value = target
        return true
    }

    fun onCloudflareResolved(cookie: String, userAgent: String, html: String? = null) {
        val resolvedUrl = _cloudflareUrlToResolve.value
        if (!resolvedUrl.isNullOrBlank()) {
            lastCloudflareResolvedHost = SiteDomainHelper.extractHostDisplay(resolvedUrl).lowercase(Locale.ROOT)
            lastCloudflareResolvedAtMs = System.currentTimeMillis()
        }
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
        _detailLoadingPreview.value = null
        _isLoadingDetail.value = false
        cancelExtraction()
    }

    // --- Filter & Sort Logic (Server-Side TMDB Discover + Pagination) ---
    fun updateMovieFilter(modifier: (FilterSortState) -> FilterSortState) {
        val updated = modifier(_movieFilterState.value)
        if (updated == _movieFilterState.value) return
        _movieFilterState.value = updated
        if (updated.selectedGenres.isNotEmpty() && _selectedMovieGenreId.value != 0) {
            _selectedMovieGenreId.value = 0
        }
        loadMoviesCatalog(forceRefresh = false)
    }

    fun updateSeriesFilter(modifier: (FilterSortState) -> FilterSortState) {
        val updated = modifier(_seriesFilterState.value)
        if (updated == _seriesFilterState.value) return
        _seriesFilterState.value = updated
        if (updated.selectedGenres.isNotEmpty() && _selectedSeriesGenreId.value != 0) {
            _selectedSeriesGenreId.value = 0
        }
        loadSeriesCatalog(forceRefresh = false)
    }

    fun clearMovieFilter() {
        movieGenreJob?.cancel()
        movieLoadMoreJob?.cancel()
        _selectedMovieGenreId.value = 0
        _movieFilterState.value = FilterSortState()
        val defaultKey = buildMovieQueryKey(genreId = 0, filter = FilterSortState())
        val featuredPage1 = _homeFeaturedMovies.value
        if (featuredPage1.isNotEmpty()) {
            val resetState = CachedDiscoverPageState(
                items = featuredPage1,
                currentPage = 1,
                totalPages = homeFeaturedMoviesTotalPages.coerceAtLeast(2)
            )
            movieDiscoverCache[defaultKey] = resetState
            _movieGenreState.value = CatalogUiState.Success(featuredPage1)
            _moviePaginationState.value = CatalogPaginationState(
                currentPage = 1,
                totalPages = resetState.totalPages,
                isLoadingMore = false,
                hasMore = resetState.hasMore
            )
        } else {
            movieDiscoverCache.remove(defaultKey)
            loadMoviesCatalog(forceRefresh = true)
        }
    }

    fun clearSeriesFilter() {
        seriesGenreJob?.cancel()
        seriesLoadMoreJob?.cancel()
        _selectedSeriesGenreId.value = 0
        _seriesFilterState.value = FilterSortState()
        val defaultKey = buildSeriesQueryKey(genreId = 0, filter = FilterSortState())
        val featuredPage1 = _homeFeaturedSeries.value
        if (featuredPage1.isNotEmpty()) {
            val resetState = CachedDiscoverPageState(
                items = featuredPage1,
                currentPage = 1,
                totalPages = homeFeaturedSeriesTotalPages.coerceAtLeast(2)
            )
            seriesDiscoverCache[defaultKey] = resetState
            _seriesGenreState.value = CatalogUiState.Success(featuredPage1)
            _seriesPaginationState.value = CatalogPaginationState(
                currentPage = 1,
                totalPages = resetState.totalPages,
                isLoadingMore = false,
                hasMore = resetState.hasMore
            )
        } else {
            seriesDiscoverCache.remove(defaultKey)
            loadSeriesCatalog(forceRefresh = true)
        }
    }

    fun onPlayerVideoQualityDetected(
        width: Int,
        height: Int,
        maxAvailableTrackTier: Int = 0,
        activeAudioLabel: String = ""
    ) {
        if (height <= 0 && width <= 0 && maxAvailableTrackTier <= 0) return
        val tier = PlayerPlaybackHelper.effectiveQualityTier(width, height)
        val effectiveMaxTier = maxOf(maxAvailableTrackTier, tier)
        var shouldCancelScan = false
        synchronized(qualityUpgradeLock) {
            if (width > 0 || height > 0) {
                activePlaybackVideoWidth = width
                activePlaybackVideoHeight = height
            }
            if (effectiveMaxTier > activePlaybackMaxTrackTier) {
                activePlaybackMaxTrackTier = effectiveMaxTier
            }
            if (activeAudioLabel.isNotBlank()) {
                activePlaybackAudioLabel = activeAudioLabel
            }
            if (tier > highestQueuedUpgradeTier) {
                highestQueuedUpgradeTier = tier
            }
            if (tier >= 1080 || activePlaybackMaxTrackTier >= 1080) {
                shouldCancelScan = true
            }
        }
        if (shouldCancelScan) {
            cancelBackground1080pScanAndClearPending()
        }
        // Gerçek >= 1080p oynatma doğrulandığında dizi/içerik anahtarı için 1080p sağlayıcıyı hafızaya kaydet
        if (tier >= 1080) {
            val contentKey = activeWatchProgressMeta?.contentKey.orEmpty()
            val providerName = resolveActiveProviderName(_playingMedia.value)
            val streamUrl = _playingMedia.value?.streamUrl.orEmpty()
            val isRolledBack = synchronized(qualityUpgradeLock) { streamUrl in rolledBackUpgradeUrls }
            if (contentKey.isNotBlank() && providerName.isNotBlank() && !isRolledBack) {
                repository.recordPreferred1080pProviderForContent(contentKey, providerName)
            }
        }
    }

    fun onPlayerPlaybackTelemetry(
        positionMs: Long,
        durationMs: Long,
        activeAudioLabel: String = ""
    ) {
        synchronized(qualityUpgradeLock) {
            if (positionMs >= 0L) activePlaybackPositionMs = positionMs
            if (durationMs > 0L) activePlaybackDurationMs = durationMs
            if (activeAudioLabel.isNotBlank()) activePlaybackAudioLabel = activeAudioLabel
        }
    }

    fun onPlayerManualQualitySelected(isManual: Boolean) {
        synchronized(qualityUpgradeLock) {
            activePlaybackManualQuality = isManual
        }
        if (isManual) {
            cancelBackground1080pScanAndClearPending()
        }
    }

    fun onSeamlessQualityUpgradeApplied(upgrade: PendingQualityUpgrade) {
        val current = _playingMedia.value
        _pendingQualityUpgrade.value = null
        if (current == null || current.id != upgrade.mediaItem.id) return
        val mergedSources = (current.sourceOptions + upgrade.mediaItem.sourceOptions).distinctBy { it.id }
        val mergedSubs = (current.subtitles + upgrade.mediaItem.subtitles).distinctBy { it.url }
        _playingMedia.value = upgrade.mediaItem.copy(
            id = current.id,
            title = current.title,
            subtitles = mergedSubs,
            sourceOptions = mergedSources
        )
    }

    fun onQualityUpgradePromptDismissed() {
        _pendingQualityUpgrade.value = null
    }

    fun onSeamlessQualityUpgradeFailed(failedUpgrade: PendingQualityUpgrade? = null) {
        _pendingQualityUpgrade.value = null
        if (failedUpgrade != null) {
            synchronized(qualityUpgradeLock) {
                rolledBackUpgradeUrls.add(failedUpgrade.mediaItem.streamUrl)
                highestQueuedUpgradeTier = PlayerPlaybackHelper.effectiveQualityTier(
                    activePlaybackVideoWidth,
                    activePlaybackVideoHeight
                )
            }
            val contentKey = activeWatchProgressMeta?.contentKey.orEmpty()
            if (contentKey.isNotBlank() && failedUpgrade.providerName.isNotBlank()) {
                repository.removePreferred1080pProviderForContent(contentKey, failedUpgrade.providerName)
            }
        }
    }

    /**
     * Emniyet Kuralı 1 (Rollback):
     * Tek-decoder 1080p geçişi oynatma hatası verirse önceki çalışan akışa geri dön ve
     * arızalı 1080p sağlayıcıyı içerik hafızasına asla kaydetme (varsa çıkar).
     */
    fun onQualityUpgradeRollback(
        previousMedia: MediaItem,
        failedUpgrade: PendingQualityUpgrade,
        resumePositionMs: Long
    ) {
        _pendingQualityUpgrade.value = null
        synchronized(qualityUpgradeLock) {
            rolledBackUpgradeUrls.add(failedUpgrade.mediaItem.streamUrl)
            highestQueuedUpgradeTier = PlayerPlaybackHelper.effectiveQualityTier(
                activePlaybackVideoWidth,
                activePlaybackVideoHeight
            )
        }
        val contentKey = activeWatchProgressMeta?.contentKey.orEmpty()
        if (contentKey.isNotBlank() && failedUpgrade.providerName.isNotBlank()) {
            repository.removePreferred1080pProviderForContent(contentKey, failedUpgrade.providerName)
        }
        val current = _playingMedia.value
        if (current != null && current.id == previousMedia.id) {
            val mergedSources = (current.sourceOptions + previousMedia.sourceOptions).distinctBy { it.id }
            val mergedSubs = (current.subtitles + previousMedia.subtitles).distinctBy { it.url }
            _playingMedia.value = previousMedia.copy(
                id = current.id,
                title = current.title,
                subtitles = mergedSubs,
                sourceOptions = mergedSources,
                startPositionMs = resumePositionMs.coerceAtLeast(0L)
            )
        }
    }

    fun switchStreamSource(option: StreamSourceOption, resumePositionMs: Long) {
        val current = _playingMedia.value ?: return
        if (_isSwitchingSource.value || option.id == current.activeSourceId) return

        // User explicitly switched source: immediately cancel background 1080p scan & pending upgrade
        synchronized(qualityUpgradeLock) {
            activePlaybackManualQuality = true
            activePlaybackManualSource = true
        }
        cancelBackground1080pScanAndClearPending()
        activeSwitchSourceJob?.cancel()

        activeSwitchSourceJob = viewModelScope.launch {
            _isSwitchingSource.value = true
            _playerLoadingStage.value = PlayerLoadingStage.RESOLVING_STREAM
            try {
                val cachedSource = sourceScanCoordinator.getCachedSourceByOption(option.id, option.embedUrl)
                if (cachedSource != null && cachedSource.streamUrl.isNotBlank()) {
                    PlayerNetworkPool.prewarmUrl(cachedSource.streamUrl)
                    val providerLabel = cachedSource.providerName.ifBlank {
                        option.providerName.ifBlank { current.category.substringBefore(" • ") }
                    }
                    if (providerLabel.isNotBlank()) {
                        updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = providerLabel) }
                    }
                    val mergedOptions = (current.sourceOptions + cachedSource.mediaItem.sourceOptions)
                        .distinctBy { it.id }
                    _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
                    _playingMedia.value = cachedSource.mediaItem.copy(
                        id = current.id,
                        title = current.title,
                        category = if (cachedSource.languageLabel.isNotBlank()) "$providerLabel • ${cachedSource.languageLabel}" else providerLabel,
                        sourceOptions = mergedOptions,
                        activeSourceId = option.id,
                        startPositionMs = resumePositionMs.coerceAtLeast(0L),
                        sourcePageUrl = cachedSource.pageUrl,
                        isFromCache = true
                    )
                    return@launch
                }

                val result = repository.extractStreamForSourceOption(option, current.sourceOptions)
                if (_playingMedia.value?.id != current.id) return@launch
                result.onSuccess { newMedia ->
                    val providerLabel = option.providerName.ifBlank { current.category.substringBefore(" • ") }
                    if (providerLabel.isNotBlank()) {
                        updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = providerLabel) }
                    }
                    val mergedOptions = (current.sourceOptions + newMedia.sourceOptions).distinctBy { it.id }
                    _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
                    _playingMedia.value = newMedia.copy(
                        id = current.id,
                        title = current.title,
                        category = "$providerLabel • ${option.languageLabel}",
                        sourceOptions = mergedOptions,
                        activeSourceId = option.id,
                        startPositionMs = resumePositionMs.coerceAtLeast(0L),
                        sourcePageUrl = option.embedUrl,
                        isFromCache = false
                    )
                }.onFailure { err ->
                    _playerLoadingStage.value = PlayerLoadingStage.IDLE
                    StreamPlaybackUtils.logSourceFailure(
                        stage = "ManualSwitchSource",
                        sourceLabel = option.providerName.ifBlank { option.label },
                        targetUrl = option.embedUrl,
                        referer = option.referer ?: option.embedUrl,
                        error = err
                    )
                    _streamExtractError.value = err.localizedMessage ?: "Kaynak değiştirilemedi."
                }
            } finally {
                _isSwitchingSource.value = false
            }
        }
    }

    /**
     * Full automatic recovery pipeline invoked when ExoPlayer encounters an error (HTTP 403/410,
     * socket timeout, or source error):
     * 1) If the stream came from cache and got 403/410/timeout, evicts the cache entry and fetches
     *    a single fresh stream URL from the same source.
     * 2) Sequentially tries all remaining untried embed servers / unified source options.
     * 3) Sequentially searches and tries all remaining enabled site providers.
     * Returns [PlaybackRecoveryResult.Exhausted] only when every source has failed.
     */
    internal fun resolveQualityRank(label: String, url: String, currentHeight: Int = 0): Int =
        PlaybackSourceScanCoordinator.resolveQualityRank(label, url, currentHeight)

    suspend fun recoverFromPlaybackError(
        failedMedia: MediaItem,
        resumePositionMs: Long,
        httpStatusCode: Int?,
        isTimeout: Boolean,
        onStatusBanner: (String) -> Unit
    ): PlaybackRecoveryResult {
        val current = _playingMedia.value ?: return PlaybackRecoveryResult.Exhausted
        if (current.id != failedMedia.id) return PlaybackRecoveryResult.Exhausted

        _pendingQualityUpgrade.value = null
        val safeResumeMs = resumePositionMs.coerceAtLeast(0L)

        // 1) One-shot cache refresh when cached stream returned HTTP 403, HTTP 410, or timeout
        val cachedPageUrl = failedMedia.sourcePageUrl?.takeIf { it.isNotBlank() }
        if (failedMedia.isFromCache &&
            StreamPlaybackUtils.shouldRefreshCachedStream(httpStatusCode, isTimeout) &&
            cachedPageUrl != null &&
            sessionRefreshedCacheUrls.add(cachedPageUrl)
        ) {
            preExtractedStreamCache.remove(cachedPageUrl)
            if (activePreExtractUrl == cachedPageUrl) {
                cancelPreExtraction()
            }
            onStatusBanner("Süresi dolan bağlantı yenileniyor...")
            val activeOpt = current.sourceOptions.firstOrNull { it.id == failedMedia.activeSourceId }
            val refreshRes = if (activeOpt != null && !activeOpt.isEpisodePage) {
                repository.extractStreamForSourceOption(activeOpt, current.sourceOptions)
            } else {
                repository.extractEpisodeStream(cachedPageUrl)
            }
            if (_playingMedia.value?.id != failedMedia.id) return PlaybackRecoveryResult.Exhausted
            val refreshed = refreshRes.getOrNull()
            if (refreshed != null && refreshed.streamUrl.isNotBlank()) {
                if (activeOpt == null || activeOpt.isEpisodePage) {
                    preExtractedStreamCache[cachedPageUrl] = System.currentTimeMillis() to refreshed
                }
                val providerLabel = current.category.substringBefore(" • ").trim()
                val taggedOptions = (current.sourceOptions + refreshed.sourceOptions)
                    .map { if (it.providerName.isBlank() && providerLabel.isNotBlank()) it.copy(providerName = providerLabel) else it }
                    .distinctBy { it.id }
                _playingMedia.value = refreshed.copy(
                    id = current.id,
                    title = current.title,
                    category = current.category,
                    sourceOptions = taggedOptions.ifEmpty { current.sourceOptions },
                    activeSourceId = refreshed.activeSourceId ?: current.activeSourceId,
                    startPositionMs = safeResumeMs,
                    sourcePageUrl = cachedPageUrl,
                    isFromCache = false
                )
                return PlaybackRecoveryResult.Switched(refreshed.streamUrl)
            }
            refreshRes.exceptionOrNull()?.let { err ->
                StreamPlaybackUtils.logSourceFailure(
                    stage = "CacheRefresh",
                    sourceLabel = current.category.ifBlank { current.title },
                    targetUrl = cachedPageUrl,
                    referer = cachedPageUrl,
                    error = err
                )
            }
        }

        // Record the failed active source & URL so we never loop back to it
        failedMedia.activeSourceId?.takeIf { it.isNotBlank() }?.let { sessionFailedSourceIds.add(it) }
        failedMedia.sourcePageUrl?.takeIf { it.isNotBlank() }?.let { sessionFailedEmbedUrls.add(it) }
        val failedProviderName = current.category.substringBefore(" • ").trim()
        if (failedProviderName.isNotBlank()) {
            sessionFailedProviders.add(failedProviderName.lowercase(Locale.ROOT))
        }

        // 2) Sequentially try all remaining untried embed servers / sourceOptions on the current media
        val latestBeforeOptions = _playingMedia.value ?: return PlaybackRecoveryResult.Exhausted
        val remainingOptions = latestBeforeOptions.sourceOptions.filter { opt ->
            opt.id !in sessionFailedSourceIds && opt.embedUrl !in sessionFailedEmbedUrls
        }
        for (option in remainingOptions) {
            if (_playingMedia.value?.id != failedMedia.id) return PlaybackRecoveryResult.Exhausted
            sessionFailedSourceIds.add(option.id)
            sessionFailedEmbedUrls.add(option.embedUrl)
            val targetLabel = option.providerName.ifBlank { option.label }
            onStatusBanner("Alternatif kaynağa geçiliyor: $targetLabel...")

            val optRes = repository.extractStreamForSourceOption(option, latestBeforeOptions.sourceOptions)
            if (_playingMedia.value?.id != failedMedia.id) return PlaybackRecoveryResult.Exhausted
            val newMedia = optRes.getOrNull()
            if (newMedia != null && newMedia.streamUrl.isNotBlank()) {
                val providerLabel = option.providerName.ifBlank { failedProviderName }
                if (providerLabel.isNotBlank()) {
                    updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = providerLabel) }
                }
                _playingMedia.value = newMedia.copy(
                    id = current.id,
                    title = current.title,
                    category = if (providerLabel.isNotBlank()) "$providerLabel • ${option.languageLabel}" else option.label,
                    startPositionMs = safeResumeMs,
                    sourcePageUrl = option.embedUrl,
                    isFromCache = false
                )
                return PlaybackRecoveryResult.Switched(newMedia.streamUrl)
            }
            StreamPlaybackUtils.logSourceFailure(
                stage = "AutoFailoverEmbed",
                sourceLabel = targetLabel,
                targetUrl = option.embedUrl,
                referer = option.referer ?: option.embedUrl,
                error = optRes.exceptionOrNull()
            )
        }

        // 3) For non-Live-TV playback, sequentially search & try all remaining enabled site providers
        if (_activeLiveTvChannelId.value != null) {
            return PlaybackRecoveryResult.Exhausted
        }

        val detail = _selectedContentDetail.value
        val progress = activeWatchProgressMeta
        val searchTitle = detail?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: current.title.substringBefore(" - ").trim()
        if (searchTitle.isBlank()) return PlaybackRecoveryResult.Exhausted

        val originalTitle = activePlaybackOriginalTitle.ifBlank { detail?.originalTitle.orEmpty() }
        val year = detail?.year?.takeIf { it.isNotBlank() } ?: progress?.year.orEmpty()
        val (hintSeason, hintEpisode) = ExternalSubtitleClient.extractSeasonEpisodeHint(
            progress?.episodeCode,
            progress?.episodeUrl,
            current.title
        )
        val isTv = isCurrentPlaybackSeries() || progress?.isSeries == true || detail?.isSeries == true || hintEpisode != null
        val episodeCode = progress?.episodeCode?.takeIf { it.isNotBlank() }
            ?: hintEpisode?.let { ep -> "S${hintSeason ?: 1} B$ep" }.orEmpty()

        val candidateProviders = repository.getManagedSiteProviders(_providers.value)
            .filter { prov ->
                val resolvedUrl = repository.resolveProviderUrl(prov)
                val provKey = prov.name.lowercase(Locale.ROOT)
                prov.isEnabled &&
                    !SiteDomainHelper.isDirectPlaylistUrl(resolvedUrl) &&
                    provKey !in sessionFailedProviders &&
                    (isTv || !prov.name.equals("Dizibox", ignoreCase = true))
            }
            .distinctBy { repository.resolveProviderUrl(it).lowercase().ifBlank { it.name.lowercase() } }
            .sortedByDescending { prov ->
                when {
                    prov.isCustom -> 4
                    repository.isInatBoxProvider(prov) -> 3
                    prov.name.contains("hdfilmcehennemi", ignoreCase = true) -> 2
                    isTv && prov.name.equals("Dizibox", ignoreCase = true) -> 2
                    repository.hasDomainOverride(prov) -> 1
                    else -> 0
                }
            }

        val queries = ProviderContentMatcher.buildSearchQueries(searchTitle, originalTitle)

        return sourceScanCoordinator.scanProvidersInParallel(
            scope = viewModelScope,
            dispatcher = Dispatchers.IO,
            failedMediaId = failedMedia.id,
            currentMedia = current,
            safeResumeMs = safeResumeMs,
            candidateProviders = candidateProviders,
            sessionFailedProviders = sessionFailedProviders,
            sessionFailedEmbedUrls = sessionFailedEmbedUrls,
            getCurrentPlayingMedia = { _playingMedia.value },
            onStatusBanner = onStatusBanner,
            onProviderSearchError = { provider, error ->
                StreamPlaybackUtils.logSourceFailure(
                    stage = "AutoFailoverSearch",
                    sourceLabel = provider.name,
                    targetUrl = repository.resolveProviderUrl(provider),
                    referer = repository.resolveProviderUrl(provider),
                    error = error
                )
            },
            onProviderExtractError = { provider, pageUrl, error ->
                StreamPlaybackUtils.logSourceFailure(
                    stage = "AutoFailoverProvider",
                    sourceLabel = provider.name,
                    targetUrl = pageUrl,
                    referer = pageUrl,
                    error = error
                )
            },
            findMatch = { provider ->
                val providerQueries = if (repository.isInatBoxProvider(provider)) queries else queries.take(2)
                val providerTimeoutMs = if (provider.isCustom) 14_000L else 10_000L
                val (matchedOpt, _) = withTimeoutOrNull(providerTimeoutMs) {
                    findMatchForProvider(
                        provider = provider,
                        queries = providerQueries,
                        searchTitle = searchTitle,
                        originalTitle = originalTitle,
                        year = year,
                        isTv = isTv,
                        episodeCode = episodeCode
                    )
                } ?: (null to null)
                matchedOpt
            },
            extractStream = { pageUrl -> repository.extractEpisodeStream(pageUrl) },
            onFirstValidMedia = { provider, _, updatedMedia ->
                updatePlaybackSettings(syncToCloud = false) { it.copy(lastUsedProviderName = provider.name) }
                _playingMedia.value = updatedMedia
            },
            onAdditionalSourceOptions = { updatedMedia ->
                _playingMedia.value = updatedMedia
            },
            getActiveVideoHeight = { activePlaybackVideoHeight },
            canTriggerSeamlessUpgrade = { candidateStreamUrl ->
                synchronized(qualityUpgradeLock) {
                    PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                        videoQualityPreference = _playbackSettings.value.videoQuality,
                        isManualQuality = activePlaybackManualQuality,
                        isManualSource = activePlaybackManualSource,
                        candidateStreamUrl = candidateStreamUrl,
                        rolledBackUpgradeUrls = rolledBackUpgradeUrls
                    )
                }
            },
            onUpgradeCandidate = { upgrade ->
                _pendingQualityUpgrade.value = upgrade
            }
        )
    }

    fun buildSubtitleSearchContextForCurrentPlayback(): SubtitleSearchContext {
        val detail = _selectedContentDetail.value
        val progress = activeWatchProgressMeta
        val playing = _playingMedia.value
        val bestTitle = detail?.originalTitle?.trim()?.takeIf { it.isNotBlank() }
            ?: detail?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: playing?.title?.substringBefore(" - ")?.trim().orEmpty()

        val (season, episode) = ExternalSubtitleClient.extractSeasonEpisodeHint(
            progress?.episodeCode,
            progress?.episodeUrl,
            playing?.title
        )
        val isSeriesPlayback = isCurrentPlaybackSeries() || season != null || episode != null
        return SubtitleSearchContext(
            query = bestTitle,
            imdbId = null,
            isSeries = isSeriesPlayback,
            season = season,
            episode = episode
        )
    }

    fun buildPausedContentInfoForCurrentPlayback(): PlayerPausedContentInfo? {
        if (_activeLiveTvChannelId.value != null) return null
        val playing = _playingMedia.value ?: return null
        val detail = _selectedContentDetail.value
        val progress = activeWatchProgressMeta
        val isSeriesPlayback = isCurrentPlaybackSeries() || progress?.isSeries == true || detail?.isSeries == true

        val mainTitle = detail?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: playing.title.substringBefore(" - ").trim().ifBlank { playing.title.trim() }
        if (mainTitle.isBlank()) return null

        val rawEpCode = progress?.episodeCode.orEmpty().trim()
        val rawEpTitle = progress?.episodeTitle.orEmpty().trim().ifBlank {
            playing.title.substringAfter(" - ", "").trim()
        }
        val matchingDetailEpisode = if (isSeriesPlayback && detail != null) {
            detail.episodes.firstOrNull { ep ->
                (progress != null && ep.url == progress.episodeUrl) ||
                    (rawEpCode.isNotBlank() && ep.episodeCode.equals(rawEpCode, ignoreCase = true))
            }
        } else {
            null
        }
        val epCode = rawEpCode.ifBlank { matchingDetailEpisode?.episodeCode.orEmpty().trim() }
        val epTitle = rawEpTitle.ifBlank { matchingDetailEpisode?.title.orEmpty().trim() }
            .takeUnless {
                it.equals(mainTitle, ignoreCase = true) ||
                    it.equals(epCode, ignoreCase = true) ||
                    it.equals("OYNAT", ignoreCase = true)
            }.orEmpty()
        val episodeLabel = if (isSeriesPlayback) {
            listOf(epCode, epTitle).filter { it.isNotBlank() }.joinToString(" • ")
        } else {
            ""
        }

        val posterUrl = detail?.posterUrl?.takeIf { it.isNotBlank() }
            ?: progress?.posterUrl?.takeIf { it.isNotBlank() }
            ?: matchingDetailEpisode?.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: playing.posterUrl
        val backdropUrl = detail?.backdropUrl?.takeIf { it.isNotBlank() }
            ?: progress?.backdropUrl?.takeIf { it.isNotBlank() }
            ?: ""
        val year = detail?.year?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.year?.trim().orEmpty()
        val rating = detail?.imdbRating?.trim()
            ?.takeIf { it.isNotBlank() && it != "0.0" && it != "0" && !it.equals("N/A", ignoreCase = true) }
            ?: detail?.tmdbVoteAverage?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) }
            ?: ""
        val rawDuration = if (isSeriesPlayback) {
            matchingDetailEpisode?.duration.orEmpty().trim()
        } else {
            detail?.duration.orEmpty().trim()
        }
        val duration = rawDuration.takeUnless {
            it.equals("2s 15dk", ignoreCase = true) ||
                it.equals("2s 40dk", ignoreCase = true) ||
                it.equals("2s 42dk", ignoreCase = true)
        }.orEmpty()
        val genresLabel = detail?.genres
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.take(3)
            ?.joinToString(" • ")
            ?.takeIf { it.isNotBlank() }
            ?: detail?.category?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.category?.trim().orEmpty()
        val description = detail?.description.orEmpty().trim()
        val smartSigns = detail?.getSmartSigns() ?: emptyList()

        val episodeRatingVal = matchingDetailEpisode?.voteAverage
        val episodeRating = if (isSeriesPlayback && episodeRatingVal != null && episodeRatingVal > 0.0) {
            String.format(Locale.US, "%.1f", episodeRatingVal)
        } else {
            ""
        }

        return PlayerPausedContentInfo(
            title = mainTitle,
            episodeLabel = episodeLabel,
            episodeCode = epCode,
            episodeTitle = epTitle,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            logoUrl = detail?.logoUrl?.takeIf { it.isNotBlank() }.orEmpty(),
            year = year,
            rating = rating,
            duration = duration,
            genresLabel = genresLabel,
            description = description,
            isSeries = isSeriesPlayback,
            episodeRating = episodeRating,
            smartSigns = smartSigns
        )
    }

    suspend fun searchExternalSubtitles(
        query: String,
        language: SubtitleSearchLanguage,
        season: Int?,
        episode: Int?
    ): Result<List<ExternalSubtitleResult>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val detail = _selectedContentDetail.value
        val detailUrl = currentContentDetailUrl.ifBlank { activeWatchProgressMeta?.contentDetailUrl.orEmpty() }
        val isSeriesHint = (season != null && season > 0) || (episode != null && episode > 0) || isCurrentPlaybackSeries()

        // Resolve IMDb ID for high-accuracy OpenSubtitles matching
        var imdbId: String? = null
        val playbackTitle = detail?.originalTitle?.ifBlank { detail.title }
            ?: activeWatchProgressMeta?.title
            ?: _playingMedia.value?.title?.substringBefore(" - ").orEmpty()
        val isSearchingCurrentContent = cleanQuery.equals(playbackTitle.trim(), ignoreCase = true) ||
            cleanQuery.equals(detail?.title?.trim().orEmpty(), ignoreCase = true)

        if (isSearchingCurrentContent && detailUrl.startsWith("tmdb://", ignoreCase = true)) {
            val isTv = detailUrl.startsWith("tmdb://tv/", ignoreCase = true)
            val tmdbId = detailUrl.substringAfter("tmdb://")
                .substringAfter("/")
                .substringBefore("?")
                .toIntOrNull() ?: 0
            if (tmdbId > 0) {
                imdbId = tmdbClient.getExternalImdbId(tmdbId, isTv = isTv)
            }
        }
        if (imdbId == null && cleanQuery.isNotBlank()) {
            val yearHint = if (isSearchingCurrentContent) {
                detail?.year ?: activeWatchProgressMeta?.year.orEmpty()
            } else {
                ""
            }
            imdbId = tmdbClient.resolveImdbIdByTitle(cleanQuery, isSeries = isSeriesHint, year = yearHint)
        }

        externalSubtitleClient.search(
            query = cleanQuery,
            language = language,
            imdbId = imdbId,
            season = season,
            episode = episode
        )
    }

    suspend fun attachExternalSubtitleFromResult(
        result: ExternalSubtitleResult,
        resumePositionMs: Long
    ): Result<com.example.falcontv.data.model.SubtitleTrack> {
        val shortName = result.fileName.removeSuffix(".srt").removeSuffix(".vtt").take(26)
        val label = "${result.languageName} (OpenSubtitles • $shortName)"
        val downloadRes = externalSubtitleClient.downloadAndCacheSubtitle(
            cacheDir = getApplication<Application>().cacheDir,
            rawUrl = result.downloadUrl,
            label = label,
            languageIso2 = result.languageIso2,
            encodingHint = result.encoding
        )
        return downloadRes.onSuccess { track ->
            appendExternalSubtitleToActiveMedia(track, resumePositionMs)
        }
    }

    suspend fun attachExternalSubtitleFromUrl(
        rawUrl: String,
        language: SubtitleSearchLanguage,
        resumePositionMs: Long
    ): Result<com.example.falcontv.data.model.SubtitleTrack> {
        val label = "${language.displayName} (Dış Bağlantı)"
        val downloadRes = externalSubtitleClient.downloadAndCacheSubtitle(
            cacheDir = getApplication<Application>().cacheDir,
            rawUrl = rawUrl,
            label = label,
            languageIso2 = language.iso2
        )
        return downloadRes.onSuccess { track ->
            appendExternalSubtitleToActiveMedia(track, resumePositionMs)
        }
    }

    suspend fun attachExternalSubtitleFromUri(
        uri: android.net.Uri,
        fileName: String,
        language: SubtitleSearchLanguage,
        resumePositionMs: Long
    ): Result<com.example.falcontv.data.model.SubtitleTrack> = withContext(Dispatchers.IO) {
        val res = runCatching {
            val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Seçilen altyazı dosyası okunamadı.")
            val cleanName = fileName.substringBeforeLast('.').trim().take(24)
            val label = if (cleanName.isNotBlank()) {
                "${language.displayName} ($cleanName)"
            } else {
                "${language.displayName} (Dosya)"
            }
            externalSubtitleClient.cacheSubtitleBytes(
                cacheDir = getApplication<Application>().cacheDir,
                rawBytes = bytes,
                sourceKey = uri.toString(),
                label = label,
                languageIso2 = language.iso2
            )
        }
        res.onSuccess { track ->
            withContext(Dispatchers.Main) {
                appendExternalSubtitleToActiveMedia(track, resumePositionMs)
            }
        }
    }

    private fun appendExternalSubtitleToActiveMedia(
        track: com.example.falcontv.data.model.SubtitleTrack,
        resumePositionMs: Long
    ) {
        val current = _playingMedia.value ?: return
        val updatedSubs = (current.subtitles.filterNot { it.url == track.url }) + track
        _playingMedia.value = current.copy(
            subtitles = updatedSubs,
            startPositionMs = resumePositionMs.coerceAtLeast(current.startPositionMs)
        )
    }

    fun dismissPlayer() {
        val wasLiveTvPlayback = _activeLiveTvChannelId.value != null
        val pendingReturnDetail = returnDetailOnPlayerDismiss
        returnDetailOnPlayerDismiss = null
        continueWatchingDetailPreloadJob?.cancel()
        continueWatchingDetailPreloadJob = null
        activeSwitchSourceJob?.cancel()
        activeSwitchSourceJob = null
        activePlayerScanCacheKey = null
        activePlayerExpectedTitle = ""
        resetBackgroundQualityUpgradeState(cancelEnrichment = true)
        resetPlaybackRecoverySession()
        if (_selectedContentDetail.value == null) {
            sourceScanCoordinator.cancelDetailPreScan { _detailSourceScanState.value = it }
        } else {
            val openDetail = _selectedContentDetail.value
            val openDetailUrl = _selectedContentDetailUrl.value
            if (openDetail != null && openDetailUrl.isNotBlank()) {
                startDetailBackgroundPreScan(openDetail, openDetailUrl)
            }
        }
        _activeLiveTvChannelId.value = null
        if (wasLiveTvPlayback && _lastLiveTvChannelKey.value != null) {
            _pendingLiveTvReturnScrollNonce.value += 1
        }
        _currentPlayingEpisodeUrl.value = ""
        _playingMedia.value = null
        _playingWebPage.value = null
        _isSwitchingSource.value = false
        _playerLoadingStage.value = PlayerLoadingStage.IDLE
        _streamExtractError.value = null
        pendingResumePositionMs = 0L
        cancelExtraction()
        syncManager.scheduleDebouncedAutoSync(delayMs = 500L)

        if (pendingReturnDetail != null &&
            _selectedContentDetail.value == null &&
            !(_isLoadingDetail.value && _selectedContentDetailUrl.value == pendingReturnDetail.detailUrl)
        ) {
            openContentDetail(pendingReturnDetail)
        }
    }

    fun dismissWebPlayer() {
        val pendingReturnDetail = returnDetailOnPlayerDismiss
        returnDetailOnPlayerDismiss = null
        continueWatchingDetailPreloadJob?.cancel()
        continueWatchingDetailPreloadJob = null
        _playingWebPage.value = null
        if (pendingReturnDetail != null &&
            _selectedContentDetail.value == null &&
            !(_isLoadingDetail.value && _selectedContentDetailUrl.value == pendingReturnDetail.detailUrl)
        ) {
            openContentDetail(pendingReturnDetail)
        }
    }

    fun clearStreamError() {
        _streamExtractError.value = null
    }

    fun cancelExtraction() {
        activePlayJob?.cancel()
        activePlayJob = null
        continueWatchingDetailPreloadJob?.cancel()
        continueWatchingDetailPreloadJob = null
        returnDetailOnPlayerDismiss = null
        _providerPlaybackOptions.value = null
        _isExtractingStream.value = false
        _sniffingPageUrl.value = null
        _cloudflareUrlToResolve.value = null
        clearPreparingPlayerIfStillLoading()
    }

    fun buildCastPayloadForCurrentPlayback(
        activeStreamUrl: String,
        positionMs: Long,
        durationMs: Long
    ): CastPlaybackPayload? {
        val playing = _playingMedia.value ?: return null
        val targetStreamUrl = activeStreamUrl.trim().ifBlank { playing.streamUrl.trim() }
        if (targetStreamUrl.isBlank()) return null

        val detail = _selectedContentDetail.value
        val progress = activeWatchProgressMeta
        val isLiveTvPlayback = _activeLiveTvChannelId.value != null
        val pausedInfo = if (isLiveTvPlayback) null else buildPausedContentInfoForCurrentPlayback()
        val isSeriesPlayback = !isLiveTvPlayback && (
            isCurrentPlaybackSeries() ||
                progress?.isSeries == true ||
                detail?.isSeries == true
            )

        val mainTitle = pausedInfo?.title?.takeIf { it.isNotBlank() }
            ?: detail?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: progress?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: playing.title.trim()

        val episodeLabel = if (isSeriesPlayback) {
            pausedInfo?.episodeLabel?.takeIf { it.isNotBlank() }
                ?: listOf(
                    progress?.episodeCode.orEmpty().trim(),
                    progress?.episodeTitle.orEmpty().trim()
                ).filter { it.isNotBlank() }.joinToString(" • ")
        } else {
            ""
        }

        val senderModel = listOf(Build.MANUFACTURER.orEmpty().trim(), Build.MODEL.orEmpty().trim())
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "Telefon" }

        return CastPlaybackPayload(
            contentId = playing.id,
            title = mainTitle,
            streamUrl = targetStreamUrl,
            episodeLabel = episodeLabel,
            episodeUrl = progress?.episodeUrl.orEmpty(),
            contentDetailUrl = progress?.contentDetailUrl.orEmpty().ifBlank { currentContentDetailUrl },
            posterUrl = pausedInfo?.posterUrl?.takeIf { it.isNotBlank() } ?: playing.posterUrl,
            category = playing.category,
            positionMs = if (isLiveTvPlayback) 0L else positionMs.coerceAtLeast(0L),
            durationMs = if (isLiveTvPlayback) 0L else durationMs.coerceAtLeast(0L),
            isSeries = isSeriesPlayback,
            isLiveTv = isLiveTvPlayback,
            headers = playing.headers,
            userAgent = playing.userAgent,
            referer = playing.referer,
            origin = playing.origin,
            subtitles = playing.subtitles,
            sourcePageUrl = playing.sourcePageUrl,
            senderDeviceName = senderModel
        )
    }

    fun playIncomingCastPayload(payload: CastPlaybackPayload) {
        viewModelScope.launch(Dispatchers.Main.immediate) {
            PlayerNetworkPool.prewarmUrl(payload.streamUrl)
            cancelExtraction()
            activeSwitchSourceJob?.cancel()
            activeSwitchSourceJob = null
            resetBackgroundQualityUpgradeState(cancelEnrichment = true)
            resetPlaybackRecoverySession()

            _playingWebPage.value = null
            _isSwitchingSource.value = false
            _streamExtractError.value = null
            _isExtractingStream.value = false
            _isProviderManagerVisible.value = false
            _isSourceDialogVisible.value = false
            _accountDialogMode.value = null
            _playbackSettingsSection.value = null
            _appSettingsSection.value = null
            _isUpdateDialogVisible.value = false
            _showM3uManagerSheet.value = false
            _selectedContentDetail.value = null
            _selectedContentDetailUrl.value = ""
            _detailLoadingPreview.value = null
            _isLoadingDetail.value = false

            val castMedia = FalconCastProtocol.toMediaItem(payload)
            val matchedLiveChannelId = if (payload.isLiveTv) {
                _liveTvChannels.value.firstOrNull { ch ->
                    ch.id == payload.contentId || ch.streamUrl == payload.streamUrl
                }?.id ?: payload.contentId.takeIf { it.isNotBlank() }
            } else {
                null
            }
            _activeLiveTvChannelId.value = matchedLiveChannelId

            if (!payload.isLiveTv && (payload.episodeUrl.isNotBlank() || payload.contentDetailUrl.isNotBlank())) {
                val epUrl = payload.episodeUrl.ifBlank { payload.contentDetailUrl }
                val detailUrl = payload.contentDetailUrl.ifBlank { epUrl }
                val epKey = WatchProgressHelper.normalizeEpisodeKey(epUrl)
                val cKey = WatchProgressHelper.extractContentKey(epUrl, detailUrl)
                currentContentDetailUrl = detailUrl
                activeWatchProgressMeta = WatchProgress(
                    episodeKey = epKey,
                    contentKey = cKey,
                    title = payload.title.ifBlank { castMedia.title },
                    episodeTitle = if (payload.isSeries) payload.episodeLabel else "",
                    episodeCode = "",
                    posterUrl = payload.posterUrl,
                    contentDetailUrl = detailUrl,
                    episodeUrl = epUrl,
                    category = payload.category,
                    isSeries = payload.isSeries,
                    positionMs = payload.positionMs.coerceAtLeast(0L),
                    durationMs = payload.durationMs.coerceAtLeast(0L)
                )
            } else {
                activeWatchProgressMeta = null
            }

            pendingResumePositionMs = castMedia.startPositionMs
            _currentPlayingEpisodeTitle.value = castMedia.title

            val existing = _playingMedia.value
            val nowNonce = System.currentTimeMillis()
            if (existing != null && existing.streamUrl == castMedia.streamUrl && !payload.isLiveTv) {
                _playingMedia.value = castMedia
                _remoteCastSeekRequest.value = nowNonce to castMedia.startPositionMs
            } else {
                _remoteCastSeekRequest.value = null
                _playerLoadingStage.value = PlayerLoadingStage.BUFFERING
                _playingMedia.value = castMedia
            }

            val timeHint = if (!payload.isLiveTv && castMedia.startPositionMs >= 1_000L) {
                " (${FalconCastProtocol.formatPosition(castMedia.startPositionMs)})"
            } else {
                ""
            }
            _lastCastReceivedNotice.value = nowNonce to "Yayın alındı: ${castMedia.title}$timeHint"
        }
    }

    // =========================================================================
    // 3 KATMANLI SESLİ ASİSTAN KOORDİNATÖRÜ
    // =========================================================================

    fun refreshVoiceAssistantSettings() {
        _voiceAssistantSettings.value = repository.getVoiceAssistantSettings()
    }

    fun updateVoiceAssistantSettings(
        transform: (com.example.falcontv.data.model.VoiceAssistantSettings) -> com.example.falcontv.data.model.VoiceAssistantSettings
    ) {
        val updated = transform(_voiceAssistantSettings.value).normalized()
        repository.saveVoiceAssistantSettings(updated)
        _voiceAssistantSettings.value = updated
        if (!updated.voiceLanBridgeEnabled && _voiceUiState.value.selectedTarget == com.example.falcontv.data.voice.VoiceTarget.LAN_TV) {
            _voiceUiState.value = _voiceUiState.value.copy(
                selectedTarget = com.example.falcontv.data.voice.VoiceTarget.LOCAL
            )
        }
    }

    fun openVoiceAssistant(isTvDevice: Boolean, autoStartListening: Boolean = true) {
        activeVoiceJob?.cancel()
        val settings = _voiceAssistantSettings.value
        val initialTarget = if (!isTvDevice && settings.voiceLanBridgeEnabled) {
            settings.voiceDefaultTarget
        } else {
            com.example.falcontv.data.voice.VoiceTarget.LOCAL
        }
        val cachedTv = voiceLanBridge.getCachedPeer()
        _voiceUiState.value = com.example.falcontv.data.voice.VoiceUiState(
            isVisible = true,
            status = if (autoStartListening) {
                com.example.falcontv.data.voice.VoiceUiStatus.LISTENING
            } else {
                com.example.falcontv.data.voice.VoiceUiStatus.IDLE
            },
            statusLabel = if (autoStartListening) "Dinleniyor..." else "Hazır",
            selectedTarget = initialTarget,
            discoveredTvName = cachedTv?.deviceName.orEmpty(),
            discoveredTvHost = cachedTv?.host.orEmpty()
        )
        if (autoStartListening) {
            _voiceListenNonce.value += 1
        }
        if (!isTvDevice && settings.voiceLanBridgeEnabled) {
            refreshReachableVoiceTvPeer(allowSubnetScan = false)
        }
    }

    fun closeVoiceAssistant() {
        activeVoiceJob?.cancel()
        activeVoiceJob = null
        _voiceUiState.value = _voiceUiState.value.copy(isVisible = false)
    }

    fun onVoiceSpeechListeningStarted() {
        _voiceUiState.value = _voiceUiState.value.copy(
            status = com.example.falcontv.data.voice.VoiceUiStatus.LISTENING,
            statusLabel = "Dinleniyor...",
            errorMessage = null
        )
    }

    fun onVoiceSpeechCancelledOrError(message: String?) {
        val current = _voiceUiState.value
        if (message.isNullOrBlank()) {
            _voiceUiState.value = current.copy(
                status = com.example.falcontv.data.voice.VoiceUiStatus.IDLE,
                statusLabel = "Dinleme iptal edildi",
                errorMessage = null
            )
        } else {
            _voiceUiState.value = current.copy(
                status = com.example.falcontv.data.voice.VoiceUiStatus.ERROR,
                statusLabel = "Ses tanıma hatası",
                errorMessage = message
            )
        }
    }

    fun retryVoiceListening() {
        activeVoiceJob?.cancel()
        _voiceUiState.value = _voiceUiState.value.copy(
            status = com.example.falcontv.data.voice.VoiceUiStatus.LISTENING,
            statusLabel = "Dinleniyor...",
            errorMessage = null,
            replyTitle = "",
            replyMessage = "",
            cards = emptyList()
        )
        _voiceListenNonce.value += 1
    }

    fun setVoiceTarget(target: com.example.falcontv.data.voice.VoiceTarget) {
        _voiceUiState.value = _voiceUiState.value.copy(
            selectedTarget = target,
            errorMessage = null
        )
        if (target == com.example.falcontv.data.voice.VoiceTarget.LAN_TV) {
            refreshReachableVoiceTvPeer(allowSubnetScan = true)
        }
    }

    private fun refreshReachableVoiceTvPeer(allowSubnetScan: Boolean) {
        viewModelScope.launch {
            val peer = voiceLanBridge.discoverReachableTvPeer(
                forceRefresh = false,
                allowSubnetScan = allowSubnetScan
            )
            if (peer != null) {
                _voiceUiState.value = _voiceUiState.value.copy(
                    discoveredTvName = peer.deviceName,
                    discoveredTvHost = peer.host
                )
            }
        }
    }

    fun handleVoiceTranscript(
        transcript: String,
        target: com.example.falcontv.data.voice.VoiceTarget = _voiceUiState.value.selectedTarget
    ) {
        val cleaned = transcript.trim()
        if (cleaned.isBlank()) {
            onVoiceSpeechCancelledOrError("Ses algılanamadı. Tekrar konuşmayı deneyin.")
            return
        }

        activeVoiceJob?.cancel()
        activeVoiceJob = viewModelScope.launch {
            val settings = _voiceAssistantSettings.value
            val effectiveTarget = if (target == com.example.falcontv.data.voice.VoiceTarget.LAN_TV &&
                settings.voiceLanBridgeEnabled
            ) {
                com.example.falcontv.data.voice.VoiceTarget.LAN_TV
            } else {
                com.example.falcontv.data.voice.VoiceTarget.LOCAL
            }

            _voiceUiState.value = _voiceUiState.value.copy(
                transcript = cleaned,
                selectedTarget = effectiveTarget,
                status = com.example.falcontv.data.voice.VoiceUiStatus.LOCAL_MATCH,
                statusLabel = "Yerel eşleşme...",
                replyTitle = "",
                replyMessage = "",
                cards = emptyList(),
                errorMessage = null
            )

            // Katman 1: Yerel Komut Motoru (API anahtarsız, ~0 ms)
            val tier1Result = com.example.falcontv.data.voice.VoiceCommandRouter.route(
                transcript = cleaned,
                liveTvChannels = _liveTvChannels.value,
                liveTvCategories = _liveTvCategories.value,
                folderRenameMap = _liveTvFolderRenameMap.value,
                isPlayerCurrentlyActive = _playingMedia.value != null,
                searchVod = { q -> searchVodForVoice(q) }
            )

            // Katman 2: Opsiyonel Gemini Akıllı Yedek (yalnızca açık + anahtar var + Katman 1 NoMatch ise)
            val finalResult = if (tier1Result is com.example.falcontv.data.voice.VoiceCommandResult.NoMatch &&
                settings.voiceGeminiFallbackEnabled
            ) {
                val apiKey = withContext(Dispatchers.IO) {
                    runCatching { aiSettingsRepository.getApiKey() }.getOrNull()
                }
                if (!apiKey.isNullOrBlank()) {
                    _voiceUiState.value = _voiceUiState.value.copy(
                        status = com.example.falcontv.data.voice.VoiceUiStatus.GEMINI_ANALYZING,
                        statusLabel = "Gemini analiz ediyor..."
                    )
                    voiceGeminiFallbackService.analyzeAndVerify(
                        transcript = cleaned,
                        apiKey = apiKey,
                        liveTvChannels = _liveTvChannels.value,
                        liveTvCategories = _liveTvCategories.value,
                        folderRenameMap = _liveTvFolderRenameMap.value,
                        epgMap = _liveTvEpgMap.value,
                        isKidsMode = isKidsModeActive,
                        searchVod = { q -> searchVodForVoice(q) }
                    )
                } else {
                    com.example.falcontv.data.voice.VoiceCommandResult.NoMatch(
                        transcript = cleaned,
                        reason = "\"$cleaned\" yerel olarak eşleşmedi. Gemini Akıllı Yedek için Ayarlar > Sesli Asistan bölümünden Gemini API anahtarı ekleyin."
                    )
                }
            } else {
                tier1Result
            }

            // Katman 3: Hedef LAN_TV ise doğrulanmış komutu TV'ye ilet
            if (effectiveTarget == com.example.falcontv.data.voice.VoiceTarget.LAN_TV) {
                if (finalResult is com.example.falcontv.data.voice.VoiceCommandResult.Recommendations) {
                    _voiceUiState.value = _voiceUiState.value.copy(
                        status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                        statusLabel = "TV'de açmak için bir öğe seçin",
                        replyTitle = finalResult.title,
                        replyMessage = finalResult.reply,
                        cards = finalResult.cards,
                        errorMessage = null
                    )
                    return@launch
                }
                val remoteCmd = com.example.falcontv.data.voice.VoiceLanBridge.toRemoteCommand(finalResult, cleaned)
                if (remoteCmd == null) {
                    applyVoiceTerminalState(finalResult)
                    return@launch
                }
                dispatchVoiceRemoteCommandToTv(remoteCmd)
            } else {
                executeVoiceCommandLocally(finalResult)
            }
        }
    }

    fun handleVoiceCardSelected(card: com.example.falcontv.data.voice.VoiceRecommendationCard) {
        val currentTarget = _voiceUiState.value.selectedTarget
        val settings = _voiceAssistantSettings.value
        val useLanTv = currentTarget == com.example.falcontv.data.voice.VoiceTarget.LAN_TV &&
            settings.voiceLanBridgeEnabled

        if (useLanTv) {
            activeVoiceJob?.cancel()
            activeVoiceJob = viewModelScope.launch {
                val cmd = when {
                    card.channel != null -> com.example.falcontv.data.voice.VoiceRemoteCommand(
                        action = com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_CHANNEL,
                        channelId = card.channel.id,
                        channelName = card.channel.name,
                        transcript = card.title
                    )
                    card.contentItem != null -> com.example.falcontv.data.voice.VoiceRemoteCommand(
                        action = com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_VOD,
                        query = card.contentItem.title,
                        transcript = card.contentItem.title
                    )
                    !card.folderRawName.isNullOrBlank() -> com.example.falcontv.data.voice.VoiceRemoteCommand(
                        action = com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_FOLDER,
                        folder = card.folderRawName,
                        transcript = card.title
                    )
                    !card.searchQuery.isNullOrBlank() -> com.example.falcontv.data.voice.VoiceRemoteCommand(
                        action = com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_VOD,
                        query = card.searchQuery,
                        transcript = card.searchQuery
                    )
                    else -> null
                }
                if (cmd != null) {
                    dispatchVoiceRemoteCommandToTv(cmd)
                }
            }
            return
        }

        when {
            card.channel != null -> {
                closeVoiceAssistant()
                playLiveTvChannel(card.channel)
            }
            card.contentItem != null -> {
                closeVoiceAssistant()
                openContentDetail(card.contentItem)
            }
            !card.folderRawName.isNullOrBlank() -> {
                closeVoiceAssistant()
                selectBottomTab(BottomNavTab.LIVE_TV)
                selectLiveTvCategory(card.folderRawName)
            }
            !card.searchQuery.isNullOrBlank() -> {
                closeVoiceAssistant()
                selectBottomTab(BottomNavTab.DISCOVER)
                searchActiveProvider(card.searchQuery)
            }
        }
    }

    private suspend fun dispatchVoiceRemoteCommandToTv(
        remoteCmd: com.example.falcontv.data.voice.VoiceRemoteCommand
    ) {
        _voiceUiState.value = _voiceUiState.value.copy(
            status = com.example.falcontv.data.voice.VoiceUiStatus.LAN_SENDING,
            statusLabel = "TV'ye gönderiliyor...",
            errorMessage = null
        )
        val result = voiceLanBridge.sendCommandToTv(remoteCmd)
        result.onSuccess { (ackMsg, peer) ->
            _voiceUiState.value = _voiceUiState.value.copy(
                status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                statusLabel = "${peer.deviceName} cihazına gönderildi",
                discoveredTvName = peer.deviceName,
                discoveredTvHost = peer.host,
                replyMessage = ackMsg,
                errorMessage = null
            )
            delay(1_100L)
            if (_voiceUiState.value.status == com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS) {
                closeVoiceAssistant()
            }
        }.onFailure { err ->
            _voiceUiState.value = _voiceUiState.value.copy(
                status = com.example.falcontv.data.voice.VoiceUiStatus.ERROR,
                statusLabel = "TV bağlantısı başarısız",
                errorMessage = err.message ?: com.example.falcontv.data.voice.VoiceLanBridge.TV_UNREACHABLE_MESSAGE
            )
        }
    }

    private suspend fun executeVoiceCommandLocally(
        result: com.example.falcontv.data.voice.VoiceCommandResult
    ) {
        when (result) {
            is com.example.falcontv.data.voice.VoiceCommandResult.OpenChannel -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                    statusLabel = "Yerel eşleşme",
                    replyMessage = result.displayMessage
                )
                closeVoiceAssistant()
                playLiveTvChannel(result.channel)
            }

            is com.example.falcontv.data.voice.VoiceCommandResult.OpenVod -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                    statusLabel = "Yerel eşleşme",
                    replyMessage = result.displayMessage
                )
                closeVoiceAssistant()
                val direct = result.directItem
                if (direct != null) {
                    openContentDetail(direct)
                } else {
                    selectBottomTab(BottomNavTab.HOME)
                    searchActiveProvider(result.query)
                }
            }

            is com.example.falcontv.data.voice.VoiceCommandResult.OpenFolder -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                    statusLabel = "Yerel eşleşme",
                    replyMessage = result.displayMessage
                )
                closeVoiceAssistant()
                selectBottomTab(BottomNavTab.LIVE_TV)
                selectLiveTvCategory(result.rawFolderName)
            }

            is com.example.falcontv.data.voice.VoiceCommandResult.NavigateTab -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                    statusLabel = "Yerel eşleşme",
                    replyMessage = result.displayMessage
                )
                closeVoiceAssistant()
                if (result.tab == BottomNavTab.MY_LIST && result.myListSection != null) {
                    openMyListSection(result.myListSection)
                } else {
                    selectBottomTab(result.tab)
                }
            }

            is com.example.falcontv.data.voice.VoiceCommandResult.PlayerAction -> {
                val executedMsg = performVoicePlayerAction(result.action)
                if (executedMsg != null) {
                    _voiceUiState.value = _voiceUiState.value.copy(
                        status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                        statusLabel = "Yerel eşleşme",
                        replyMessage = executedMsg
                    )
                    closeVoiceAssistant()
                } else {
                    _voiceUiState.value = _voiceUiState.value.copy(
                        status = com.example.falcontv.data.voice.VoiceUiStatus.NO_MATCH,
                        statusLabel = "Aktif oynatma yok",
                        replyMessage = "Bu komut için aktif bir yayın veya devam edilecek içerik bulunamadı."
                    )
                }
            }

            is com.example.falcontv.data.voice.VoiceCommandResult.Recommendations -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.SUCCESS,
                    statusLabel = "Gemini yanıtı",
                    replyTitle = result.title,
                    replyMessage = result.reply,
                    cards = result.cards,
                    errorMessage = null
                )
            }

            else -> applyVoiceTerminalState(result)
        }
    }

    private fun applyVoiceTerminalState(
        result: com.example.falcontv.data.voice.VoiceCommandResult
    ) {
        when (result) {
            is com.example.falcontv.data.voice.VoiceCommandResult.NoMatch -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.NO_MATCH,
                    statusLabel = "Eşleşme bulunamadı",
                    replyMessage = result.reason,
                    errorMessage = null
                )
            }
            is com.example.falcontv.data.voice.VoiceCommandResult.Error -> {
                _voiceUiState.value = _voiceUiState.value.copy(
                    status = com.example.falcontv.data.voice.VoiceUiStatus.ERROR,
                    statusLabel = "Hata",
                    errorMessage = result.message
                )
            }
            else -> Unit
        }
    }

    private fun performVoicePlayerAction(
        action: com.example.falcontv.data.voice.VoicePlayerAction
    ): String? {
        return when (action) {
            com.example.falcontv.data.voice.VoicePlayerAction.NEXT_CHANNEL -> {
                if (_liveTvChannels.value.isEmpty()) return null
                playAdjacentLiveTvChannel(1)
                "Sonraki kanala geçildi."
            }
            com.example.falcontv.data.voice.VoicePlayerAction.PREVIOUS_CHANNEL -> {
                if (_liveTvChannels.value.isEmpty()) return null
                playAdjacentLiveTvChannel(-1)
                "Önceki kanala geçildi."
            }
            com.example.falcontv.data.voice.VoicePlayerAction.CONTINUE_WATCHING -> {
                val visibleList = HiddenContentHelper.filterVisibleContinueWatching(
                    _continueWatchingItems.value,
                    _hiddenItems.value
                )
                val first = visibleList.firstOrNull() ?: return null
                resumeWatchProgress(first)
                "${first.title} devam ettiriliyor."
            }
            com.example.falcontv.data.voice.VoicePlayerAction.MUTE,
            com.example.falcontv.data.voice.VoicePlayerAction.UNMUTE,
            com.example.falcontv.data.voice.VoicePlayerAction.PAUSE,
            com.example.falcontv.data.voice.VoicePlayerAction.RESUME -> {
                _voicePlayerControlEvent.value = com.example.falcontv.data.voice.VoicePlayerControlEvent(
                    nonce = System.currentTimeMillis(),
                    action = action
                )
                when (action) {
                    com.example.falcontv.data.voice.VoicePlayerAction.MUTE -> "Ses kapatıldı."
                    com.example.falcontv.data.voice.VoicePlayerAction.UNMUTE -> "Ses açıldı."
                    com.example.falcontv.data.voice.VoicePlayerAction.PAUSE -> "Oynatma duraklatıldı."
                    else -> "Oynatma devam ediyor."
                }
            }
        }
    }

    private suspend fun searchVodForVoice(query: String): List<ContentItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val localMatches = getAllCatalogItems()
            .let { ProviderContentMatcher.filterAndSortByRelevance(it, trimmed) }
            .let { KidsContentFilter.filterItems(it, isKidsModeActive) }

        val tmdbMatches = try {
            withTimeoutOrNull(4_000L) {
                searchTmdbMultiAsContentItems(trimmed)
            }.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

        val merged = ProviderContentMatcher.mergeGlobalSearchResults(
            tmdbItems = tmdbMatches,
            providerItems = localMatches,
            query = trimmed
        ).let { KidsContentFilter.filterItems(it, isKidsModeActive) }

        merged.take(15)
    }

    private fun enqueueIncomingVoiceRemoteCommand(
        command: com.example.falcontv.data.voice.VoiceRemoteCommand,
        senderName: String
    ): String {
        viewModelScope.launch(Dispatchers.Main) {
            val nowNonce = System.currentTimeMillis()
            when (command.action) {
                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_CHANNEL -> {
                    val channels = _liveTvChannels.value
                    val matched = channels.firstOrNull { it.id == command.channelId && command.channelId.isNotBlank() }
                        ?: com.example.falcontv.data.voice.VoiceCommandRouter.findBestLiveTvChannel(
                            command.channelName.ifBlank { command.transcript },
                            channels
                        )
                    if (matched != null) {
                        playLiveTvChannel(matched)
                        _lastCastReceivedNotice.value = nowNonce to "$senderName: ${matched.name} açıldı"
                    }
                }

                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_VOD -> {
                    val q = command.query.ifBlank { command.transcript }.trim()
                    if (q.length >= 2) {
                        val results = searchVodForVoice(q)
                        val direct = results.firstOrNull()?.takeIf { top ->
                            val topScore = ProviderContentMatcher.scoreSearchRelevance(top, q)
                            val secondScore = results.getOrNull(1)?.let {
                                ProviderContentMatcher.scoreSearchRelevance(it, q)
                            } ?: 0
                            results.size == 1 || (topScore >= 90 && (topScore - secondScore) >= 15)
                        }
                        if (direct != null) {
                            openContentDetail(direct)
                            _lastCastReceivedNotice.value = nowNonce to "$senderName: ${direct.title} açıldı"
                        } else {
                            selectBottomTab(BottomNavTab.HOME)
                            searchActiveProvider(q)
                            _lastCastReceivedNotice.value = nowNonce to "$senderName: \"$q\" aranıyor"
                        }
                    }
                }

                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_OPEN_FOLDER -> {
                    val matched = com.example.falcontv.data.voice.VoiceCommandRouter.findBestLiveTvFolder(
                        command.folder.ifBlank { command.transcript },
                        _liveTvCategories.value,
                        _liveTvFolderRenameMap.value
                    )
                    if (matched != null) {
                        selectBottomTab(BottomNavTab.LIVE_TV)
                        selectLiveTvCategory(matched.first)
                        _lastCastReceivedNotice.value = nowNonce to "$senderName: ${matched.second} açıldı"
                    }
                }

                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_NAVIGATE_TAB -> {
                    val tab = BottomNavTab.values().firstOrNull { it.name.equals(command.tab, ignoreCase = true) }
                    val section = MyListSection.values().firstOrNull {
                        it.name.equals(command.myListSection, ignoreCase = true)
                    }
                    if (tab == BottomNavTab.MY_LIST && section != null) {
                        openMyListSection(section)
                    } else if (tab != null) {
                        selectBottomTab(tab)
                    }
                    _lastCastReceivedNotice.value = nowNonce to "$senderName: Sekme değiştirildi"
                }

                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_PLAYER_ACTION -> {
                    val playerAction = com.example.falcontv.data.voice.VoicePlayerAction.values().firstOrNull {
                        it.name.equals(command.playerAction, ignoreCase = true)
                    }
                    if (playerAction != null) {
                        val msg = performVoicePlayerAction(playerAction)
                        if (msg != null) {
                            _lastCastReceivedNotice.value = nowNonce to "$senderName: $msg"
                        }
                    }
                }

                com.example.falcontv.data.voice.VoiceRemoteCommand.ACTION_TRANSCRIPT -> {
                    val text = command.transcript.trim()
                    if (text.isNotBlank()) {
                        val res = com.example.falcontv.data.voice.VoiceCommandRouter.route(
                            transcript = text,
                            liveTvChannels = _liveTvChannels.value,
                            liveTvCategories = _liveTvCategories.value,
                            folderRenameMap = _liveTvFolderRenameMap.value,
                            isPlayerCurrentlyActive = _playingMedia.value != null,
                            searchVod = { q -> searchVodForVoice(q) }
                        )
                        executeVoiceCommandLocally(res)
                    }
                }
            }
        }
        return "Komut TV'de yürütülüyor."
    }

    override fun onCleared() {
        super.onCleared()
        activeVoiceJob?.cancel()
        cancelDetailSourcePreScan(clearState = true)
        cancelPreExtraction()
        syncManager.stop()
    }
}
