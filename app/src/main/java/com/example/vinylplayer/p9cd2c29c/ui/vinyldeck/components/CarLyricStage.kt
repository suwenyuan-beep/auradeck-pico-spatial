package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.BadgeDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.layout.offset

/**
 * Implements design nodes:
 * - node:lyric-monitor-column
 * - node:track-header-block
 * - node:track-title-text
 * - node:track-artist-text
 * - node:track-session-status-text
 * - node:lyric-mode-row
 * - node:lyric-channel-segment (action:switch-lyric-channel)
 * - node:track-elapsed-text
 * - node:car-lyric-stage (rendererKey = "car-lyric-stage", visibleLines = 5, autoScroll = true)
 */
@Composable
fun LyricMonitorColumn(
    trackTitle: String,
    trackArtist: String,
    sourceSessionStatus: String,
    lyricChannelIndex: Int,
    trackElapsed: String,
    carAvrcpLine: String,
    lyrics: List<LyricLine>,
    isPlaying: Boolean,
    compactMode: Boolean,
    onSelectLyricChannel: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columnWidth = if (compactMode) 760.dp else 532.dp
    val columnGap = if (compactMode) 12.dp else 16.dp

    // node:lyric-monitor-column
    Column(
        modifier = modifier.width(columnWidth),
        verticalArrangement = Arrangement.spacedBy(columnGap),
    ) {
        // node:track-header-block
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            // node:track-title-text
            Text(
                text = trackTitle,
                style = PicoTheme.typography.displaySmall,
                color = PicoTheme.colorScheme.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // node:track-artist-text
            Text(
                text = trackArtist,
                style = PicoTheme.typography.titleMedium,
                color = PicoTheme.colorScheme.labelSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // node:track-session-status-text
            Text(
                text = sourceSessionStatus,
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // node:lyric-mode-row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // node:lyric-channel-segment (options: "LRC 多行滚动歌词,车载蓝牙单句直读")
            val lyricChannels = listOf("LRC 多行滚动歌词", "车载蓝牙单句直读")
            SegmentControl(
                modifier = Modifier
                    .width(340.dp)
                    .semantics {
                        contentDescription = "切换LRC多行滚动歌词与车载蓝牙AVRCP单句实时歌词通道"
                    },
            ) {
                lyricChannels.forEachIndexed { index, label ->
                    SegmentItem(
                        selected = lyricChannelIndex == index,
                        onClick = { onSelectLyricChannel(index) },
                        title = {
                            Text(text = label, maxLines = 1)
                        },
                    )
                }
            }

            // node:track-elapsed-text
            Text(
                text = trackElapsed,
                style = PicoTheme.typography.labelLarge,
                color = PicoTheme.colorScheme.labelSecondary,
                maxLines = 1,
            )
        }

        // node:car-lyric-stage (rendererKey = "car-lyric-stage")
        CarLyricStage(
            lyrics = lyrics,
            carAvrcpLine = carAvrcpLine,
            lyricChannelIndex = lyricChannelIndex,
            isPlaying = isPlaying,
        )
    }
}

@Composable
fun CarLyricStage(
    lyrics: List<LyricLine>,
    carAvrcpLine: String,
    lyricChannelIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeFillColor = PicoTheme.colorScheme.fillSecondary
    val activeAmberColor = VinylPlayerColors.lyricActiveAmber

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .semantics {
                contentDescription = "车机级同步滚动歌词显示区"
            },
    ) {
        if (lyricChannelIndex == 1) {
            // Channel 1: Car Bluetooth AVRCP / Status-Bar Real-time Single-Line Mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Badge(
                    badgeSize = BadgeDefaults.Regular,
                ) {
                    Text(
                        text = if (isPlaying) {
                            "车载蓝牙 AVRCP / 状态栏实时单句通道 · 同步中"
                        } else {
                            "车载蓝牙 AVRCP 通道 · 暂停待命"
                        },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(z = 14.dp)
                        .drawBehind {
                            drawRoundRect(
                                color = activeFillColor,
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                ) {
                    Text(
                        text = carAvrcpLine,
                        style = PicoTheme.typography.headlineSmall,
                        color = activeAmberColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // Channel 0: LRC Multi-line Synchronized Scrolling Lyrics (visibleLines = 5)
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = lyrics,
                    key = { index, item -> "${item.time}-$index-${item.text}" },
                ) { _, line ->
                    val isActive = line.state == LyricLineState.ACTIVE
                    val lineZOffset = if (isActive) 14.dp else 0.dp
                    val textColor = when (line.state) {
                        LyricLineState.ACTIVE -> activeAmberColor
                        LyricLineState.PAST -> PicoTheme.colorScheme.labelTertiary
                        LyricLineState.UPCOMING -> PicoTheme.colorScheme.labelSecondary
                    }
                    val textStyle = if (isActive) {
                        PicoTheme.typography.titleMedium
                    } else {
                        PicoTheme.typography.bodyMedium
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(z = lineZOffset)
                            .drawBehind {
                                if (isActive) {
                                    drawRoundRect(
                                        color = activeFillColor,
                                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    )
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = line.time,
                            style = PicoTheme.typography.labelMedium,
                            color = if (isActive) activeAmberColor else PicoTheme.colorScheme.labelTertiary,
                        )
                        Text(
                            text = line.text,
                            style = textStyle,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
