package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.DesktopLyricMode
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.LyricColorTheme
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlin.math.sin
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.offset

/**
 * 3D Desktop/Ambient Lyric Component supporting 4 spatial display modes:
 * 1. PURE_3D: Zero-background 3D extruded text floating in mid-air.
 * 2. DUAL_CAR_HUD: Highlighted current lyric + next line preview.
 * 3. GLASS_CAPSULE: Frosted SpatialUI glass capsule + live mini FFT spectrum.
 * 4. MINI_WATERFALL: 3-line stacked waterfall (previous / active / next).
 */
@Composable
fun DesktopLyric3DPanel(
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    currentLyric: String,
    colorTheme: LyricColorTheme,
    onSelectColorTheme: (LyricColorTheme) -> Unit,
    desktopLyricMode: DesktopLyricMode = DesktopLyricMode.PURE_3D,
    prevLyric: String = "",
    nextLyric: String = "",
    visualizerSpectrum: List<Float> = emptyList(),
    isPlaying: Boolean = false,
    onCycleLyricMode: () -> Unit = {},
    isTurntableOpen: Boolean = true,
    isMainHubOpen: Boolean = false,
    activeSourceId: String = "netease",
    onToggleTurntable: () -> Unit = {},
    onLaunchExternalApp: () -> Unit = {},
    onToggleMainUi: () -> Unit = {},
    onClose: () -> Unit = {},
    onSwitchToFullLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var activeTheme by remember(colorTheme) { mutableStateOf(colorTheme) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 4.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val displayLyric = if (currentLyric.isNotBlank()) {
                currentLyric
            } else if (trackTitle.isNotBlank() && trackArtist.isNotBlank()) {
                "♪ $trackTitle - $trackArtist"
            } else {
                "♪ 声境 · AuraDeck"
            }

            AnimatedContent(
                targetState = Triple(displayLyric, activeTheme, desktopLyricMode),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "3DLyricModeAnimation",
            ) { (lyricText, currentTheme, mode) ->
                when (mode) {
                    DesktopLyricMode.PURE_3D -> {
                        Extruded3DLyricText(
                            text = lyricText,
                            theme = currentTheme,
                            fontSizeSp = 32,
                        )
                    }

                    DesktopLyricMode.DUAL_CAR_HUD -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Extruded3DLyricText(
                                text = lyricText,
                                theme = currentTheme,
                                fontSizeSp = 28,
                            )
                            val previewLine = nextLyric.ifBlank {
                                if (trackTitle.isNotBlank()) "$trackTitle · $trackArtist" else "下一句歌词同步中"
                            }
                            Text(
                                text = previewLine,
                                style = PicoTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp,
                                ),
                                color = Color.White.copy(alpha = 0.68f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    DesktopLyricMode.GLASS_CAPSULE -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.12f),
                                            currentTheme.primaryColor.copy(alpha = 0.14f),
                                            Color.White.copy(alpha = 0.10f),
                                        ),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 22.dp, vertical = 10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (trackTitle.isNotBlank()) "$trackTitle · $trackElapsed" else "AuraDeck",
                                    style = PicoTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                )
                                // Mini Live Spectrum
                                Row(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    val bars = if (visualizerSpectrum.size >= 10) visualizerSpectrum.take(10) else List(10) { 0.25f }
                                    bars.forEach { lvl ->
                                        val h = if (isPlaying) lvl.coerceIn(0.18f, 1f) else 0.2f
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(h)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(currentTheme.primaryColor),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = lyricText,
                                style = PicoTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                ),
                                color = currentTheme.primaryColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    DesktopLyricMode.LAYERED_3D -> {
                        Layered3DLyricText(
                            text = lyricText,
                            theme = currentTheme,
                            fontSizeSp = 32,
                        )
                    }
                }
            }

            // ========================================================
            // WINDOWS TRAY STYLE COLLAPSIBLE CONTROLS
            // ========================================================
            if (!isExpanded) {
                // Generous 80x44dp invisible hit target wrapping a sleek compact visual pill
                Box(
                    modifier = Modifier
                        .size(width = 80.dp, height = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { isExpanded = true }
                        .spatialHoverEffect(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x52000000))
                            .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_expand_more),
                            contentDescription = "展开桌面歌词控制台",
                            tint = Color(0xE6FFFFFF),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x66000000))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        // Mode Switcher Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .spatialHoverEffect()
                                .clickable { onCycleLyricMode() }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = desktopLyricMode.displayName,
                                style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }

                        // Color Theme Preset Beads
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LyricColorTheme.entries.forEach { theme ->
                                val isSelected = theme == activeTheme
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .spatialHoverEffect()
                                        .clip(CircleShape)
                                        .clickable {
                                            activeTheme = theme
                                            onSelectColorTheme(theme)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 20.dp else 15.dp)
                                            .clip(CircleShape)
                                            .background(theme.primaryColor)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color(0x66FFFFFF),
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(Color.White.copy(alpha = 0.25f)),
                        )
                        Spacer(modifier = Modifier.width(2.dp))

                        // Toggle 3D Vinyl Turntable Window
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .spatialHoverEffect()
                                .clip(CircleShape)
                                .background(if (isTurntableOpen) Color(0x5538BDF8) else Color(0x28FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (isTurntableOpen) Color(0xFF38BDF8) else Color(0x44FFFFFF),
                                    shape = CircleShape,
                                )
                                .clickable { onToggleTurntable() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_vinyl_turntable),
                                contentDescription = "开关 3D 黑胶唱机",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        // Open External Player App Button
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .spatialHoverEffect()
                                .clip(CircleShape)
                                .background(Color(0x28FFFFFF))
                                .border(1.dp, Color(0x44FFFFFF), CircleShape)
                                .clickable { onLaunchExternalApp() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_music_note),
                                contentDescription = "打开外部播放器",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        // Toggle Main Hub UI Window
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .spatialHoverEffect()
                                .clip(CircleShape)
                                .background(if (isMainHubOpen) Color(0x55A855F7) else Color(0x28FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (isMainHubOpen) Color(0xFFA855F7) else Color(0x44FFFFFF),
                                    shape = CircleShape,
                                )
                                .clickable { onToggleMainUi() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_main_hub_window),
                                contentDescription = "开关主界面",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        // Collapse Button [▲]
                        IconButton(
                            onClick = { isExpanded = false },
                            size = IconButtonDefaults.Regular,
                            modifier = Modifier.spatialHoverEffect(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_expand_less),
                                contentDescription = "折叠控制台",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Extruded3DLyricText(
    text: String,
    theme: LyricColorTheme,
    fontSizeSp: Int,
) {
    val baseHeightDp = (fontSizeSp * 2.8f).dp
    val targetHeightMeters = (fontSizeSp / 32f) * 0.056f
    val primaryColor4 = Color4(theme.primaryColor.red, theme.primaryColor.green, theme.primaryColor.blue, 1f)
    val secondaryColor4 = Color4(theme.secondaryColor.red, theme.secondaryColor.green, theme.secondaryColor.blue, 1f)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(baseHeightDp)
            .padding(horizontal = 12.dp),
    ) {
        val dynamicScale = (maxWidth / 600.dp).coerceIn(0.25f, 4.0f)

        key(text, theme) {
            var lyricRoot by remember { mutableStateOf<Entity?>(null) }

            DisposableEffect(Unit) {
                onDispose {
                    runCatching { lyricRoot?.destroy(true) }
                    lyricRoot = null
                }
            }

            SpatialView(
                modifier = Modifier.fillMaxSize(),
                initial = { content, _ ->
                    val created = True3DLyricMeshBuilder.build3DLyricEntity(
                        text = text,
                        primaryColor = primaryColor4,
                        secondaryColor = secondaryColor4,
                        targetHeightMeters = targetHeightMeters,
                        maxWidthMeters = 0.44f,
                        extrudeDepthMeters = 0.006f,
                    )
                    if (created != null) {
                        created.components[TransformComponent::class.java]?.let { tc ->
                            tc.scaleVector = Vector3(dynamicScale, dynamicScale, dynamicScale)
                        }
                        content.addEntity(created)
                        lyricRoot = created
                    }
                },
                update = { _, _ ->
                    lyricRoot?.components?.get(TransformComponent::class.java)?.let { tc ->
                        tc.scaleVector = Vector3(dynamicScale, dynamicScale, dynamicScale)
                    }
                },
            )
        }
    }
}

@Composable
private fun Layered3DLyricText(
    text: String,
    theme: LyricColorTheme,
    fontSizeSp: Int,
) {
    val style = PicoTheme.typography.headlineLarge.copy(
        fontWeight = FontWeight.Black,
        fontSize = fontSizeSp.sp,
        letterSpacing = 1.2.sp,
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(horizontal = 16.dp),
    ) {
        Text(
            text = text,
            style = style,
            color = Color.Black.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(z = (-14).dp),
        )
        Text(
            text = text,
            style = style,
            color = theme.secondaryColor.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(z = (-4).dp),
        )
        Text(
            text = text,
            style = style,
            color = theme.secondaryColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(z = 4.dp),
        )
        Text(
            text = text,
            style = style,
            color = theme.primaryColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(z = 14.dp),
        )
        Text(
            text = text,
            style = style,
            color = Color.White.copy(alpha = 0.40f),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(z = 18.dp),
        )
    }
}
