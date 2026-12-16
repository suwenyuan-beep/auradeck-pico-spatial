package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.TURNTABLE_WINDOW_ID
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.STAGE_CONCERT_ID
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerModelCategory
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode
import com.example.vinylplayer.p9cd2c29c.domain.model.category
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.MultiModelSceneHandles
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SharedPlatterClock
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.buildMultiModel3DEntities
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.createTurntableLedScreenBitmap
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.createVinylCoverLabelBitmap
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.BadgeDefaults
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SearchField
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.geometry.DpOffset3D
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.window.Augment
import com.pico.spatial.ui.foundation.window.AugmentContentAlignment
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import com.pico.spatial.ui.graphics.Vibrant
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.StageStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class HubNavTab(val label: String, val iconRes: Int) {
    COCKPIT("音乐播放", R.drawable.ic_music_note),
    GALLERY("3D播放器", R.drawable.ic_stage_sparkle),
    STAGE("沉浸环境", R.drawable.ic_immersive_room),
    SPATIAL("设置", R.drawable.ic_settings),
}

private val GlassSurface = Color.White.copy(alpha = 0.11f)
private val GlassSurfaceSoft = Color.White.copy(alpha = 0.08f)
private val GlassBorder = Color.White.copy(alpha = 0.24f)
private val AmberGlow = Color(0xFFFFB84D)
private val CyanGlow = Color(0xFF4DF2FF)

@Composable
private fun brightGlassButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color.Vibrant.withVibrant(Vibrant.Neutral),
    contentColor = Color.Vibrant.withVibrant(Vibrant.Darkest),
)

@Composable
private fun softGlassButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color.White.copy(alpha = 0.16f),
    contentColor = Color.White,
)

private fun parseAccentColor(hex: String, fallback: Color = AmberGlow): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

private fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

/**
 * 1:1 Scheme B Spatial UI Reconstruction:
 * - Top unified header: "声境 · AuraDeck" + [ 本地文件夹音乐 | 外部播放器联动 ] + Local SearchField
 * - Local Mode: Top 4-card Folder Row + Bottom 4-column Song Card Grid
 * - External Mode: Pure Remote Showcase Card (Glowing Vinyl Disc + Track/Composer/Lyrics + App Launchers)
 * - Bottom Separated Floating Mini Player Capsule (Bottom-left cover opens Fullscreen Vinyl/Lyrics)
 */
@Composable
fun CockpitTabView(
    uiState: VinylDeckUiState,
    onEvent: (VinylDeckEvent) -> Unit,
    onEnterFullscreenPlayback: () -> Unit,
    onOpenSourceLauncher: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowFeedback: (String) -> Unit,
    hasLocalAudioPermission: Boolean = true,
    onRequestLocalAudioPermission: () -> Unit = {},
    onOpenNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spatialNavigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    val accentColor = parseAccentColor(uiState.coverHue, AmberGlow)

    var isExternalMode by remember { mutableStateOf(!uiState.isLocalSource && uiState.localSongs.isEmpty()) }
    var selectedFolder by remember { mutableStateOf("全部本地") }
    var searchQuery by remember { mutableStateOf("") }

    val folderEntries = remember(uiState.localSongs, uiState.favoriteSongPaths) {
        val grouped = uiState.localSongs.groupBy { song ->
            runCatching { File(song.filePath).parentFile?.name?.takeIf { it.isNotBlank() } }.getOrNull() ?: "默认目录"
        }
        val favCount = uiState.localSongs.count { it.filePath in uiState.favoriteSongPaths }
        buildList {
            add("全部本地" to uiState.localSongs.size)
            add("我的收藏" to favCount)
            grouped.entries
                .sortedByDescending { it.value.size }
                .forEach { (folder, list) -> add(folder to list.size) }
        }
    }
    val songListState = rememberLazyListState()
    LaunchedEffect(selectedFolder) {
        songListState.scrollToItem(0)
    }

    val filteredSongs = remember(uiState.localSongs, uiState.favoriteSongPaths, selectedFolder, searchQuery) {
        val byFolder = when (selectedFolder) {
            "全部本地" -> uiState.localSongs
            "我的收藏" -> uiState.localSongs.filter { it.filePath in uiState.favoriteSongPaths }
            else -> uiState.localSongs.filter { song ->
                val folder = runCatching { File(song.filePath).parentFile?.name?.takeIf { it.isNotBlank() } }.getOrNull() ?: "默认目录"
                folder == selectedFolder
            }
        }
        if (searchQuery.isBlank()) {
            byFolder
        } else {
            val q = searchQuery.trim().lowercase()
            byFolder.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }

    // Outer root is TRANSPARENT so the 16.dp gap between Main Panel and Bottom Bar shows real MR passthrough!
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val (topGlassColor, bottomGlassColor) = rememberAnimatedFrostedGlassColors(
            trackTitle = uiState.trackTitle,
            customCoverBytes = uiState.customCoverBytes,
        )

        // ============================================================
        // TOP FROSTED GLASS PANEL (Header + Folder Cards + 4-Col Grid)
        // ============================================================
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(topGlassColor, bottomGlassColor),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Unified Top Header (Fixed 48.dp height so switching modes never jumps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "声境 · AuraDeck",
                    style = PicoTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.weight(1f))

                if (!isExternalMode) {
                    SearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        onSearch = {},
                        placeholder = {
                            Text(
                                text = "搜索本地音乐...",
                                style = PicoTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        },
                        modifier = Modifier.width(210.dp),
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassSurface)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .spatialHoverEffect()
                            .clickable { onEvent(VinylDeckEvent.RescanLocalMusic) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (uiState.isScanningLocalSongs) "扫描中" else "刷新",
                            style = PicoTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                } else {
                    val context = LocalContext.current
                    val neteaseIcon = remember(context) {
                        runCatching {
                            context.packageManager.getApplicationIcon("com.netease.cloudmusic")
                                .toBitmap(72, 72)
                                .asImageBitmap()
                        }.getOrNull()
                    }
                    val qqIcon = remember(context) {
                        listOf("com.tencent.qqmusic", "com.tencent.qqmusicpad", "com.tencent.qqmusiccar")
                            .firstNotNullOfOrNull { pkg ->
                                runCatching {
                                    context.packageManager.getApplicationIcon(pkg)
                                        .toBitmap(72, 72)
                                        .asImageBitmap()
                                }.getOrNull()
                            }
                    }
                    val sodaIcon = remember(context) {
                        runCatching {
                            context.packageManager.getApplicationIcon("com.luna.music")
                                .toBitmap(72, 72)
                                .asImageBitmap()
                        }.getOrNull()
                    }
                    val isNeteaseActive = !uiState.isLocalSource && (
                        uiState.activeSourceId == "netease" ||
                            uiState.activeSourceName.contains("网易云")
                        )
                    val isQqActive = !uiState.isLocalSource && (
                        uiState.activeSourceId == "qqmusic" ||
                            uiState.activeSourceName.contains("QQ", ignoreCase = true)
                        )
                    val isSodaActive = !uiState.isLocalSource && (
                        uiState.activeSourceId == "soda" ||
                            uiState.activeSourceName.contains("汽水")
                        )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // NetEase Cloud Music App Icon Button (No text, highlighted when active)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isNeteaseActive) Color(0x44EF4444) else Color.White.copy(alpha = 0.12f),
                                )
                                .border(
                                    width = if (isNeteaseActive) 2.dp else 1.dp,
                                    color = if (isNeteaseActive) Color(0xFFFF4D4F) else GlassBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .spatialHoverEffect()
                                .clickable { onEvent(VinylDeckEvent.LaunchNeteaseApp) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (neteaseIcon != null) {
                                Image(
                                    bitmap = neteaseIcon,
                                    contentDescription = "网易云音乐",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_netease_source),
                                    contentDescription = "网易云音乐",
                                    tint = if (isNeteaseActive) Color(0xFFFF4D4F) else Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        // QQ Music App Icon Button (No text, highlighted when active)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isQqActive) Color(0x4422C55E) else Color.White.copy(alpha = 0.12f),
                                )
                                .border(
                                    width = if (isQqActive) 2.dp else 1.dp,
                                    color = if (isQqActive) Color(0xFF22C55E) else GlassBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .spatialHoverEffect()
                                .clickable { onEvent(VinylDeckEvent.LaunchQqMusicApp) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qqIcon != null) {
                                Image(
                                    bitmap = qqIcon,
                                    contentDescription = "QQ 音乐",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_qqmusic_source),
                                    contentDescription = "QQ 音乐",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        // Soda Music (汽水音乐) App Icon Button (No text, highlighted when active)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSodaActive) Color(0x4400E5B4) else Color.White.copy(alpha = 0.12f),
                                )
                                .border(
                                    width = if (isSodaActive) 2.dp else 1.dp,
                                    color = if (isSodaActive) Color(0xFF00E5B4) else GlassBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .spatialHoverEffect()
                                .clickable { onEvent(VinylDeckEvent.LaunchSodaMusicApp) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sodaIcon != null) {
                                Image(
                                    bitmap = sodaIcon,
                                    contentDescription = "汽水音乐",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_soda_source),
                                    contentDescription = "汽水音乐",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .spatialHoverEffect()
                                .clickable(onClick = onOpenSourceLauncher)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = "管理音源",
                                style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // 2. Main Content Area inside the Top Panel
            if (!isExternalMode) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Left Column: Vertical Folder Sidebar
                    Column(
                        modifier = Modifier
                            .width(224.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "文件夹",
                            style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(folderEntries, key = { _, (name, _) -> name }) { idx, (folderName, count) ->
                                val isFolderSelected = selectedFolder == folderName
                                val folderTint = when (folderName) {
                                    "全部本地" -> Color(0xFFFFB84D)
                                    "我的收藏" -> Color(0xFFFF4D4F)
                                    else -> when (idx % 4) {
                                        0 -> Color(0xFFFFB84D)
                                        1 -> Color(0xFF38BDF8)
                                        2 -> Color(0xFFD946EF)
                                        else -> Color(0xFF34D399)
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isFolderSelected) {
                                                Brush.horizontalGradient(
                                                    listOf(folderTint.copy(alpha = 0.30f), GlassSurface),
                                                )
                                            } else {
                                                Brush.horizontalGradient(
                                                    listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.02f)),
                                                )
                                            },
                                        )
                                        .border(
                                            width = if (isFolderSelected) 1.6.dp else 1.dp,
                                            color = if (isFolderSelected) folderTint else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .spatialHoverEffect()
                                        .clickable { selectedFolder = folderName }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(folderTint.copy(alpha = 0.28f))
                                            .border(1.dp, folderTint.copy(alpha = 0.60f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (folderName == "我的收藏") {
                                            Canvas(modifier = Modifier.size(16.dp)) {
                                                val w = size.width
                                                val h = size.height
                                                val path = androidx.compose.ui.graphics.Path().apply {
                                                    moveTo(w * 0.5f, h * 0.84f)
                                                    cubicTo(w * 0.14f, h * 0.60f, w * 0.04f, h * 0.34f, w * 0.24f, h * 0.18f)
                                                    cubicTo(w * 0.38f, h * 0.08f, w * 0.48f, h * 0.18f, w * 0.50f, h * 0.26f)
                                                    cubicTo(w * 0.52f, h * 0.18f, w * 0.62f, h * 0.08f, w * 0.76f, h * 0.18f)
                                                    cubicTo(w * 0.96f, h * 0.34f, w * 0.86f, h * 0.60f, w * 0.50f, h * 0.84f)
                                                    close()
                                                }
                                                drawPath(path = path, color = Color.White)
                                            }
                                        } else {
                                            Icon(
                                                painter = painterResource(
                                                    if (folderName == "全部本地") R.drawable.ic_queue_music else R.drawable.ic_music_note,
                                                ),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = folderName,
                                            style = PicoTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isFolderSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$count 首歌曲",
                                            style = PicoTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Selected Folder Song List
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        if (filteredSongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!hasLocalAudioPermission && uiState.localSongs.isEmpty()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(AmberGlow.copy(alpha = 0.16f))
                                            .border(1.dp, AmberGlow.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                            .padding(horizontal = 24.dp, vertical = 18.dp),
                                    ) {
                                        Text(
                                            text = "本地音频读取权限未开启",
                                            style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "授权后即可自动扫描您放入 PICO 内存文件夹中的离线音乐与 .lrc 歌词",
                                            style = PicoTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.82f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(AmberGlow.copy(alpha = 0.36f))
                                                .border(1.dp, AmberGlow, RoundedCornerShape(14.dp))
                                                .spatialHoverEffect()
                                                .clickable(onClick = onRequestLocalAudioPermission)
                                                .padding(horizontal = 18.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = "立即授权",
                                                style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = when {
                                            uiState.localSongs.isEmpty() -> "PICO 内存暂无离线音乐，请将音乐文件夹放入设备存储后点击右上角「刷新」"
                                            searchQuery.isNotBlank() -> "未找到匹配 “$searchQuery” 的本地歌曲"
                                            selectedFolder == "我的收藏" -> "暂无收藏歌曲，点击任意歌曲右侧的爱心即可收藏"
                                            else -> "当前文件夹暂无歌曲"
                                        },
                                        style = PicoTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.80f),
                                    )
                                }
                            }
                        } else {
                            // NetEase-style Song List: Header (# | 标题 | 专辑 | 喜欢 | 时长) + Hoverable Rows
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "#",
                                        style = PicoTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.width(38.dp),
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "标题",
                                        style = PicoTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.weight(1.55f).padding(start = 6.dp),
                                    )
                                    Text(
                                        text = "专辑",
                                        style = PicoTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.weight(0.85f),
                                    )
                                    Text(
                                        text = "喜欢",
                                        style = PicoTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.width(52.dp),
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "时长",
                                        style = PicoTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.width(58.dp),
                                        textAlign = TextAlign.End,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                )

                                LazyColumn(
                                    state = songListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    itemsIndexed(filteredSongs, key = { _, song -> song.filePath }) { idx, song ->
                                        val isCurrent = uiState.isLocalSource && uiState.currentLocalSong?.id == song.id
                                        val isFav = song.filePath in uiState.favoriteSongPaths
                                        val rowInteraction = remember { MutableInteractionSource() }
                                        val isRowHovered by rowInteraction.collectIsHoveredAsState()

                                        val songCoverBitmap = remember(song.id, song.coverBytes, song.coverPath) {
                                            val bytes = song.coverBytes
                                            if (bytes != null && bytes.isNotEmpty()) {
                                                runCatching {
                                                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                                                }.getOrNull()
                                            } else {
                                                song.coverPath?.let { path ->
                                                    runCatching {
                                                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                                        BitmapFactory.decodeFile(path, opts)
                                                    }.getOrNull()
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when {
                                                        isCurrent -> Color.White.copy(alpha = 0.16f)
                                                        isRowHovered -> Color.White.copy(alpha = 0.11f)
                                                        else -> Color.Transparent
                                                    },
                                                )
                                                .hoverable(rowInteraction)
                                                .spatialHoverEffect()
                                                .clickable {
                                                    onEvent(VinylDeckEvent.PlayLocalSong(song, filteredSongs))
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier.width(38.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                TrackIndexOrEqualizerBadge(
                                                    index = idx + 1,
                                                    isCurrent = isCurrent,
                                                    isPlaying = uiState.isLocalSource && uiState.isPlaying,
                                                    isHovered = isRowHovered,
                                                )
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .weight(1.55f)
                                                    .padding(start = 6.dp, end = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF2B313D)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (songCoverBitmap != null) {
                                                        Image(
                                                            bitmap = songCoverBitmap.asImageBitmap(),
                                                            contentDescription = song.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(R.drawable.default_album_cover),
                                                            contentDescription = song.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                }

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = song.title,
                                                        style = PicoTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                                        ),
                                                        color = if (isCurrent) Color(0xFFFF4D4F) else Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = song.artist.ifBlank { "未知歌手" },
                                                        style = PicoTheme.typography.labelSmall,
                                                        color = if (isCurrent) Color(0xFFFF8585) else Color.White.copy(alpha = 0.65f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }

                                            Text(
                                                text = song.album.ifBlank { "未知专辑" },
                                                style = PicoTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.70f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(0.85f).padding(end = 8.dp),
                                            )

                                            Box(
                                                modifier = Modifier.width(52.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                FavoriteHeartButton(
                                                    isFavorite = isFav,
                                                    onClick = { onEvent(VinylDeckEvent.ToggleFavoriteSong(song.filePath)) },
                                                )
                                            }

                                            Text(
                                                text = formatDurationMs(song.durationMs),
                                                style = PicoTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.65f),
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(58.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // External Player Link Tab: Directly displays the detailed NetEase-style Playback & Lyrics View
                if (!uiState.permissionGranted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AmberGlow.copy(alpha = 0.22f))
                            .border(1.dp, AmberGlow.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "通知监听权限未开启 · 外部网易云 / QQ 音乐歌名、歌词与切歌暂不可用",
                            style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberGlow.copy(alpha = 0.42f))
                                .border(1.dp, AmberGlow, RoundedCornerShape(12.dp))
                                .spatialHoverEffect()
                                .clickable(onClick = onOpenNotificationPermission)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "去开启",
                                style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val externalDisplayState = if (uiState.isLocalSource) {
                    uiState.copy(
                        isPlaying = false,
                        rpmText = "0 RPM · 等待外部音源",
                        trackTitle = "暂无外部音乐播放",
                        trackArtist = "当前正在播放本地曲库 · 可切回本地音乐或点击右上角唤起外部 App",
                        trackAlbum = "",
                        trackElapsed = "00:00 / 00:00",
                        lyrics = emptyList(),
                        carAvrcpLine = "",
                        customCoverBytes = null,
                    )
                } else {
                    uiState
                }

                var extDiscRotationAngle by remember {
                    mutableFloatStateOf(SharedPlatterClock.currentAngleDeg(externalDisplayState.isPlaying))
                }
                LaunchedEffect(externalDisplayState.isPlaying) {
                    while (externalDisplayState.isPlaying) {
                        withFrameNanos {
                            extDiscRotationAngle = SharedPlatterClock.currentAngleDeg(true)
                        }
                    }
                    extDiscRotationAngle = SharedPlatterClock.currentAngleDeg(false)
                }

                var extDisplayedCoverBytes by remember { mutableStateOf<ByteArray?>(externalDisplayState.customCoverBytes) }
                LaunchedEffect(externalDisplayState.trackTitle, externalDisplayState.customCoverBytes) {
                    val bytes = externalDisplayState.customCoverBytes
                    if (bytes != null && bytes.isNotEmpty()) {
                        extDisplayedCoverBytes = bytes
                    } else {
                        kotlinx.coroutines.delay(900L)
                        extDisplayedCoverBytes = null
                    }
                }

                NetEaseDetailedPlaybackContent(
                    uiState = externalDisplayState,
                    discRotationAngle = extDiscRotationAngle,
                    displayedCoverBytes = extDisplayedCoverBytes,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }

        // ============================================================
        // TOP FLOATING AUGMENT TAB SWITCHER ABOVE THE MAIN PANEL
        // ============================================================
        LaunchedEffect(isExternalMode, uiState.isLocalSource) {
            if ((isExternalMode || !uiState.isLocalSource) && uiState.isLocalPlaylistWindowOpen) {
                VinylPlaybackEngine.setLocalPlaylistWindowOpen(false)
            }
        }

        Augment(
            anchor = NormalizedPoint3D.TopFront,
            alignment = AugmentContentAlignment.BottomCenter,
            offset = DpOffset3D(0.dp, (-16).dp, 16.dp),
            enableMaterialBackground = false,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(topGlassColor, bottomGlassColor),
                        ),
                    )
                    .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(22.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(false to "本地", true to "外部").forEach { (ext, label) ->
                    val selected = isExternalMode == ext
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(AmberGlow.copy(alpha = 0.55f), Color(0x66F59E0B)),
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                },
                            )
                            .border(
                                width = if (selected) 1.5.dp else 0.dp,
                                color = if (selected) AmberGlow else Color.Transparent,
                                shape = RoundedCornerShape(17.dp),
                            )
                            .spatialHoverEffect()
                            .clickable { isExternalMode = ext }
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = label,
                            style = PicoTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // ============================================================
        // BOTTOM SEPARATED FLOATING MINI PLAYER CAPSULE (Independent of top tab; driven only by playing source)
        // ============================================================
        BottomMiniPlayerCapsule(
            uiState = uiState,
            onEvent = onEvent,
            onEnterFullscreenPlayback = onEnterFullscreenPlayback,
            onShowFeedback = onShowFeedback,
            canEnterFullscreenPlayback = uiState.isLocalSource,
            isPlaylistOpen = uiState.isLocalPlaylistWindowOpen,
            onTogglePlaylist = {
                VinylPlaybackEngine.setLocalPlaylistWindowOpen(!uiState.isLocalPlaylistWindowOpen)
            },
        )
    }
}

/**
 * Shared Bottom Floating Mini Player Capsule (Scheme B frosted glass).
 * Reused across Cockpit, inline Panels, and Fullscreen Lyrics Playback mode.
 */
@Composable
internal fun TrackIndexOrEqualizerBadge(
    index: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isHovered: Boolean,
) {
    when {
        isHovered && !isCurrent -> {
            Icon(
                painter = painterResource(R.drawable.ic_player_play),
                contentDescription = "播放",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        isCurrent -> {
            val inf = rememberInfiniteTransition(label = "RowEqualizer")
            val bar1 by inf.animateFloat(
                initialValue = 0.30f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
                label = "eq1",
            )
            val bar2 by inf.animateFloat(
                initialValue = 0.95f,
                targetValue = 0.32f,
                animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
                label = "eq2",
            )
            val bar3 by inf.animateFloat(
                initialValue = 0.45f,
                targetValue = 0.90f,
                animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
                label = "eq3",
            )
            Row(
                modifier = Modifier.size(width = 16.dp, height = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(
                    if (isPlaying) bar1 else 0.55f,
                    if (isPlaying) bar2 else 0.85f,
                    if (isPlaying) bar3 else 0.40f,
                ).forEach { frac ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(Color(0xFFFF4D4F)),
                    )
                }
            }
        }
        else -> {
            Text(
                text = String.format("%02d", index),
                style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.58f),
            )
        }
    }
}

@Composable
internal fun FavoriteHeartButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .spatialHoverEffect()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, h * 0.84f)
                cubicTo(w * 0.14f, h * 0.60f, w * 0.04f, h * 0.34f, w * 0.24f, h * 0.18f)
                cubicTo(w * 0.38f, h * 0.08f, w * 0.48f, h * 0.18f, w * 0.50f, h * 0.26f)
                cubicTo(w * 0.52f, h * 0.18f, w * 0.62f, h * 0.08f, w * 0.76f, h * 0.18f)
                cubicTo(w * 0.96f, h * 0.34f, w * 0.86f, h * 0.60f, w * 0.50f, h * 0.84f)
                close()
            }
            if (isFavorite) {
                drawPath(path = path, color = Color(0xFFFF4D4F))
            } else {
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 1.7.dp.toPx()),
                )
            }
        }
    }
}

@Composable
internal fun BottomMiniPlayerCapsule(
    uiState: VinylDeckUiState,
    onEvent: (VinylDeckEvent) -> Unit,
    onEnterFullscreenPlayback: () -> Unit,
    onShowFeedback: (String) -> Unit,
    canEnterFullscreenPlayback: Boolean = true,
    isPlaylistOpen: Boolean? = null,
    onTogglePlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val spatialNavigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    val accentColor = if (uiState.isLocalSource) CyanGlow else AmberGlow
    val (barTopGlass, barBottomGlass) = rememberAnimatedFrostedGlassColors(
        trackTitle = uiState.trackTitle,
        customCoverBytes = uiState.customCoverBytes,
    )
    var stableBottomCoverBytes by remember { mutableStateOf<ByteArray?>(uiState.customCoverBytes) }
    LaunchedEffect(uiState.trackTitle, uiState.customCoverBytes) {
        val bytes = uiState.customCoverBytes
        if (bytes != null && bytes.isNotEmpty()) {
            stableBottomCoverBytes = bytes
        } else {
            kotlinx.coroutines.delay(900L)
            stableBottomCoverBytes = null
        }
    }
    val bottomCoverBitmap = remember(stableBottomCoverBytes) {
        stableBottomCoverBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(barTopGlass, barBottomGlass),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(22.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Bottom-Left: Clickable Cover + Title -> Enters Fullscreen Vinyl & Lyrics (disabled when already in detailed external view)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (canEnterFullscreenPlayback) {
                            Modifier
                                .spatialHoverEffect()
                                .clickable(onClick = onEnterFullscreenPlayback)
                        } else {
                            Modifier
                        },
                    )
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.30f))
                        .border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bottomCoverBitmap != null) {
                        Image(
                            bitmap = bottomCoverBitmap.asImageBitmap(),
                            contentDescription = "点击切换全屏播放",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.default_album_cover),
                            contentDescription = "点击切换全屏播放",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.trackTitle.ifBlank { "未播放歌曲" },
                        style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = uiState.trackArtist.ifBlank { "点击封面切换全屏" },
                        style = PicoTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (uiState.isLocalSource && uiState.currentLocalSong != null) {
                    val isFavCurrent = uiState.currentLocalSong.filePath in uiState.favoriteSongPaths
                    FavoriteHeartButton(
                        isFavorite = isFavCurrent,
                        onClick = { onEvent(VinylDeckEvent.ToggleFavoriteSong(uiState.currentLocalSong.filePath)) },
                    )
                }
            }

            // Center: Play Mode (Local only) + Prev + Play/Pause + Next + Playlist (Local only)
            val navigator = LocalSpatialNavigator.current
            val effectivePlaylistOpen = isPlaylistOpen ?: uiState.isLocalPlaylistWindowOpen
            LaunchedEffect(uiState.isLocalSource) {
                if (!uiState.isLocalSource && effectivePlaylistOpen) {
                    VinylPlaybackEngine.setLocalPlaylistWindowOpen(false)
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uiState.isLocalSource) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.isShuffleMode) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (uiState.isShuffleMode) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.22f),
                                shape = CircleShape,
                            )
                            .spatialHoverEffect()
                            .clickable {
                                val nextShuffle = !uiState.isShuffleMode
                                onEvent(VinylDeckEvent.ToggleShuffleMode)
                                onShowFeedback(if (nextShuffle) "已切换为随机播放" else "已切换为顺序播放")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (uiState.isShuffleMode) R.drawable.ic_play_shuffle else R.drawable.ic_play_order,
                            ),
                            contentDescription = if (uiState.isShuffleMode) "随机播放" else "顺序播放",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .spatialHoverEffect()
                        .clickable { onEvent(VinylDeckEvent.SkipPreviousTrack) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_player_previous),
                        contentDescription = "上一首",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF7DD3FC), Color(0xFF06B6D4)),
                            ),
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                        .spatialHoverEffect()
                        .clickable { onEvent(VinylDeckEvent.TogglePlayPause) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (uiState.isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                        ),
                        contentDescription = if (uiState.isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .spatialHoverEffect()
                        .clickable { onEvent(VinylDeckEvent.SkipNextTrack) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_player_next),
                        contentDescription = "下一首",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }

                if (uiState.isLocalSource) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (effectivePlaylistOpen) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (effectivePlaylistOpen) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.22f),
                                shape = CircleShape,
                            )
                            .spatialHoverEffect()
                            .clickable {
                                if (onTogglePlaylist != null) {
                                    onTogglePlaylist()
                                } else {
                                    VinylPlaybackEngine.setLocalPlaylistWindowOpen(!uiState.isLocalPlaylistWindowOpen)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_music),
                            contentDescription = "播放列表",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Right: Cohesive Frosted Glass Action Pills ("3D播放器" · "桌面歌词")
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isTurntableOpen = uiState.isTurntableWindowOpen
                val isLyricOpen = uiState.showDesktop3DLyric

                listOf(
                    Triple("3D播放器", isTurntableOpen) {
                        val nextOpen = !isTurntableOpen
                        VinylPlaybackEngine.setTurntableWindowOpen(nextOpen)
                        runCatching {
                            if (nextOpen) {
                                navigator.openWindowContainer(TURNTABLE_WINDOW_ID, "turntable-tag")
                            } else {
                                navigator.closeWindowContainer(TURNTABLE_WINDOW_ID)
                            }
                        }
                        onShowFeedback(if (nextOpen) "已开启 3D 播放器" else "已关闭 3D 播放器")
                    },
                    Triple("桌面歌词", isLyricOpen) {
                        onEvent(VinylDeckEvent.ToggleDesktop3DLyric)
                        onShowFeedback(if (!isLyricOpen) "已开启桌面歌词" else "已隐藏桌面歌词")
                    },
                ).forEach { (label, active, onClick) ->
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                if (active) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (active) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(17.dp),
                            )
                            .spatialHoverEffect()
                            .clickable(onClick = onClick)
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = PicoTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Sleek Glowing Bottom Progress Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(uiState.localProgressFraction.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(CyanGlow, AmberGlow),
                        ),
                    ),
            )
        }
    }
}

/**
 * 3D Player Gallery Tab:
 * - Left interactive 3D Hero Stage (~40%)
 * - Right 3x3 2D model cards with HorizontalPager pagination (~60%)
 */
@Composable
fun GalleryTabView(
    selectedModel: PlayerVisualModel,
    onSelectModel: (PlayerVisualModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewModel by remember { mutableStateOf(selectedModel) }
    val modelPages = remember {
        PlayerVisualModel.entries.chunked(9).ifEmpty { listOf(emptyList()) }
    }
    val galleryScope = rememberCoroutineScope()
    val galleryPagerState = rememberPagerState(pageCount = { modelPages.size })

    val previewCoverBitmap = remember {
        createVinylCoverLabelBitmap(
            title = "AuraDeck",
            artist = "PICO Spatial",
            sourceId = "local",
            coverHueHex = "#FFB84D",
            customCoverBytes = null,
        )
    }
    val previewLedBitmap = remember {
        createTurntableLedScreenBitmap(
            title = "声境 · AuraDeck",
            artist = "3D Model Showcase",
            elapsed = "01:28 / 04:10",
            isPlaying = true,
            sourceId = "local",
            marqueeOffset = 0f,
        )
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Clean Header for 3D Player Selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "3D 播放器",
                style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Text(
                text = "选择 3D 机型预览并应用到桌面播放器",
                style = PicoTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
        }

        // 2. Main Split Body: Left Interactive 3D Hero Stage (~40%) | Right 3x3 2D Cards + Pagination (~60%)
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Model3DLiveShowcase(
                model = previewModel,
                isApplied = previewModel == selectedModel,
                onApply = { onSelectModel(previewModel) },
                coverBitmap = previewCoverBitmap,
                ledBitmap = previewLedBitmap,
                modifier = Modifier.weight(0.40f).fillMaxHeight(),
            )

            // HorizontalPager 3x3 grid (swipe left/right to switch pages, PICO launcher style)
            Column(
                modifier = Modifier.weight(0.60f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalPager(
                    state = galleryPagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 12.dp,
                    contentPadding = PaddingValues(end = if (modelPages.size > 1) 26.dp else 0.dp),
                ) { page ->
                    val pageModels = modelPages.getOrNull(page).orEmpty()
                    val rows = pageModels.chunked(3)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        for (rowIndex in 0 until 3) {
                            val rowItems = rows.getOrNull(rowIndex) ?: emptyList()
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                for (colIndex in 0 until 3) {
                                    val model = rowItems.getOrNull(colIndex)
                                    if (model != null) {
                                        val isPreviewing = model == previewModel
                                        val isCurrentlyApplied = model == selectedModel
                                        val accent = parseAccentColor(model.accentColorHex)

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (isPreviewing) accent.copy(alpha = 0.24f) else GlassSurface,
                                                )
                                                .border(
                                                    width = if (isPreviewing) 2.dp else 1.dp,
                                                    color = if (isPreviewing) Color.White.copy(alpha = 0.90f) else GlassBorder,
                                                    shape = RoundedCornerShape(16.dp),
                                                )
                                                .spatialHoverEffect()
                                                .clickable { previewModel = model }
                                                .padding(8.dp),
                                        ) {
                                            if (isCurrentlyApplied) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(CyanGlow.copy(alpha = 0.35f))
                                                        .border(1.dp, CyanGlow, RoundedCornerShape(8.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = "使用中",
                                                        style = PicoTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                        ),
                                                        color = Color.White,
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                ModelThumbnailPreview(
                                                    model = model,
                                                    accent = accent,
                                                    boxSize = 82.dp,
                                                    canvasSize = 64.dp,
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = model.displayName,
                                                    style = PicoTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isPreviewing) FontWeight.Bold else FontWeight.SemiBold,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            }
                        }
                    }
                }

                if (modelPages.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(modelPages.size) { pageIdx ->
                            val isCurrent = galleryPagerState.currentPage == pageIdx
                            Box(
                                modifier = Modifier
                                    .width(if (isCurrent) 24.dp else 8.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) Color.White.copy(alpha = 0.95f)
                                        else Color.White.copy(alpha = 0.34f),
                                    )
                                    .spatialHoverEffect()
                                    .clickable {
                                        galleryScope.launch { galleryPagerState.animateScrollToPage(pageIdx) }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Model3DLiveShowcase(
    model: PlayerVisualModel,
    isApplied: Boolean,
    onApply: () -> Unit,
    coverBitmap: Bitmap,
    ledBitmap: Bitmap,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accent = parseAccentColor(model.accentColorHex)
    val previewScale = if (model.spatialBaseWidthDp >= 300f || model.modelWidthM >= 0.24f) 0.72f else 1.0f
    val previewOffsetY = if (model.category == PlayerModelCategory.TRANSPARENT) -0.012f else -0.004f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle glowing pedestal halo under the 3D player
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .width(210.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(CyanGlow.copy(alpha = 0.38f), Color.Transparent),
                        ),
                    ),
            )

            key(model) {
                var previewHandles by remember { mutableStateOf<MultiModelSceneHandles?>(null) }
                var dragYawDeg by remember { mutableFloatStateOf(model.previewYawDeg) }
                var dragPitchDeg by remember { mutableFloatStateOf(model.previewPitchDeg) }
                var isDragging by remember { mutableStateOf(false) }

                LaunchedEffect(model, previewHandles, isDragging) {
                    val handles = previewHandles ?: return@LaunchedEffect
                    var lastNanos = 0L
                    while (!isDragging) {
                        withFrameNanos { nanos ->
                            if (lastNanos != 0L) {
                                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                dragYawDeg = (dragYawDeg + 22f * dt) % 360f
                            }
                            lastNanos = nanos
                            handles.vinylRootEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(dragPitchDeg, dragYawDeg, 0f)
                            }
                        }
                    }
                }

                DisposableEffect(Unit) {
                    onDispose {
                        runCatching { previewHandles?.rootEntity?.destroy(true) }
                        previewHandles = null
                    }
                }

                SpatialView(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(model) {
                            detectSpatialDragGesture(
                                targetedToEntity = TargetEntity.any(),
                                context = context,
                                onDragEnd = { isDragging = false },
                                onDrag = { spatialDragValue ->
                                    isDragging = true
                                    val delta = spatialDragValue.dragAmount
                                    dragYawDeg = (dragYawDeg + delta.x * 0.45f) % 360f
                                    dragPitchDeg = (dragPitchDeg + delta.y * 0.35f).coerceIn(-35f, 55f)
                                    previewHandles?.vinylRootEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                        tc.eulerAngles = EulerAngles(dragPitchDeg, dragYawDeg, 0f)
                                    }
                                },
                            )
                        },
                    initial = { content, _ ->
                        val backCorner = runCatching {
                            content.convertPosition(
                                Vector3.ZERO,
                                ViewCoordinateSpace.Local,
                                content.localSpatialCoordinateSpace,
                            )
                        }.getOrNull()
                        val halfSpinRadius = maxOf(model.modelWidthM, model.modelDepthM) * 0.46f * previewScale
                        val flushZ = if (backCorner != null) {
                            backCorner.z + halfSpinRadius + 0.008f
                        } else {
                            -0.06f
                        }
                        val created = buildMultiModel3DEntities(
                            coverBitmap = coverBitmap,
                            ledBitmap = ledBitmap,
                            isPlaying = true,
                            currentVisualModel = model,
                            rootY = previewOffsetY,
                            rootZ = flushZ,
                            pitchDeg = model.previewPitchDeg,
                        )
                        created.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                            tc.position = Vector3(0f, previewOffsetY, flushZ)
                            tc.scaleVector = Vector3(previewScale, previewScale, previewScale)
                        }
                        // Attach compact CollisionComponent + InteractableComponent tightly around the 3D showcase
                        // so it does not overlap or block the left Augment navigation rail.
                        val dragShape = ShapeResource.createBox(Vector3(0.14f, 0.10f, 0.14f))
                        created.rootEntity.components.set(InteractableComponent())
                        created.rootEntity.components.set(
                            CollisionComponent(
                                collisionShape = listOf(dragShape),
                                physicsMaterial = PhysicsMaterialResource(),
                            ),
                        )
                        content.addEntity(created.rootEntity)
                        previewHandles = created
                    },
                    update = { content, _ ->
                        val handles = previewHandles ?: return@SpatialView
                        runCatching {
                            val backCorner = content.convertPosition(
                                Vector3.ZERO,
                                ViewCoordinateSpace.Local,
                                content.localSpatialCoordinateSpace,
                            )
                            val halfSpinRadius = maxOf(model.modelWidthM, model.modelDepthM) * 0.46f * previewScale
                            val flushZ = backCorner.z + halfSpinRadius + 0.008f
                            handles.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.position = Vector3(0f, previewOffsetY, flushZ)
                            }
                        }
                        handles.vinylRootEntity.components[TransformComponent::class.java]?.let { tc ->
                            tc.eulerAngles = EulerAngles(dragPitchDeg, dragYawDeg, 0f)
                        }
                    },
                )
            }

            Text(
                text = "注视并拖拽可自由旋转",
                style = PicoTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = model.displayName,
                style = PicoTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${model.category.displayName} · ${model.badgeText}",
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isApplied) CyanGlow.copy(alpha = 0.24f) else AmberGlow.copy(alpha = 0.42f),
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isApplied) CyanGlow else AmberGlow,
                        shape = RoundedCornerShape(18.dp),
                    )
                    .then(
                        if (!isApplied) {
                            Modifier
                                .spatialHoverEffect()
                                .clickable(onClick = onApply)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 26.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isApplied) "当前已应用" else "应用",
                    style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ModelThumbnailPreview(
    model: PlayerVisualModel,
    accent: Color,
    boxSize: androidx.compose.ui.unit.Dp = 84.dp,
    @Suppress("UNUSED_PARAMETER") canvasSize: androidx.compose.ui.unit.Dp = 64.dp,
) {
    val thumbRes = when (model) {
        PlayerVisualModel.YAMAHA_TT300_DECK -> R.drawable.thumb_player_yamaha_tt300
        PlayerVisualModel.CLASSIC_VINYL -> R.drawable.thumb_player_classic_vinyl
        PlayerVisualModel.SPLASH_SCULPTURE_VINYL -> R.drawable.thumb_player_splash_sculpture_vinyl
        PlayerVisualModel.ANTIQUE_GRAMOPHONE -> R.drawable.thumb_player_antique_gramophone
        PlayerVisualModel.VERTICAL_TRIPOD_VINYL -> R.drawable.thumb_player_vertical_tripod_vinyl
        PlayerVisualModel.IPOD_CLASSIC_7TH -> R.drawable.thumb_player_ipod_classic_7th
        PlayerVisualModel.GLASS_LYRIC_PRISM -> R.drawable.thumb_player_glass_lyric_prism
        PlayerVisualModel.FLOATING_AURA_VINYL -> R.drawable.thumb_player_floating_aura_vinyl
        PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON -> R.drawable.thumb_player_aurora_soundwave_ribbon
        PlayerVisualModel.SOLAR_ECLIPSE_AURA -> R.drawable.thumb_player_solar_eclipse_aura
        PlayerVisualModel.HOLO_EQUALIZER_STAGE -> R.drawable.thumb_player_holo_equalizer_stage
        PlayerVisualModel.WAVEFORM_PARTICLE_RING -> R.drawable.thumb_player_waveform_particle_ring
    }

    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E131F))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = thumbRes),
            contentDescription = model.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpatialSettingsTabView(
    uiState: VinylDeckUiState,
    onEvent: (VinylDeckEvent) -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onShowFeedback: (String) -> Unit,
    hasLocalAudioPermission: Boolean = true,
    onRequestLocalAudioPermission: () -> Unit = {},
    onOpenNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "应用设置",
            style = PicoTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )

        SettingsSectionCard(
            title = "系统权限状态（未开启将影响对应功能）",
            headerTrailing = {
                Button(
                    onClick = onOpenPermissionGuide,
                    size = ButtonDefaults.Small,
                    colors = softGlassButtonColors(),
                    leadingIcon = {
                        Icon(painter = painterResource(R.drawable.ic_settings), contentDescription = null)
                    },
                ) {
                    Text(text = "权限诊断与重置")
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionStatusRow(
                    title = "本地音频读取权限",
                    subtitle = "扫描 PICO 内存文件夹中的离线音乐与 .lrc 歌词",
                    isGranted = hasLocalAudioPermission,
                    actionLabel = "立即授权",
                    onAction = onRequestLocalAudioPermission,
                )
                PermissionStatusRow(
                    title = "媒体通知监听权限",
                    subtitle = "联动网易云 / QQ 音乐同步歌名、歌词、封面与切歌",
                    isGranted = uiState.permissionGranted,
                    actionLabel = "前往开启",
                    onAction = onOpenNotificationPermission,
                )
            }
        }

        SettingsSectionCard(title = "本地音乐导入说明") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "请将自己的歌曲以文件夹形式放在设备存储的 Music 文件夹下",
                        style = PicoTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                    Text(
                        text = "示例：Music/华语流行/歌手 - 歌名.mp3 · 应用会自动按文件夹分类展示歌单，并支持同目录 .lrc 歌词与封面图",
                        style = PicoTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.74f),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyanGlow.copy(alpha = 0.22f))
                        .border(1.dp, CyanGlow.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .spatialHoverEffect()
                        .clickable {
                            onEvent(VinylDeckEvent.RescanLocalMusic)
                            onShowFeedback("正在重新扫描 Music 文件夹...")
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (uiState.isScanningLocalSongs) "扫描中..." else "立即刷新",
                        style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        SettingsSectionCard(title = "桌面歌词设置（主题色与显示方式）") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "歌词主题色",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.80f),
                )
                LyricColorTheme.entries.forEach { theme ->
                    val selected = uiState.selectedLyricColorTheme == theme
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) theme.primaryColor.copy(alpha = 0.24f) else GlassSurfaceSoft)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) theme.primaryColor else GlassBorder,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .spatialHoverEffect()
                            .clickable { onEvent(VinylDeckEvent.SetLyricColorTheme(theme)) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor),
                        )
                        Text(
                            text = theme.displayName,
                            style = PicoTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DesktopLyricMode.entries.forEach { mode ->
                    val selected = uiState.desktopLyricMode == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CyanGlow.copy(alpha = 0.24f) else GlassSurfaceSoft)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CyanGlow else GlassBorder,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .spatialHoverEffect()
                            .clickable {
                                onEvent(VinylDeckEvent.SetDesktopLyricMode(mode))
                                onShowFeedback("桌面歌词已切换：${mode.displayName}")
                            }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = mode.displayName,
                            style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color(0xFF7DD3FC) else Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = mode.description,
                            style = PicoTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.70f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GlassSurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            headerTrailing?.invoke()
        }
        content()
    }
}

@Composable
fun PermissionStatusRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val statusColor = if (isGranted) Color(0xFF34D399) else AmberGlow
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                1.dp,
                if (isGranted) Color.White.copy(alpha = 0.22f) else AmberGlow.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Text(
                    text = title,
                    style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.24f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (isGranted) "已就绪" else "未开启",
                        style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
            Text(
                text = subtitle,
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.76f),
            )
        }
        if (!isGranted) {
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberGlow.copy(alpha = 0.38f))
                    .border(1.dp, AmberGlow, RoundedCornerShape(12.dp))
                    .spatialHoverEffect()
                    .clickable(onClick = onAction)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}
