package com.example.vinylplayer.p9cd2c29c.data.repository

import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerCandidate
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerScanResult
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.MusicSourceSpec
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylTrack

class FakeVinylDeckRepository : VinylDeckRepository {

    var simulatePackageQueryRestricted: Boolean = false
    var configuredDefaultFallbackPackage: String = "com.netease.cloudmusic"
    private val knownValidPackages = setOf(
        "com.netease.cloudmusic",
        "com.tencent.qqmusic",
        "com.luna.music",
        "com.kugou.android",
        "cn.kuwo.player",
        "com.apple.android.music",
        "com.spotify.music",
    )

    private val sources = listOf(
        MusicSourceSpec(
            sourceIndex = 0,
            sourceId = "netease",
            displayName = "网易云音乐 (后台运行中)",
            packageName = "com.netease.cloudmusic",
        ),
        MusicSourceSpec(
            sourceIndex = 1,
            sourceId = "qqmusic",
            displayName = "QQ 音乐 (后台运行中)",
            packageName = "com.tencent.qqmusic",
        ),
    )

    private val catalogTracks: List<VinylTrack> = emptyList()

    private var currentVolume = 68
    private var permissionGranted = true
    private var isPlaying = false
    private var currentTrackIndex = 0
    private var selectedSourceIndex = 0

    override fun getSupportedSources(): List<MusicSourceSpec> = sources

    override fun inspectInstalledMusicApps(): InstalledPlayerScanResult {
        if (simulatePackageQueryRestricted) {
            return InstalledPlayerScanResult(
                installedOnlyMode = false,
                defaultFallbackPackage = configuredDefaultFallbackPackage,
                statusSummary = "系统限制读取已安装列表 · 已启用 music_players_config.json 预设配置 (${configuredDefaultFallbackPackage})",
                candidates = listOf(
                    InstalledPlayerCandidate(
                        sourceId = "config-default",
                        displayName = "配置文件预设音源 ($configuredDefaultFallbackPackage)",
                        packageName = configuredDefaultFallbackPackage,
                        isInstalled = false,
                        fromConfigFallback = true,
                    ),
                ),
            )
        }
        return InstalledPlayerScanResult(
            installedOnlyMode = true,
            defaultFallbackPackage = configuredDefaultFallbackPackage,
            statusSummary = "已扫描本机安装的音乐播放器（共 2 款已安装）",
            candidates = listOf(
                InstalledPlayerCandidate(
                    sourceId = "netease",
                    displayName = "网易云音乐",
                    packageName = "com.netease.cloudmusic",
                    isInstalled = true,
                ),
                InstalledPlayerCandidate(
                    sourceId = "qqmusic",
                    displayName = "QQ 音乐",
                    packageName = "com.tencent.qqmusic",
                    isInstalled = true,
                ),
            ),
        )
    }

    override fun getCatalogTracks(): List<VinylTrack> = catalogTracks

    override fun getDataCaseSnapshot(caseId: String): DeckDataCaseSnapshot {
        return when (caseId.removePrefix("data-case:")) {
            "fallback" -> DeckDataCaseSnapshot(
                caseId = "data-case:fallback",
                selectedSourceIndex = 1,
                activeSourceId = "qqmusic",
                activeSourceName = "QQ 音乐 (后台待命 · 未播放)",
                activePackageName = "com.tencent.qqmusic",
                sourceSessionStatus = "未检测到活跃播放 · 点击右侧按钮一键后台唤起",
                permissionGranted = true,
                isPlaying = false,
                rpmText = "0 RPM · 唱臂归位待命",
                systemVolume = 50,
                lyricChannelIndex = 1,
                currentTrackIndex = 0,
                trackTitle = "等待后台音乐播放…",
                trackArtist = "可点击「一键后台唤起」启动汽水音乐、网易云音乐或 QQ 音乐",
                trackAlbum = "黑胶唱片机遥控助手已就绪",
                trackElapsed = "00:00 / 00:00",
                carAvrcpLine = "暂无车载蓝牙歌词推送，唤起音乐 App 播放后自动同步",
                lyrics = emptyList(),
                tracks = emptyList(),
            )
            "error" -> DeckDataCaseSnapshot(
                caseId = "data-case:error",
                selectedSourceIndex = 0,
                activeSourceId = "netease",
                activeSourceName = "媒体控制权限未开启",
                activePackageName = "com.netease.cloudmusic",
                sourceSessionStatus = "需开启「通知使用权」以读取后台歌名、封面与车机歌词",
                permissionGranted = false,
                isPlaying = false,
                rpmText = "权限受限 · 唱机锁定",
                systemVolume = 40,
                lyricChannelIndex = 0,
                currentTrackIndex = 0,
                trackTitle = "需要授予通知读取与媒体控制权限",
                trackArtist = "PICO OS 6 NotificationListenerService 授权引导",
                trackAlbum = "未授权状态下仅可调节系统音量与唤起外部应用",
                trackElapsed = "--:-- / --:--",
                carAvrcpLine = "请先点击右上角「权限诊断」开启通知使用权",
                lyrics = emptyList(),
                tracks = emptyList(),
            )
            else -> {
                val source = sources[selectedSourceIndex.coerceIn(0, sources.lastIndex)]
                if (catalogTracks.isEmpty()) {
                    DeckDataCaseSnapshot(
                        caseId = "data-case:normal",
                        selectedSourceIndex = source.sourceIndex,
                        activeSourceId = source.sourceId,
                        activeSourceName = source.displayName,
                        activePackageName = source.packageName,
                        sourceSessionStatus = "未检测到活跃媒体播放",
                        permissionGranted = permissionGranted,
                        isPlaying = false,
                        rpmText = "0 RPM · 唱臂未落轨",
                        systemVolume = currentVolume,
                        lyricChannelIndex = 0,
                        currentTrackIndex = 0,
                        trackTitle = "无歌曲",
                        trackArtist = "未播放",
                        trackAlbum = "",
                        trackElapsed = "00:00 / 00:00",
                        carAvrcpLine = "",
                        lyrics = emptyList(),
                        tracks = emptyList(),
                    )
                } else {
                    val track = catalogTracks[currentTrackIndex.coerceIn(0, catalogTracks.lastIndex)]
                    val liveLyrics = if (track.lyrics.isNotEmpty() && isPlaying) {
                        val activeIndex = ((System.currentTimeMillis() / 4000L) % track.lyrics.size).toInt()
                        track.lyrics.mapIndexed { idx, line ->
                            val state = when {
                                idx < activeIndex -> LyricLineState.PAST
                                idx == activeIndex -> LyricLineState.ACTIVE
                                else -> LyricLineState.UPCOMING
                            }
                            line.copy(state = state)
                        }
                    } else {
                        track.lyrics
                    }

                    val activeLineText = liveLyrics.firstOrNull { it.state == LyricLineState.ACTIVE }?.text ?: track.title
                    val liveAvrcp = "♪ $activeLineText"

                    val elapsedSec = if (isPlaying) ((System.currentTimeMillis() / 1000L) % 270L).toInt() else 0
                    val min = elapsedSec / 60
                    val sec = elapsedSec % 60
                    val dynamicElapsed = String.format("%02d:%02d / 04:29", min, sec)

                    DeckDataCaseSnapshot(
                        caseId = "data-case:normal",
                        selectedSourceIndex = source.sourceIndex,
                        activeSourceId = source.sourceId,
                        activeSourceName = source.displayName,
                        activePackageName = source.packageName,
                        sourceSessionStatus = "已连接 MediaSession",
                        permissionGranted = permissionGranted,
                        isPlaying = isPlaying,
                        rpmText = if (isPlaying) "33⅓ RPM · 唱臂已落轨" else "0 RPM · 唱臂未落轨",
                        systemVolume = currentVolume,
                        lyricChannelIndex = 0,
                        currentTrackIndex = currentTrackIndex,
                        trackTitle = track.title,
                        trackArtist = track.artist,
                        trackAlbum = track.album,
                        trackElapsed = dynamicElapsed,
                        carAvrcpLine = liveAvrcp,
                        lyrics = liveLyrics,
                        tracks = catalogTracks,
                    )
                }
            }
        }
    }

    override fun syncActiveSession(selectedSourceIndex: Int): DeckDataCaseSnapshot {
        this.selectedSourceIndex = selectedSourceIndex.coerceIn(0, sources.lastIndex)
        return getDataCaseSnapshot("normal")
    }

    override fun sendPlayPauseCommand(currentlyPlaying: Boolean): Boolean {
        isPlaying = !currentlyPlaying
        return isPlaying
    }

    override fun sendSkipCommand(direction: String, currentTrackIndex: Int): Int {
        if (catalogTracks.isEmpty()) return 0
        val delta = if (direction == "previous") -1 else 1
        this.currentTrackIndex = (currentTrackIndex + delta + catalogTracks.size) % catalogTracks.size
        isPlaying = true
        return this.currentTrackIndex
    }

    override fun readSystemVolumePercent(): Int = currentVolume

    override fun updateSystemVolumePercent(volumePercent: Int): Int {
        currentVolume = volumePercent.coerceIn(0, 100)
        return currentVolume
    }

    override fun launchBackgroundMusicApp(packageName: String, sourceIndex: Int): String {
        if (packageName.isBlank() || packageName !in knownValidPackages) {
            isPlaying = false
            return "唤起失败：未在本机找到有效播放器包名 ($packageName)，请检查 music_players_config.json 配置"
        }
        selectedSourceIndex = sourceIndex.coerceIn(0, sources.lastIndex)
        isPlaying = true
        val appLabel = when (packageName) {
            "com.tencent.qqmusic" -> "QQ 音乐"
            "com.luna.music" -> "汽水音乐"
            "com.kugou.android" -> "酷狗音乐"
            "cn.kuwo.player" -> "酷我音乐"
            "com.apple.android.music" -> "Apple Music"
            "com.spotify.music" -> "Spotify"
            else -> "网易云音乐"
        }
        return "已在后台唤起 $appLabel ($packageName) · MediaSession 遥控已就绪"
    }

    override fun checkNotificationListenerAccess(): Boolean = permissionGranted

    override fun openNotificationListenerSettings(): Boolean {
        permissionGranted = true
        return true
    }

    override fun resetSessionAndCache(): DeckDataCaseSnapshot {
        currentTrackIndex = 0
        isPlaying = true
        return getDataCaseSnapshot("normal")
    }
}
