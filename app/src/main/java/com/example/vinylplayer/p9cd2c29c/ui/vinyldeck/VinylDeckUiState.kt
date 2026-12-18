package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import androidx.compose.ui.graphics.Color
import com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerCandidate
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.example.vinylplayer.p9cd2c29c.domain.model.ResetConfirmationSpec
import com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylTrack

enum class VisualizerStyle(val displayName: String) {
    RADIAL_PULSE("黑胶环形声浪"),
    NEON_BARS("霓虹均衡光柱"),
    STARDUST_AURA("水晶极光星尘"),
    DUAL_HELIX("双螺旋声波"),
    BEAT_SHOCKWAVE("节拍冲击波"),
    MATRIX_RAIN("黑客帝国代码雨"),
    OFF("关闭动效"),
}

enum class DesktopLyricMode(val id: String, val displayName: String, val description: String) {
    PURE_3D("pure_3d", "3D 悬浮纯字", "无底板空间立体挤出文字"),
    DUAL_CAR_HUD("dual_car_hud", "双行车机对照", "当前句高亮 + 下一句预告"),
    GLASS_CAPSULE("glass_capsule", "玻璃胶囊频谱", "磨砂玻璃底托 + 迷你跳动频谱"),
    LAYERED_3D("layered_3d", "多层空间叠字", "多层 Z 轴景深悬浮立体文字"),
}

enum class LyricColorTheme(
    val id: String,
    val displayName: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
) {
    AMBER_GOLD(
        id = "amber_gold",
        displayName = "黑胶暖金",
        primaryColor = Color(0xFFFFB84D),
        secondaryColor = Color(0xFFFF9800),
        glowColor = Color(0x66FFB84D),
    ),
    CYAN_NEON(
        id = "cyan_neon",
        displayName = "未来霓虹",
        primaryColor = Color(0xFF4DF2FF),
        secondaryColor = Color(0xFF00B0FF),
        glowColor = Color(0x664DF2FF),
    ),
    AURORA_PURPLE(
        id = "aurora_purple",
        displayName = "极光幻紫",
        primaryColor = Color(0xFFD946EF),
        secondaryColor = Color(0xFFA855F7),
        glowColor = Color(0x66D946EF),
    ),
    EMERALD_GREEN(
        id = "emerald_green",
        displayName = "翡翠绿意",
        primaryColor = Color(0xFF34D399),
        secondaryColor = Color(0xFF10B981),
        glowColor = Color(0x6634D399),
    ),
    PURE_WHITE(
        id = "pure_white",
        displayName = "纯白无瑕",
        primaryColor = Color(0xFFFFFFFF),
        secondaryColor = Color(0xFFD1D5DB),
        glowColor = Color(0x44FFFFFF),
    ),
}

data class VinylDeckUiState(
    val initialStateId: String = "deck-playing",
    val screenState: VinylDeckScreenState = VinylDeckScreenState.DECK_PLAYING,
    val dataCaseId: String = "data-case:normal",
    val selectedSourceIndex: Int = 0,
    val isLocalSource: Boolean = false,
    val isTonearmCueing: Boolean = false,
    val isShuffleMode: Boolean = false,
    val localSongs: List<LocalSongItem> = emptyList(),
    val activeLocalQueue: List<LocalSongItem> = emptyList(),
    val favoriteSongPaths: Set<String> = emptySet(),
    val currentLocalSong: LocalSongItem? = null,
    val isScanningLocalSongs: Boolean = false,
    val showLocalPlaylistPanel: Boolean = false,
    val activeSourceId: String = "netease",
    val activeSourceName: String = "网易云音乐 (后台待命)",
    val activePackageName: String = "com.netease.cloudmusic",
    val sourceSessionStatus: String = "未连接活跃播放 · 等待音乐信号",
    val permissionGranted: Boolean = false,
    val isPlaying: Boolean = false,
    val rpmText: String = "0 RPM · 唱臂未落轨",
    val systemVolume: Int = 68,
    val lyricChannelIndex: Int = 0,
    val currentTrackIndex: Int = 0,
    val trackTitle: String = "无歌曲",
    val trackArtist: String = "未播放",
    val trackAlbum: String = "",
    val trackElapsed: String = "00:00 / 00:00",
    val coverHue: String = "#C85A32",
    val customCoverBytes: ByteArray? = null,
    val carAvrcpLine: String = "",
    val lyrics: List<LyricLine> = emptyList(),
    val tracks: List<VinylTrack> = emptyList(),
    val installedOnlyMode: Boolean = true,
    val defaultFallbackPackage: String = "com.netease.cloudmusic",
    val installedPlayers: List<InstalledPlayerCandidate> = emptyList(),
    val showResetConfirmDialog: Boolean = false,
    val resetConfirmation: ResetConfirmationSpec = ResetConfirmationSpec(),
    val showMiniFloatingCapsule: Boolean = true,
    val showFloatingLyrics: Boolean = true, // Mode A: Full Lyrics Page (Default on in 3-part layout)
    val isTurntableWindowOpen: Boolean = true,
    val isMainHubWindowOpen: Boolean = false,
    val isLocalPlaylistWindowOpen: Boolean = false,
    val isImmersiveStageOpen: Boolean = false,
    val showDesktop3DLyric: Boolean = true,  // Mode B: Floating 3D Desktop Lyric (Default on in 3-part layout)
    val selectedLyricColorTheme: LyricColorTheme = LyricColorTheme.AMBER_GOLD,
    val desktopLyricMode: DesktopLyricMode = DesktopLyricMode.PURE_3D,
    val selectedVisualModel: PlayerVisualModel = PlayerVisualModel.YAMAHA_TT300_DECK,
    val showPlayerGallery: Boolean = false,
    val isSpatialAudioEnabled: Boolean = true,
    val spatialSoundfieldMode: SpatialSoundfieldMode = SpatialSoundfieldMode.ROOM_SURROUND,
    val coverSyncAura: Boolean = true,
    val hasSeenCoachmark: Boolean = false,
    val localPlaybackPositionMs: Long = 0L,
    val localPlaybackDurationMs: Long = 0L,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.RADIAL_PULSE,
    val visualizerSpectrum: List<Float> = List(16) { 0.15f },
    val visualizerBeatPulse: Float = 0f,
    val visualizerBass: Float = 0f,
    val visualizerMid: Float = 0f,
    val visualizerHigh: Float = 0f,
    val isRealFftActive: Boolean = false,
) {
    val hasLyrics: Boolean
        get() = lyrics.any { it.text.isNotBlank() } || (carAvrcpLine.isNotBlank() && !carAvrcpLine.contains("♪ 暂无歌词"))

    val localProgressFraction: Float
        get() = if (localPlaybackDurationMs > 0) {
            (localPlaybackPositionMs.toFloat() / localPlaybackDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

sealed interface VinylDeckEvent {
    // Playback seeking
    data class SeekLocalPlayback(val progressFraction: Float) : VinylDeckEvent
    // State transitions (6 transitions in design-spec.json)
    data object GoSourceLauncher : VinylDeckEvent
    data object ReturnFromLauncher : VinylDeckEvent
    data object GoPermissionGuide : VinylDeckEvent
    data object GoPermissionFromLauncher : VinylDeckEvent
    data object ReturnFromPermission : VinylDeckEvent
    data object RequestResetSessionConfirm : VinylDeckEvent
    data object DismissResetSessionConfirm : VinylDeckEvent
    data object ConfirmResetSession : VinylDeckEvent

    // Visual model, mini window & lyric toggle
    data class SwitchVisualModel(val model: PlayerVisualModel) : VinylDeckEvent
    data object TogglePlayerGallery : VinylDeckEvent
    data object OpenPlayerGallery : VinylDeckEvent
    data object ClosePlayerGallery : VinylDeckEvent
    data object ToggleMiniFloatingLyrics : VinylDeckEvent // Full Lyrics Page (Mode A)
    data object ToggleDesktop3DLyric : VinylDeckEvent    // Desktop 3D Lyric (Mode B)
    data object SwitchToFullLyricsPage : VinylDeckEvent
    data object SwitchToDesktopLyric : VinylDeckEvent
    data class SetLyricColorTheme(val theme: LyricColorTheme) : VinylDeckEvent
    data class SetDesktopLyricMode(val mode: DesktopLyricMode) : VinylDeckEvent
    data object CycleDesktopLyricMode : VinylDeckEvent
    data object ToggleCoverSyncAura : VinylDeckEvent
    data object ToggleFullDeckView : VinylDeckEvent

    // Local music playlist events
    data object ToggleShuffleMode : VinylDeckEvent
    data object ToggleLocalPlaylistPanel : VinylDeckEvent
    data object RescanLocalMusic : VinylDeckEvent
    data class PlayLocalSong(
        val song: LocalSongItem,
        val queue: List<LocalSongItem>? = null,
    ) : VinylDeckEvent
    data class ToggleFavoriteSong(val filePath: String) : VinylDeckEvent

    // Spatial Audio & Visualizer Events
    data object ToggleSpatialAudio : VinylDeckEvent
    data class SetSpatialSoundfieldMode(val mode: SpatialSoundfieldMode) : VinylDeckEvent
    data object DismissCoachmark : VinylDeckEvent
    data object CycleVisualizerStyle : VinylDeckEvent
    data class SetVisualizerStyle(val style: VisualizerStyle) : VinylDeckEvent

    // Playback, volume, lyric channel, and source actions (10 interactive actions in design-spec.json)
    data class SwitchMusicSource(val sourceIndex: Int) : VinylDeckEvent
    data object TogglePlayPause : VinylDeckEvent
    data object SkipPreviousTrack : VinylDeckEvent
    data object SkipNextTrack : VinylDeckEvent
    data class AdjustSystemVolume(val volumePercent: Int) : VinylDeckEvent
    data class SwitchLyricChannel(val channelIndex: Int) : VinylDeckEvent
    data object LaunchBackgroundSource : VinylDeckEvent
    data object LaunchNeteaseApp : VinylDeckEvent
    data object LaunchQqMusicApp : VinylDeckEvent
    data object LaunchSodaMusicApp : VinylDeckEvent
    data class LaunchCustomPackage(val packageName: String) : VinylDeckEvent
    data object GrantNotificationAccess : VinylDeckEvent

    // Real-time lyric tick & data-case switching (normal / fallback / error)
    data object AdvanceLyricLine : VinylDeckEvent
    data class ApplyDataCase(val caseId: String) : VinylDeckEvent
}
