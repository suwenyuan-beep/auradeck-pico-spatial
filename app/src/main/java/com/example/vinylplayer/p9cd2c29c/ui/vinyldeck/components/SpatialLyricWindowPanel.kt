package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.LyricColorTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

@Composable
fun SpatialLyricWindowPanel(
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    lyrics: List<LyricLine>,
    colorTheme: LyricColorTheme = LyricColorTheme.AMBER_GOLD,
    onSwitchToDesktopLyric: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // Auto-scroll to active lyric line
    val activeIdx = remember(lyrics) {
        lyrics.indexOfFirst { it.state == LyricLineState.ACTIVE }
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            val scrollTarget = (activeIdx - 2).coerceAtLeast(0)
            listState.animateScrollToItem(scrollTarget)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: Track Meta + Switch to Desktop Mode + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle,
                        style = PicoTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$trackArtist • $trackElapsed",
                        style = PicoTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Switch to 3D Desktop Single-Line Lyric Mode
                    Button(
                        onClick = onSwitchToDesktopLyric,
                        size = ButtonDefaults.Small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0x334DF2FF),
                        ),
                        modifier = Modifier.spatialHoverEffect(),
                    ) {
                        Text(
                            text = "桌面歌词",
                            fontSize = 11.sp,
                            color = Color(0xFF4DF2FF),
                        )
                    }

                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "关闭歌词窗",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Lyric Waterfall Stream
            if (lyrics.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "正在同步云端 / 本地歌词…",
                            style = PicoTheme.typography.bodyLarge,
                            color = Color(0xFFE5E7EB),
                        )
                        Text(
                            text = "支持汽水音乐、网易云音乐、QQ 音乐车载蓝牙及本地 .lrc",
                            style = PicoTheme.typography.bodySmall,
                            color = Color(0xFF9CA3AF),
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    itemsIndexed(lyrics) { _, line ->
                        val isActive = line.state == LyricLineState.ACTIVE
                        Text(
                            text = line.text,
                            style = if (isActive) {
                                PicoTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                )
                            } else {
                                PicoTheme.typography.bodyMedium.copy(
                                    fontSize = 16.sp,
                                )
                            },
                            color = if (isActive) {
                                colorTheme.primaryColor
                            } else {
                                Color(0xB3FFFFFF) // High-contrast clean white text on glass background
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .spatialHoverEffect()
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
