package com.example.vinylplayer.p9cd2c29c.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat

import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.data.source.NetEaseLyricFetcher
import com.example.vinylplayer.p9cd2c29c.data.source.ParsedLrcLine
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerCandidate
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerScanResult
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.MusicSourceSpec
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylTrack
import com.example.vinylplayer.p9cd2c29c.platform.MusicNotificationListenerService
import com.example.vinylplayer.p9cd2c29c.platform.NotificationLyricPayload
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

class AndroidMediaSessionRepository(
    private val appContext: Context?,
    private val fallbackDelegate: FakeVinylDeckRepository = FakeVinylDeckRepository(),
) : VinylDeckRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val mainHandler = Handler(Looper.getMainLooper())
    private var onSessionChangedCallback: (() -> Unit)? = null

    // Controller callback tracking
    private var registeredController: MediaController? = null
    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            mainHandler.post { onSessionChangedCallback?.invoke() }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            mainHandler.post { onSessionChangedCallback?.invoke() }
        }

        override fun onSessionDestroyed() {
            registeredController = null
            mainHandler.post { onSessionChangedCallback?.invoke() }
        }
    }

    // Web Lyric Fetcher & In-memory cache
    private val webLyricFetcher = NetEaseLyricFetcher()
    private var cachedTrackKey: String = ""
    private var cachedLrcLines: List<ParsedLrcLine> = emptyList()
    private var lastObservedNotificationTitle: String = ""

    init {
        // Observe metadata changes from MusicNotificationListenerService (for cover art / session triggers)
        repositoryScope.launch {
            MusicNotificationListenerService.latestLyricPayload.collect { payload ->
                if (payload != null) {
                    processNotificationLyric(payload)
                }
            }
        }

        // Register active sessions changed listener with MediaSessionManager
        appContext?.let { ctx ->
            runCatching {
                val sm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                val comp = MusicNotificationListenerService.componentName(ctx)
                sm?.addOnActiveSessionsChangedListener({ _ ->
                    mainHandler.post { onSessionChangedCallback?.invoke() }
                }, comp, mainHandler)
            }
        }
    }

    override fun setOnSessionChangedListener(listener: (() -> Unit)?) {
        this.onSessionChangedCallback = listener
    }

    private fun processNotificationLyric(payload: NotificationLyricPayload) {
        var needsRefresh = false
        if (payload.title.isNotBlank() && payload.title != lastObservedNotificationTitle) {
            lastObservedNotificationTitle = payload.title
            needsRefresh = true
        }
        if (payload.coverBitmap != null) {
            needsRefresh = true
        }
        if (needsRefresh) {
            mainHandler.post { onSessionChangedCallback?.invoke() }
        }
    }

    override fun getSupportedSources(): List<MusicSourceSpec> = fallbackDelegate.getSupportedSources()

    override fun inspectInstalledMusicApps(): InstalledPlayerScanResult {
        val context = appContext ?: return fallbackDelegate.inspectInstalledMusicApps()
        val (defaultFallbackPkg, configuredCandidates) = loadConfiguredPlayersFromJson(context)
        val pm = context.packageManager

        val discoveredInstalled = linkedMapOf<String, InstalledPlayerCandidate>()

        // 1. Check which configured players are actually installed on the device
        for (candidate in configuredCandidates) {
            val installed = runCatching {
                pm.getLaunchIntentForPackage(candidate.packageName) != null
            }.getOrDefault(false)
            if (installed) {
                discoveredInstalled[candidate.packageName] = candidate.copy(
                    isInstalled = true,
                    fromConfigFallback = false,
                )
            }
        }

        // 2. Also query standard Android music player intents to discover any other installed music app
        runCatching {
            val musicIntents = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC),
                Intent("android.intent.action.MUSIC_PLAYER"),
                Intent(Intent.ACTION_MEDIA_BUTTON),
            )
            for (intent in musicIntents) {
                val resolves = pm.queryIntentActivities(intent, 0)
                for (resolve in resolves) {
                    val pkg = resolve.activityInfo?.packageName ?: continue
                    if (pkg == context.packageName || pkg.startsWith("com.android.")) continue
                    if (pkg !in discoveredInstalled && pm.getLaunchIntentForPackage(pkg) != null) {
                        val label = resolve.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                        discoveredInstalled[pkg] = InstalledPlayerCandidate(
                            sourceId = pkg.substringAfterLast('.'),
                            displayName = label,
                            packageName = pkg,
                            isInstalled = true,
                            fromConfigFallback = false,
                        )
                    }
                }
            }
        }

        return if (discoveredInstalled.isNotEmpty()) {
            InstalledPlayerScanResult(
                installedOnlyMode = true,
                defaultFallbackPackage = defaultFallbackPkg,
                statusSummary = "已读取本机安装的音乐播放器列表（仅展示已安装的 ${discoveredInstalled.size} 款播放器）",
                candidates = discoveredInstalled.values.toList(),
            )
        } else {
            val fallbackCandidates = configuredCandidates.map {
                it.copy(isInstalled = false, fromConfigFallback = true)
            }
            InstalledPlayerScanResult(
                installedOnlyMode = false,
                defaultFallbackPackage = defaultFallbackPkg,
                statusSummary = "未读取到本机已安装播放器列表 · 已回退使用 music_players_config.json 预设启动项 ($defaultFallbackPkg)",
                candidates = fallbackCandidates,
            )
        }
    }

    private val defaultEmptyTrack = VinylTrack(
        title = "无歌曲",
        artist = "未播放",
        album = "",
        elapsed = "00:00 / 00:00",
        coverHue = "#C85A32",
        avrcpLine = "",
        lyrics = emptyList(),
    )

    override fun getCatalogTracks(): List<VinylTrack> {
        val context = appContext ?: return fallbackDelegate.getCatalogTracks()
        val controller = findActiveController(context, null)
            ?: return fallbackDelegate.getCatalogTracks()
        attachControllerCallback(controller)
        val liveTrack = buildLiveTrackFromController(
            controller = controller,
            fallbackTrack = fallbackDelegate.getCatalogTracks().firstOrNull() ?: defaultEmptyTrack,
        )
        return listOf(liveTrack)
    }

    override fun getDataCaseSnapshot(caseId: String): DeckDataCaseSnapshot {
        return fallbackDelegate.getDataCaseSnapshot(caseId)
    }

    override fun syncActiveSession(selectedSourceIndex: Int): DeckDataCaseSnapshot {
        val base = fallbackDelegate.syncActiveSession(selectedSourceIndex)
        val realPermGranted = checkNotificationListenerAccess()
        val context = appContext ?: return base.copy(permissionGranted = realPermGranted)
        val controller = findActiveController(context, selectedSourceIndex) ?: return base.copy(
            permissionGranted = realPermGranted,
            systemVolume = readSystemVolumePercent(),
        )

        attachControllerCallback(controller)

        val playbackState = controller.playbackState
        val playing = playbackState?.state == PlaybackState.STATE_PLAYING ||
            playbackState?.state == PlaybackState.STATE_BUFFERING
        val liveTrack = buildLiveTrackFromController(
            controller = controller,
            fallbackTrack = base.tracks.firstOrNull() ?: defaultEmptyTrack,
        )

        val isQqMusic = controller.packageName == MusicNotificationListenerService.QQ_MUSIC_PACKAGE
        val isNetease = controller.packageName == MusicNotificationListenerService.NETEASE_PACKAGE
        val isSodaMusic = controller.packageName == MusicNotificationListenerService.SODA_MUSIC_PACKAGE
        val sourceLabel = when {
            isQqMusic -> "QQ 音乐 (后台 MediaSession 实时同步)"
            isSodaMusic -> "汽水音乐 (后台 MediaSession 实时同步)"
            isNetease -> "网易云音乐 (后台 MediaSession 实时同步)"
            else -> "${controller.packageName.substringAfterLast('.')} (MediaSession 实时同步)"
        }

        return base.copy(
            selectedSourceIndex = when {
                isQqMusic -> 1
                isSodaMusic -> 2
                else -> 0
            },
            activeSourceId = when {
                isQqMusic -> "qqmusic"
                isSodaMusic -> "soda"
                else -> "netease"
            },
            activeSourceName = sourceLabel,
            activePackageName = controller.packageName,
            sourceSessionStatus = "已绑定 ${controller.packageName} · 实时遥控与歌词同步中",
            permissionGranted = true,
            isPlaying = playing,
            rpmText = if (playing) "33⅓ RPM · 唱臂已落轨" else "0 RPM · 唱臂已抬起",
            systemVolume = readSystemVolumePercent(),
            currentTrackIndex = 0,
            trackTitle = liveTrack.title,
            trackArtist = liveTrack.artist,
            trackAlbum = liveTrack.album,
            trackElapsed = liveTrack.elapsed,
            carAvrcpLine = liveTrack.avrcpLine,
            lyrics = liveTrack.lyrics,
            tracks = listOf(liveTrack),
        )
    }

    override fun sendPlayPauseCommand(currentlyPlaying: Boolean): Boolean {
        val context = appContext
        if (context != null) {
            val controller = findActiveController(context, null)
            if (controller != null) {
                runCatching {
                    val state = controller.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING || currentlyPlaying) {
                        controller.transportControls.pause()
                    } else {
                        controller.transportControls.play()
                    }
                }
                return !currentlyPlaying
            }
            dispatchMediaButtonKey(
                context,
                if (currentlyPlaying) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY,
            )
        }
        return fallbackDelegate.sendPlayPauseCommand(currentlyPlaying)
    }

    override fun sendSkipCommand(direction: String, currentTrackIndex: Int): Int {
        val context = appContext
        if (context != null) {
            val controller = findActiveController(context, null)
            if (controller != null) {
                runCatching {
                    if (direction == "previous") {
                        controller.transportControls.skipToPrevious()
                    } else {
                        controller.transportControls.skipToNext()
                    }
                }
                return 0
            } else {
                dispatchMediaButtonKey(
                    context,
                    if (direction == "previous") KeyEvent.KEYCODE_MEDIA_PREVIOUS else KeyEvent.KEYCODE_MEDIA_NEXT,
                )
            }
        }
        return fallbackDelegate.sendSkipCommand(direction, currentTrackIndex)
    }

    override fun readSystemVolumePercent(): Int {
        val context = appContext ?: return fallbackDelegate.readSystemVolumePercent()
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return fallbackDelegate.readSystemVolumePercent()
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            ((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        }.getOrElse { fallbackDelegate.readSystemVolumePercent() }
    }

    override fun updateSystemVolumePercent(volumePercent: Int): Int {
        val clamped = volumePercent.coerceIn(0, 100)
        fallbackDelegate.updateSystemVolumePercent(clamped)
        val context = appContext ?: return clamped
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return clamped
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val targetStreamVolume = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStreamVolume, 0)
        }
        return clamped
    }

    override fun launchBackgroundMusicApp(packageName: String, sourceIndex: Int): String {
        val fallbackStatus = fallbackDelegate.launchBackgroundMusicApp(packageName, sourceIndex)
        val context = appContext ?: return fallbackStatus
        val targetPkg = packageName.ifBlank { MusicNotificationListenerService.NETEASE_PACKAGE }
        val appLabel = when (targetPkg) {
            MusicNotificationListenerService.QQ_MUSIC_PACKAGE -> "QQ 音乐"
            MusicNotificationListenerService.NETEASE_PACKAGE -> "网易云音乐"
            "com.luna.music" -> "汽水音乐"
            "com.kugou.android" -> "酷狗音乐"
            "cn.kuwo.player" -> "酷我音乐"
            "com.apple.android.music" -> "Apple Music"
            "com.spotify.music" -> "Spotify"
            else -> targetPkg.substringAfterLast('.')
        }
        return runCatching {
            var launchIntent = context.packageManager.getLaunchIntentForPackage(targetPkg)
            if (launchIntent == null && targetPkg == MusicNotificationListenerService.NETEASE_PACKAGE) {
                launchIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(targetPkg)
                }
            }
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(launchIntent)
                dispatchMediaButtonKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
                android.util.Log.d("VinylDeck", "Successfully launched $appLabel ($targetPkg)")
                "已在 Shared Space 唤起 $appLabel ($targetPkg) 并发送后台播放指令"
            } else {
                "唤起失败：本机未安装或无法启动指定的包名 ($targetPkg)，请确认应用已安装或检查配置文件"
            }
        }.getOrElse { e ->
            android.util.Log.e("VinylDeck", "Failed to launch $targetPkg", e)
            fallbackStatus
        }
    }

    private fun loadConfiguredPlayersFromJson(
        context: Context,
    ): Pair<String, List<InstalledPlayerCandidate>> {
        val defaultList = listOf(
            InstalledPlayerCandidate("netease", "网易云音乐", "com.netease.cloudmusic", isInstalled = false, fromConfigFallback = true),
            InstalledPlayerCandidate("qqmusic", "QQ 音乐", "com.tencent.qqmusic", isInstalled = false, fromConfigFallback = true),
            InstalledPlayerCandidate("soda", "汽水音乐", "com.luna.music", isInstalled = false, fromConfigFallback = true),
        )
        return runCatching {
            val externalFile = File(context.getExternalFilesDir(null), "music_players_config.json")
            val jsonText = if (externalFile.isFile && externalFile.canRead()) {
                externalFile.readText(Charsets.UTF_8)
            } else {
                context.assets.open("music_players_config.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val root = JSONObject(jsonText)
            val defaultPkg = root.optString("defaultFallbackPackage", "com.netease.cloudmusic")
                .ifBlank { "com.netease.cloudmusic" }
            val arr = root.optJSONArray("configuredPlayers")
            val parsed = mutableListOf<InstalledPlayerCandidate>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val pkg = item.optString("packageName").trim()
                    if (pkg.isEmpty()) continue
                    val id = item.optString("sourceId", pkg.substringAfterLast('.'))
                    val name = item.optString("displayName", pkg)
                    parsed.add(
                        InstalledPlayerCandidate(
                            sourceId = id,
                            displayName = name,
                            packageName = pkg,
                            isInstalled = false,
                            fromConfigFallback = true,
                        ),
                    )
                }
            }
            defaultPkg to (parsed.ifEmpty { defaultList })
        }.getOrDefault("com.netease.cloudmusic" to defaultList)
    }

    override fun checkNotificationListenerAccess(): Boolean {
        val context = appContext ?: return false
        return runCatching {
            val enabledByCompat = NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
            val enabledBySecure = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners",
                ).orEmpty().contains(context.packageName)
            }.getOrDefault(false)
            enabledByCompat || enabledBySecure || MusicNotificationListenerService.isConnected.value
        }.getOrDefault(false)
    }

    override fun openNotificationListenerSettings(): Boolean {
        fallbackDelegate.openNotificationListenerSettings()
        val context = appContext ?: return true
        return runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(true)
    }

    override fun resetSessionAndCache(): DeckDataCaseSnapshot {
        cachedTrackKey = ""
        cachedLrcLines = emptyList()
        return fallbackDelegate.resetSessionAndCache()
    }

    private fun attachControllerCallback(controller: MediaController) {
        if (registeredController != controller) {
            runCatching { registeredController?.unregisterCallback(controllerCallback) }
            registeredController = controller
            runCatching { controller.registerCallback(controllerCallback, mainHandler) }
        }
    }

    private fun buildLiveTrackFromController(
        controller: MediaController,
        fallbackTrack: VinylTrack,
    ): VinylTrack {
        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val notificationPayload = MusicNotificationListenerService.latestLyricPayload.value

        val metaTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        val notifTitle = notificationPayload?.title?.takeIf { it.isNotBlank() }
        val rawTitle = metaTitle ?: notifTitle ?: fallbackTrack.title

        // Correctly parse artist:
        // Prioritize MediaMetadata directly from MediaController, then fall back to Notification text
        val metaArtist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        val notifText = notificationPayload?.text?.takeIf { it.isNotBlank() }
        val notifArtist = if (notifText != null && notifText.contains(" - ")) {
            notifText.substringBefore(" - ").trim()
        } else {
            notifText
        }
        val rawArtist = metaArtist ?: notifArtist ?: fallbackTrack.artist

        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
            ?: notificationPayload?.album?.takeIf { it.isNotBlank() }
            ?: fallbackTrack.album

        // Clean up artist string if it includes extraneous hyphenated album suffix
        val artist = if (rawArtist.contains(" - ") && !rawArtist.startsWith("未知")) {
            rawArtist.substringBefore(" - ").trim()
        } else {
            rawArtist
        }

        // Trigger NetEase Web Lyric Fetch if track changed
        val currentTrackKey = "$rawTitle -- $artist"
        if (currentTrackKey != cachedTrackKey) {
            cachedTrackKey = currentTrackKey
            cachedLrcLines = emptyList()
            if (rawTitle.isNotBlank()) {
                repositoryScope.launch(Dispatchers.IO) {
                    val lines = webLyricFetcher.fetchOnlineLyrics(rawTitle, artist)
                    cachedLrcLines = lines
                    mainHandler.post { onSessionChangedCallback?.invoke() }
                }
            }
        }

        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING ||
            playbackState?.state == PlaybackState.STATE_BUFFERING
        val rawPos = playbackState?.position ?: 0L
        val updateTime = playbackState?.lastPositionUpdateTime ?: 0L
        val speed = playbackState?.playbackSpeed ?: 1f
        val posMs = if (isPlaying && updateTime > 0L) {
            val delta = (SystemClock.elapsedRealtime() - updateTime) * speed
            (rawPos + delta.toLong()).coerceAtLeast(0L)
        } else {
            rawPos
        }
        val durMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L

        // Real-time lyrics mapped from NetEase Web API
        val liveLyrics = if (cachedLrcLines.isNotEmpty()) {
            webLyricFetcher.resolveFullLyrics(cachedLrcLines, posMs)
        } else {
            listOf(
                LyricLine("00:00", rawTitle, LyricLineState.ACTIVE),
                LyricLine("SYNC", if (artist.isNotBlank()) "$artist · $album" else "网易云歌词匹配中...", LyricLineState.UPCOMING),
            )
        }

        val activeLineText = liveLyrics.firstOrNull { it.state == LyricLineState.ACTIVE }?.text
            ?: rawTitle
        val liveAvrcpLine = "♪ $activeLineText"

        val artBitmap = notificationPayload?.coverBitmap
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: loadBitmapFromMetadataUri(metadata)

        val coverBytes = artBitmap?.let { bmp ->
            runCatching {
                ByteArrayOutputStream().use { stream ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 90, stream)
                    stream.toByteArray()
                }
            }.getOrNull()
        }

        return VinylTrack(
            title = rawTitle,
            artist = artist,
            album = album,
            elapsed = formatPositionAndDuration(posMs, durMs),
            coverHue = if (controller.packageName == MusicNotificationListenerService.QQ_MUSIC_PACKAGE) {
                "#1ECF63"
            } else {
                "#E60026"
            },
            avrcpLine = liveAvrcpLine,
            lyrics = liveLyrics,
            customCoverBytes = coverBytes,
        )
    }

    private fun loadBitmapFromMetadataUri(metadata: MediaMetadata?): Bitmap? {
        if (metadata == null || appContext == null) return null
        val uriStr = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            ?: return null
        val context = appContext ?: return null
        return runCatching {
            if (!uriStr.startsWith("http://") && !uriStr.startsWith("https://")) {
                val uri = Uri.parse(uriStr)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else null
        }.getOrNull()
    }

    private fun findActiveController(context: Context, preferredSourceIndex: Int?): MediaController? {
        val sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return null
        val component = MusicNotificationListenerService.componentName(context)
        val controllers = runCatching { sessionManager.getActiveSessions(component) }.getOrNull()
            ?: return null
        if (controllers.isEmpty()) return null

        controllers.forEach { ctrl ->
            runCatching {
                ctrl.sendCommand("lyric", null, null)
                ctrl.transportControls.sendCustomAction("lyric", null)
            }
        }

        // Prioritize actively playing controller
        val playingCtrl = controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        }
        if (playingCtrl != null) return playingCtrl

        val preferredPackage = when (preferredSourceIndex) {
            0 -> MusicNotificationListenerService.NETEASE_PACKAGE
            1 -> MusicNotificationListenerService.QQ_MUSIC_PACKAGE
            2 -> MusicNotificationListenerService.SODA_MUSIC_PACKAGE
            else -> null
        }

        return if (preferredPackage != null) {
            controllers.firstOrNull { it.packageName == preferredPackage }
                ?: controllers.firstOrNull {
                    MusicNotificationListenerService.isSupportedMusicPackage(it.packageName)
                }
                ?: controllers.firstOrNull()
        } else {
            controllers.firstOrNull {
                MusicNotificationListenerService.isSupportedMusicPackage(it.packageName)
            } ?: controllers.firstOrNull()
        }
    }

    private fun dispatchMediaButtonKey(context: Context, keyCode: Int) {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    private fun formatMmSs(uptimeMs: Long): String {
        val sec = ((uptimeMs / 1000L) % 3600L).toInt()
        return String.format("%02d:%02d", sec / 60, sec % 60)
    }

    private fun formatPositionAndDuration(positionMs: Long, durationMs: Long): String {
        val posSec = (positionMs.coerceAtLeast(0L) / 1000L).toInt()
        val durSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        if (durSec <= 0) return String.format("%02d:%02d / --:--", posSec / 60, posSec % 60)
        return String.format(
            "%02d:%02d / %02d:%02d",
            posSec / 60,
            posSec % 60,
            durSec / 60,
            durSec % 60,
        )
    }
}
