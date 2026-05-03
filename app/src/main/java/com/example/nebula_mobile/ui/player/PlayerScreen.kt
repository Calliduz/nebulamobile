package com.example.nebula_mobile.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.nebula_mobile.BuildConfig
import com.example.nebula_mobile.data.local.PreferenceManager
import com.example.nebula_mobile.data.remote.NebulaApiService
import com.example.nebula_mobile.data.remote.SubtitleDto
import com.example.nebula_mobile.data.remote.EpisodeDetailsDto
import com.example.nebula_mobile.data.remote.MirrorDto
import com.example.nebula_mobile.data.remote.StreamResponse
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val nebulaApi: NebulaApiService,
    val preferenceManager: PreferenceManager,
    val okHttpClient: OkHttpClient
) : ViewModel() {
    private val _uiState = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var activeMirrors: List<MirrorDto> = emptyList()
    private var currentMirrorIndex = 0

    fun addToHistory(movie: NebulaMovie) {
        preferenceManager.addToHistory(movie)
    }

    fun saveProgress(movieId: String, type: String, season: Int?, episode: Int?, position: Long, duration: Long) {
        preferenceManager.saveProgress(movieId, type, season, episode, position, duration)
    }

    fun fetchStream(id: String, type: String, season: Int? = null, episode: Int? = null) {
        viewModelScope.launch {
            _uiState.value = PlayerUiState.Loading
            try {
                val response = nebulaApi.getStream(id, type, season, episode)
                
                // Collect all mirrors and subtitles
                val mirrors = response.mirrors ?: emptyList()
                activeMirrors = if (mirrors.isEmpty() && response.streamUrl != null) {
                    listOf(MirrorDto(response.streamUrl, response.source ?: "Default", response.qualityTag, response.subtitles))
                } else {
                    mirrors
                }
                
                currentMirrorIndex = 0
                if (activeMirrors.isNotEmpty()) {
                    loadMirror(currentMirrorIndex)
                } else {
                    _uiState.value = PlayerUiState.Error("No stream sources found")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = PlayerUiState.Error(e.message ?: "Failed to fetch stream")
            }
        }
    }

    fun switchMirror() {
        if (currentMirrorIndex < activeMirrors.size - 1) {
            currentMirrorIndex++
            loadMirror(currentMirrorIndex)
        } else {
            // Cycle back or show error
            _uiState.value = PlayerUiState.Error("All mirrors failed. Connection terminated.")
        }
    }

    private fun loadMirror(index: Int) {
        val mirror = activeMirrors[index]
        var finalUrl = mirror.url
        val apiBase = BuildConfig.API_BASE_URL.removeSuffix("/").removeSuffix("/api")
        
        if (finalUrl.startsWith("http")) {
            if (!finalUrl.contains("/api/proxy/")) {
                finalUrl = "$apiBase/api/proxy/stream?url=${java.net.URLEncoder.encode(finalUrl, "UTF-8")}"
            }
        } else {
            finalUrl = "$apiBase$finalUrl"
        }
        
        val subtitles = mirror.subtitles?.map { sub ->
            var subUrl = sub.url
            if (subUrl.startsWith("http")) {
                if (!subUrl.contains("/api/proxy/")) {
                    subUrl = "$apiBase/api/proxy/subtitle?url=${java.net.URLEncoder.encode(subUrl, "UTF-8")}"
                }
            } else {
                subUrl = "$apiBase$subUrl"
            }
            sub.copy(url = subUrl)
        } ?: emptyList()
        
        _uiState.value = PlayerUiState.Success(
            streamUrl = finalUrl,
            subtitles = subtitles,
            source = mirror.source,
            quality = mirror.quality ?: "Auto",
            mirrorIndex = index,
            totalMirrors = activeMirrors.size,
            episodes = episodes
        )
    }

    private var episodes: List<EpisodeDetailsDto> = emptyList()

    fun fetchEpisodes(id: String, seasonNum: Int) {
        viewModelScope.launch {
            try {
                // Try to get full details first (for titles/images)
                try {
                    val response = nebulaApi.getSeasonDetails(id, seasonNum)
                    episodes = response.episodes ?: emptyList()
                } catch (e: Exception) {
                    android.util.Log.w("PlayerViewModel", "Season details 404 or failed, falling back to basic list: ${e.message}")
                    // Fallback to basic list from TV details (like the website does)
                    try {
                        val tvResponse = nebulaApi.getTvDetails(id)
                        val season = tvResponse.seasons.find { it.season_number == seasonNum }
                        if (season != null && (season.episode_count ?: 0) > 0) {
                            episodes = List(season.episode_count ?: 0) { i ->
                                EpisodeDetailsDto(
                                    episode_number = i + 1,
                                    name = "Episode ${i + 1}",
                                    overview = null,
                                    still_path = null
                                )
                            }
                        }
                    } catch (innerE: Exception) {
                        android.util.Log.e("PlayerViewModel", "TV details fallback failed: ${innerE.message}")
                    }
                }
                
                // If we are already in Success state, update it
                val current = _uiState.value
                if (current is PlayerUiState.Success) {
                    _uiState.value = current.copy(episodes = episodes)
                }
            } catch (e: Exception) {
                android.util.Log.e("PlayerViewModel", "Failed to fetch episodes: ${e.message}")
            }
        }
    }
}

sealed class PlayerUiState {
    object Loading : PlayerUiState()
    data class Success(
        val streamUrl: String, 
        val subtitles: List<SubtitleDto>,
        val source: String,
        val quality: String,
        val mirrorIndex: Int,
        val totalMirrors: Int,
        val episodes: List<EpisodeDetailsDto> = emptyList()
    ) : PlayerUiState()
    data class Error(val message: String) : PlayerUiState()
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    id: String,
    type: String,
    season: Int?,
    episode: Int?,
    logoUrl: String? = null,
    viewModel: PlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsState()
    
    var isBuffering by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isControllerVisible by remember { mutableStateOf(true) }
    
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodesDialog by remember { mutableStateOf(false) }
    
    var currentTracks by remember { mutableStateOf<Tracks?>(null) }
    var selectedSubtitleUrl by remember { mutableStateOf<String?>(null) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }

    var playbackPosition by remember { mutableStateOf(0L) }
    var videoDuration by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableStateOf(0L) }

    val isAnyDialogOpen = showSubtitleDialog || showQualityDialog || showSpeedDialog || showEpisodesDialog

    // Auto-hide controls timer
    LaunchedEffect(isControllerVisible, isPlaying, isAnyDialogOpen) {
        if (isControllerVisible && isPlaying && !isAnyDialogOpen) {
            delay(5000)
            isControllerVisible = false
        }
    }

    // Watchdog State
    var lastPosition by remember { mutableStateOf(-1L) }
    var stallCount by remember { mutableStateOf(0) }

    LaunchedEffect(id, season, episode) {
        viewModel.fetchStream(id, type, season, episode)
        if (type == "tv" && season != null) {
            viewModel.fetchEpisodes(id, season)
        }
    }

    val exoPlayer = remember {
        val dataSourceFactory = OkHttpDataSource.Factory(viewModel.okHttpClient)
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .setDefaultRequestProperties(mapOf(
                "Referer" to "https://nebula.clev.studio/",
                "Origin" to "https://nebula.clev.studio"
            ))

        val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                1500,   // minBufferMs: Just 1.5 seconds to start playback
                30000,  // maxBufferMs: 30 seconds max
                1000,   // bufferForPlaybackMs: Play as soon as we have 1 second
                1500    // bufferForPlaybackAfterRebufferMs: Resume quickly after stall
            )
            .setPrioritizeTimeOverSizeThresholds(true) // Aggressively fetch based on time
            .build()

        val apiBase = BuildConfig.API_BASE_URL.removeSuffix("/").removeSuffix("/api")
        
        val resolvingDataSourceFactory = androidx.media3.datasource.ResolvingDataSource.Factory(
            dataSourceFactory,
            object : androidx.media3.datasource.ResolvingDataSource.Resolver {
                private var lastManifestCdnBase: String? = null

                override fun resolveDataSpec(dataSpec: androidx.media3.datasource.DataSpec): androidx.media3.datasource.DataSpec {
                    val urlStr = dataSpec.uri.toString()
                    
                    // If it's the manifest request itself, extract the CDN base for future relative segments
                    if (urlStr.contains("/api/proxy/stream")) {
                        try {
                            val uri = android.net.Uri.parse(urlStr)
                            val originalUrl = uri.getQueryParameter("url")
                            if (originalUrl != null) {
                                val originalUri = android.net.Uri.parse(originalUrl)
                                lastManifestCdnBase = "${originalUri.scheme}://${originalUri.host}${originalUri.path?.substringBeforeLast("/", "")}/"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("PlayerScreen", "Error extracting CDN base: ${e.message}")
                        }
                    }

                    // If it's already proxied correctly via our /api/proxy endpoint, let it through
                    if (urlStr.contains("/api/proxy/segment") || urlStr.contains("/api/proxy/stream") || urlStr.contains("/api/proxy/subtitle")) {
                        return dataSpec
                    }
                    
                    // Check if this is a relative URL resolved against our proxy domain (common if backend rewrite fails)
                    // e.g. https://api.clev.studio/proxy/file2/...
                    var finalUrlStr = urlStr
                    if (urlStr.contains("api.clev.studio/proxy/") && !urlStr.contains("/api/proxy/")) {
                        val pathAfterDomain = urlStr.substringAfter("api.clev.studio")
                        if (lastManifestCdnBase != null) {
                            // Re-resolve against the actual CDN base
                            finalUrlStr = if (pathAfterDomain.startsWith("/")) {
                                // Domain-relative: need the CDN origin
                                val origin = android.net.Uri.parse(lastManifestCdnBase!!).let { "${it.scheme}://${it.host}" }
                                "$origin$pathAfterDomain"
                            } else {
                                // Path-relative
                                "$lastManifestCdnBase$pathAfterDomain"
                            }
                            android.util.Log.i("PlayerScreen", "Fixed mis-resolved relative path: $urlStr -> $finalUrlStr")
                        }
                    }

                    // Otherwise, intercept and forcefully route through our proxy, mimicking the web client's xhrSetup.
                    val proxyEndpoint = if (finalUrlStr.contains(".m3u8") || finalUrlStr.contains("m3u8")) {
                        "/api/proxy/stream"
                    } else {
                        "/api/proxy/segment"
                    }
                    
                    val proxiedUri = android.net.Uri.parse("$apiBase$proxyEndpoint?url=${java.net.URLEncoder.encode(finalUrlStr, "UTF-8")}")
                    return dataSpec.buildUpon().setUri(proxiedUri).build()
                }
            }
        )

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(resolvingDataSourceFactory)
                    .setDataSourceFactory(resolvingDataSourceFactory)
            )
            .build().apply {
                addListener(object : androidx.media3.common.Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        isBuffering = (state == androidx.media3.common.Player.STATE_BUFFERING)
                        if (state == androidx.media3.common.Player.STATE_READY) {
                            videoDuration = this@apply.duration.coerceAtLeast(0L)
                            // Auto-play when ready
                            this@apply.play()
                        }
                    }
                    
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        currentTracks = tracks
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("PlayerScreen", "ExoPlayer Error: ${error.message}", error)
                        // Trigger mirror switch on fatal error
                        viewModel.switchMirror()
                    }
                })
            }
    }

    // Progress Polling
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                playbackPosition = exoPlayer.currentPosition
                delay(1000)
            }
        }
    }

    // Save progress periodically
    var playerIsPlaying by remember { mutableStateOf(false) }
    
    DisposableEffect(exoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playerIsPlaying = isPlaying
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(playerIsPlaying) {
        if (playerIsPlaying) {
            while (true) {
                delay(5000)
                val pos = exoPlayer.currentPosition
                val dur = exoPlayer.duration
                
                // 1. Save Progress
                if (dur > 0) {
                    viewModel.saveProgress(id, type, season, episode, pos, dur)
                }

                // 2. Watchdog Logic: Detect stall if playing but position hasn't moved
                if (pos == lastPosition && pos > 0 && isBuffering) {
                    stallCount++
                    if (stallCount >= 2) { // 10 seconds of stall
                        android.util.Log.w("PlayerScreen", "Watchdog: Playback stalled. Re-preparing...")
                        exoPlayer.prepare() // Refresh buffer
                        stallCount = 0
                    }
                } else {
                    stallCount = 0
                }
                lastPosition = pos
            }
        }
    }

    // Auto-select English subtitle URL initially
    LaunchedEffect(uiState) {
        val state = uiState
        if (state is PlayerUiState.Success && selectedSubtitleUrl == null) {
            val englishSub = state.subtitles.find { sub ->
                val lang = (sub.lang ?: sub.language ?: "").lowercase()
                lang == "en" || lang == "eng" || sub.label?.lowercase()?.contains("english") == true
            }
            selectedSubtitleUrl = englishSub?.url
        }
    }

    // Load/Update MediaItem when stream or subtitle selection changes
    LaunchedEffect(uiState, selectedSubtitleUrl) {
        val state = uiState
        if (state is PlayerUiState.Success) {
            val currentMediaItem = exoPlayer.currentMediaItem
            val currentUri = currentMediaItem?.localConfiguration?.uri?.toString()
            val streamChanged = currentUri != state.streamUrl
            
            // Check if we already have the correct subtitle track loaded
            val loadedSubIds = currentMediaItem?.localConfiguration?.subtitleConfigurations?.map { it.id } ?: emptyList()
            val subNeedsUpdate = selectedSubtitleUrl != null && !loadedSubIds.contains(selectedSubtitleUrl)
            val subRemoved = selectedSubtitleUrl == null && loadedSubIds.isNotEmpty()

            if (streamChanged || subNeedsUpdate || subRemoved) {
                val currentPos = exoPlayer.currentPosition
                val playWhenReady = exoPlayer.playWhenReady
                
                val mediaItemBuilder = MediaItem.Builder()
                    .setUri(state.streamUrl)
                    .setMimeType(MimeTypes.APPLICATION_M3U8)

                // LAZY LOADING: Only add the ONE selected subtitle track to prevent massive buffering
                if (selectedSubtitleUrl != null) {
                    val sub = state.subtitles.find { it.url == selectedSubtitleUrl }
                    if (sub != null) {
                        val subConfig = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(sub.url))
                            .setMimeType(MimeTypes.TEXT_VTT)
                            .setLanguage(sub.lang ?: sub.language)
                            .setLabel(sub.label)
                            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                            .setId(sub.url)
                            .build()
                        mediaItemBuilder.setSubtitleConfigurations(listOf(subConfig))
                    }
                }
                
                val newMediaItem = mediaItemBuilder.build()
                
                if (streamChanged) {
                    exoPlayer.setMediaItem(newMediaItem)
                    // Resume from saved progress or current pos
                    val savedProgress = viewModel.preferenceManager.getProgress(id, type, season, episode)
                    if (savedProgress != null && currentPos == 0L) {
                        exoPlayer.seekTo(savedProgress.position)
                    } else if (currentPos > 0) {
                        exoPlayer.seekTo(currentPos)
                    }
                    exoPlayer.prepare()
                } else {
                    // Just updating subtitles - preserve position and don't re-prepare if already playing
                    exoPlayer.setMediaItem(newMediaItem, false)
                }
                
                exoPlayer.playWhenReady = playWhenReady
                exoPlayer.setPlaybackSpeed(playbackSpeed)
            }
        }
    }

    DisposableEffect(Unit) {
        // Force landscape on entry - use SENSOR_LANDSCAPE for better compatibility
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        onDispose {
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, true)
                WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }


    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when (val state = uiState) {
            is PlayerUiState.Loading -> {
                PulsingLogo(logoUrl = logoUrl, modifier = Modifier.align(Alignment.Center))
            }
            is PlayerUiState.Error -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "Stream Offline - Data corupted or link severed", color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Code: 404", color = Color.Red, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Button(
                            onClick = { viewModel.fetchStream(id, type, season, episode) },
                            colors = ButtonDefaults.buttonColors(containerColor = NebulaCyan)
                        ) {
                            Text("RETRY", color = Obsidian, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { activity?.onBackPressed() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text("ABORT", color = Color.White)
                        }
                    }
                }
            }
            is PlayerUiState.Success -> {
                // Auto-select English subtitle initially when tracks are first loaded
                LaunchedEffect(currentTracks) {
                    if (currentTracks != null && selectedSubtitleUrl == null) {
                        val trackGroups = currentTracks!!.groups
                        var bestMatchGroup: Tracks.Group? = null
                        var bestMatchIndex = -1
                        
                        for (i in 0 until trackGroups.size) {
                            val group = trackGroups[i]
                            if (group.type == C.TRACK_TYPE_TEXT) {
                                for (j in 0 until group.length) {
                                    val format = group.getTrackFormat(j)
                                    val lang = format.language?.lowercase() ?: ""
                                    val label = format.label?.lowercase() ?: ""
                                    if (lang.contains("en") || label.contains("english")) {
                                        bestMatchGroup = group
                                        bestMatchIndex = j
                                        break
                                    }
                                }
                            }
                            if (bestMatchIndex != -1) break
                        }
                        
                        if (bestMatchGroup != null) {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setOverrideForType(TrackSelectionOverride(bestMatchGroup.mediaTrackGroup, bestMatchIndex))
                                .build()
                            // Also update selectedSubtitleUrl for UI sync if needed
                            // Note: we might need a way to map track to URL if UI depends on it
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { 
                            if (!isAnyDialogOpen) {
                                isControllerVisible = !isControllerVisible 
                            }
                        }
                ) {
                    AndroidView(
                        factory = {
                            PlayerView(context).apply {
                                player = exoPlayer
                                useController = false 
                                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                
                // Custom controls synced with native visibility
                AnimatedVisibility(
                    visible = isControllerVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { activity?.onBackPressed() },
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (type == "tv" && state.episodes.isNotEmpty()) {
                                IconButton(
                                    onClick = { showEpisodesDialog = true },
                                    modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape)
                                ) {
                                    Icon(Icons.Default.VideoLibrary, contentDescription = "Episodes", tint = Color.White)
                                }
                            }

                            IconButton(
                                onClick = { showSpeedDialog = true },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape)
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = "Speed", tint = Color.White)
                            }

                            IconButton(
                                onClick = { showSubtitleDialog = true },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape)
                            ) {
                                Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                            }
                            
                            IconButton(
                                onClick = { showQualityDialog = true },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Quality", tint = Color.White)
                            }
                        }
                    }
                }
                
                // Source/Mirror Indicator (Netflix-style)
                AnimatedVisibility(
                    visible = isControllerVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 100.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "SOURCE: ${state.source} | MIRROR: ${state.mirrorIndex + 1}/${state.totalMirrors} | ${state.quality}",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // CENTER CONTROLS (Play/Pause, Seek)
                AnimatedVisibility(
                    visible = isControllerVisible,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(48.dp)
                    ) {
                        IconButton(
                            onClick = { exoPlayer.seekTo(exoPlayer.currentPosition - 10000) },
                            modifier = Modifier.size(56.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }

                        IconButton(
                            onClick = { 
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier.size(80.dp).background(NebulaCyan.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        IconButton(
                            onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10000) },
                            modifier = Modifier.size(56.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }

                // BOTTOM CONTROLS (Seek Bar)
                AnimatedVisibility(
                    visible = isControllerVisible,
                    enter = slideInVertically(initialOffsetY = { h -> h }),
                    exit = slideOutVertically(targetOffsetY = { h -> h }),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = 48.dp, end = 48.dp, bottom = 48.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTime(if (isDraggingSlider) dragPosition else playbackPosition),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatTime(videoDuration),
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 12.sp
                            )
                        }
                        Slider(
                            value = if (isDraggingSlider) dragPosition.toFloat() else (if (videoDuration > 0) playbackPosition.toFloat() else 0f),
                            onValueChange = { 
                                isDraggingSlider = true
                                dragPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                exoPlayer.seekTo(dragPosition)
                            },
                            valueRange = 0f..(videoDuration.toFloat().coerceAtLeast(1f)),
                            colors = SliderDefaults.colors(
                                thumbColor = NebulaCyan,
                                activeTrackColor = NebulaCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.height(24.dp) // Thinner touch target visually
                        )
                    }
                }
            }
        }

        // BUFFERING OVERLAY - Placed at the end to be on top of everything
        if (isBuffering && uiState is PlayerUiState.Success) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
            ) {
                PulsingLogo(logoUrl = logoUrl, modifier = Modifier.align(Alignment.Center))
            }
        }

        if (showSubtitleDialog && uiState is PlayerUiState.Success) {
            val state = uiState as PlayerUiState.Success
            SubtitleSelectionDialog(
                subtitles = state.subtitles,
                selectedUrl = selectedSubtitleUrl,
                onDismiss = { showSubtitleDialog = false },
                onSubtitleSelected = { url ->
                    selectedSubtitleUrl = url
                    // The LaunchedEffect above will handle injecting the new track into the player
                    showSubtitleDialog = false
                }
            )
        }

        if (showQualityDialog && currentTracks != null) {
            QualitySelectionDialog(
                tracks = currentTracks!!,
                onDismiss = { showQualityDialog = false },
                onQualitySelected = { group, trackIndex ->
                    if (group == null) {
                        // Clear overrides for Auto
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                            .build()
                    } else {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setOverrideForType(TrackSelectionOverride(group, trackIndex))
                            .build()
                    }
                    showQualityDialog = false
                }
            )
        }

        if (showSpeedDialog) {
            SpeedSelectionDialog(
                currentSpeed = playbackSpeed,
                onDismiss = { showSpeedDialog = false },
                onSpeedSelected = { speed ->
                    playbackSpeed = speed
                    exoPlayer.setPlaybackSpeed(speed)
                    showSpeedDialog = false
                }
            )
        }

        if (showEpisodesDialog && uiState is PlayerUiState.Success) {
            val state = uiState as PlayerUiState.Success
            EpisodeSelectionDialog(
                episodes = state.episodes,
                currentEpisode = episode ?: 1,
                onDismiss = { showEpisodesDialog = false },
                onEpisodeSelected = { epNum ->
                    showEpisodesDialog = false
                    viewModel.fetchStream(id, type, season, epNum)
                }
            )
        }
    }
}

@Composable
fun EpisodeSelectionDialog(
    episodes: List<EpisodeDetailsDto>,
    currentEpisode: Int,
    onDismiss: () -> Unit,
    onEpisodeSelected: (Int) -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 500.dp),
            color = Obsidian.copy(alpha = 0.98f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Episodes",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(episodes) { ep ->
                        val epNum = ep.episode_number
                        val isSelected = epNum == currentEpisode
                        Surface(
                            onClick = { onEpisodeSelected(epNum) },
                            color = if (isSelected) NebulaCyan.copy(alpha = 0.15f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(if (isSelected) NebulaCyan else Color.White.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = epNum.toString(),
                                        color = if (isSelected) Obsidian else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = ep.name ?: "Episode $epNum",
                                        color = if (isSelected) NebulaCyan else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (ep.overview != null) {
                                        Text(
                                            text = ep.overview,
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedSelectionDialog(
    currentSpeed: Float,
    onDismiss: () -> Unit,
    onSpeedSelected: (Float) -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 400.dp),
            color = Obsidian.copy(alpha = 0.98f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Playback Speed",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    items(speeds) { speed ->
                        SubtitleItem(
                            label = "${speed}x",
                            isSelected = speed == currentSpeed,
                            onClick = { onSpeedSelected(speed) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PulsingLogo(logoUrl: String? = null, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!logoUrl.isNullOrEmpty()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                modifier = Modifier
                    .height(120.dp)
                    .fillMaxWidth(0.6f)
                    .scale(scale)
                    .alpha(alpha),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = "NEBULA",
                color = NebulaCyan,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Buffering Signal...",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.alpha(alpha)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            color = NebulaCyan,
            trackColor = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.width(140.dp).height(2.dp)
        )
    }
}

private val langMap = mapOf(
    "en" to "English", "eng" to "English",
    "zh" to "Chinese", "zho" to "Chinese", "cmn" to "Mandarin Chinese",
    "hu" to "Hungarian", "hun" to "Hungarian",
    "pob" to "Portuguese (Brazil)", "pt-br" to "Portuguese (Brazil)", "pt" to "Portuguese", "por" to "Portuguese",
    "es" to "Spanish", "spa" to "Spanish",
    "fr" to "French", "fra" to "French", "fre" to "French",
    "de" to "German", "deu" to "German", "ger" to "German",
    "it" to "Italian", "ita" to "Italian",
    "ja" to "Japanese", "jpn" to "Japanese",
    "ko" to "Korean", "kor" to "Korean",
    "ru" to "Russian", "rus" to "Russian",
    "ar" to "Arabic", "ara" to "Arabic",
    "hi" to "Hindi", "hin" to "Hindi",
    "bn" to "Bengali", "ben" to "Bengali",
    "pa" to "Punjabi", "pan" to "Punjabi",
    "jv" to "Javanese", "jav" to "Javanese",
    "ms" to "Malay", "msa" to "Malay",
    "vi" to "Vietnamese", "vie" to "Vietnamese",
    "tr" to "Turkish", "tur" to "Turkish",
    "tl" to "Tagalog", "tgl" to "Tagalog",
    "nn" to "Norwegian", "nor" to "Norwegian", "nb" to "Norwegian Bokmål", "nob" to "Norwegian Bokmål",
    "sv" to "Swedish", "swe" to "Swedish",
    "da" to "Danish", "dan" to "Danish",
    "nl" to "Dutch", "nld" to "Dutch",
    "pl" to "Polish", "pol" to "Polish",
    "uk" to "Ukrainian", "ukr" to "Ukrainian",
    "el" to "Greek", "ell" to "Greek",
    "cs" to "Czech", "ces" to "Czech",
    "sk" to "Slovak", "slk" to "Slovak",
    "ro" to "Romanian", "ron" to "Romanian",
    "hr" to "Croatian", "hrv" to "Croatian",
    "sr" to "Serbian", "srp" to "Serbian",
    "bg" to "Bulgarian", "bul" to "Bulgarian",
    "sl" to "Slovenian", "slv" to "Slovenian",
    "fi" to "Finnish", "fin" to "Finnish",
    "th" to "Thai", "tha" to "Thai",
    "id" to "Indonesian", "ind" to "Indonesian",
    "ph" to "Filipino", "fil" to "Filipino",
    "my" to "Burmese", "mya" to "Burmese",
    "km" to "Khmer", "khm" to "Khmer",
    "ta" to "Tamil", "tam" to "Tamil",
    "te" to "Telugu", "tel" to "Telugu",
    "kn" to "Kannada", "kan" to "Kannada",
    "ml" to "Malayalam", "mal" to "Malayalam",
    "ur" to "Urdu", "urd" to "Urdu",
    "fa" to "Persian", "fas" to "Persian",
    "he" to "Hebrew", "heb" to "Hebrew",
    "so" to "Somali", "som" to "Somali",
    "sw" to "Swahili", "swa" to "Swahili",
    "zu" to "Zulu", "zul" to "Zulu",
    "xh" to "Xhosa", "xho" to "Xhosa",
    "af" to "Afrikaans", "afr" to "Afrikaans"
)

@Composable
fun SubtitleSelectionDialog(
    subtitles: List<SubtitleDto>,
    selectedUrl: String?,
    onDismiss: () -> Unit,
    onSubtitleSelected: (String?) -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 400.dp),
            color = Obsidian.copy(alpha = 0.98f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Subtitles",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                val sortedSubtitles = remember(subtitles) {
                    val englishSubs = mutableListOf<SubtitleDto>()
                    val otherSubs = mutableListOf<SubtitleDto>()

                    subtitles.forEach { sub ->
                        val langCode = (sub.lang ?: sub.language ?: "").lowercase().trim()
                        val mappedName = sub.label?.takeIf { it.isNotBlank() }
                            ?: langMap[langCode]
                            ?: sub.language?.takeIf { it.isNotBlank() }
                            ?: langCode.takeIf { it.isNotBlank() }
                            ?: "Auto-Detected"
                        
                        val isEnglish = langCode.startsWith("en") || mappedName.contains("English", ignoreCase = true)
                        if (isEnglish) englishSubs.add(sub) else otherSubs.add(sub)
                    }

                    fun processGroup(group: List<SubtitleDto>): List<Triple<SubtitleDto, String, String?>> {
                        val vidlink = group.filter { it.url.contains("vidlink", ignoreCase = true) }
                        val external = group.filter { !it.url.contains("vidlink", ignoreCase = true) }

                        val processed = mutableListOf<Triple<SubtitleDto, String, String?>>()
                        val vidCount = mutableMapOf<String, Int>()
                        val extCount = mutableMapOf<String, Int>()

                        vidlink.forEach { sub ->
                            val lang = (sub.lang ?: sub.language ?: "unk").lowercase().trim()
                            val count = (vidCount[lang] ?: 0) + 1
                            vidCount[lang] = count
                            
                            val isEnglish = lang.startsWith("en") || (sub.label ?: "").contains("English", ignoreCase = true)
                            var baseName = sub.label?.takeIf { it.isNotBlank() } ?: langMap[lang] ?: sub.language ?: lang
                            if (isEnglish) baseName = "English"

                            val suffix = if (count > 1) " #$count" else ""
                            processed.add(Triple(sub, "$baseName$suffix", "VIDLINK"))
                        }

                        external.forEach { sub ->
                            val lang = (sub.lang ?: sub.language ?: "unk").lowercase().trim()
                            val count = (extCount[lang] ?: 0) + 1
                            if (count <= 3) {
                                extCount[lang] = count
                                val baseName = sub.label?.takeIf { it.isNotBlank() } ?: langMap[lang] ?: sub.language ?: lang
                                val source = if (sub.url.contains("opensub", ignoreCase = true)) "OPENSUBTITLES" else "EXTERNAL"
                                processed.add(Triple(sub, "$baseName #$count", source))
                            }
                        }
                        return processed
                    }

                    processGroup(englishSubs) + processGroup(otherSubs)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        SubtitleItem(
                            label = "Off",
                            isSelected = selectedUrl == null,
                            onClick = { onSubtitleSelected(null) }
                        )
                    }
                    items(sortedSubtitles) { (sub, mappedName, sourceBadge) ->
                        SubtitleItem(
                            label = mappedName,
                            isSelected = sub.url == selectedUrl,
                            badge = sourceBadge,
                            onClick = { onSubtitleSelected(sub.url) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitleItem(
    label: String,
    isSelected: Boolean,
    badge: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) NebulaCyan.copy(alpha = 0.15f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isSelected) Icons.Default.Check else Icons.Default.Subtitles,
                contentDescription = null,
                tint = if (isSelected) NebulaCyan else Color.White.copy(alpha = 0.3f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = label,
                color = if (isSelected) NebulaCyan else Color.White,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            
            if (badge != null) {
                Surface(
                    color = if (isSelected) NebulaCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, if (isSelected) NebulaCyan.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f))
                ) {
                    Text(
                        text = badge,
                        color = if (isSelected) NebulaCyan else Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun QualitySelectionDialog(
    tracks: Tracks,
    onDismiss: () -> Unit,
    onQualitySelected: (androidx.media3.common.TrackGroup?, Int) -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 400.dp),
            color = Obsidian.copy(alpha = 0.98f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Video Quality",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
                    
                    item {
                        SubtitleItem(
                            label = "Auto",
                            isSelected = !tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected },
                            onClick = { onQualitySelected(null, -1) }
                        )
                    }

                    videoGroups.forEach { group ->
                        for (i in 0 until group.mediaTrackGroup.length) {
                            if (group.isTrackSupported(i)) {
                                val format = group.mediaTrackGroup.getFormat(i)
                                val label = "${format.height}p"
                                
                                item {
                                    SubtitleItem(
                                        label = label,
                                        isSelected = group.isTrackSelected(i),
                                        onClick = { onQualitySelected(group.mediaTrackGroup, i) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
