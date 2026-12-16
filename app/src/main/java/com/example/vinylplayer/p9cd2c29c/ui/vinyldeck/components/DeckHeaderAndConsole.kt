package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.R
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.BadgeDefaults
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TitleBar
import com.pico.spatial.ui.design.ToggleIconButton
import com.pico.spatial.ui.design.ToggleIconButtonDefaults
import kotlin.math.roundToInt

/**
 * Implements design nodes:
 * - node:deck-title-bar (sui-title-bar)
 * - node:source-status-badge (sui-badge, binding: activeSourceName)
 * - node:open-launcher-btn (sui-button, asset:music-icon -> ic_music_note, action:go-source-launcher / transition:open-source-launcher)
 * - node:open-permission-btn (sui-icon-button, asset:settings-icon -> ic_settings, action:go-permission-guide / transition:open-permission-guide)
 */
@Composable
fun DeckTopTitleBar(
    activeSourceName: String,
    onOpenSourceLauncher: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // node:deck-title-bar
    TitleBar(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "声境 AuraDeck 顶部状态与导航栏"
            },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_music_note),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "声境 · AuraDeck",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingActions = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Clickable source status pill
                Button(
                    onClick = onOpenSourceLauncher,
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_queue_music),
                            contentDescription = "音源",
                        )
                    },
                    modifier = Modifier.semantics {
                        contentDescription = "当前音源：$activeSourceName，点击管理音源"
                    },
                ) {
                    Text(
                        text = activeSourceName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // node:open-permission-btn (asset:settings-icon -> ic_settings)
                IconButton(
                    onClick = onOpenPermissionGuide,
                    size = IconButtonDefaults.Small,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = "打开空间设置与权限诊断"
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = "设置与诊断",
                    )
                }
            }
        },
    )
}

/**
 * Implements design nodes:
 * - node:deck-front-console
 * - node:source-selector-group
 * - node:source-segment-control (options: "网易云音乐,QQ 音乐", action:switch-music-source)
 * - node:transport-controls-group
 * - node:prev-track-btn (asset:prev-icon -> ic_player_previous, action:skip-previous-track)
 * - node:play-pause-btn (asset:pause-icon -> ic_player_pause / asset:play-icon -> ic_player_play, action:toggle-play-pause)
 * - node:next-track-btn (asset:next-icon -> ic_player_next, action:skip-next-track)
 * - node:volume-control-group
 * - node:volume-symbol-icon (asset:volume-icon -> ic_volume_loud)
 * - node:system-volume-slider (min = 0, max = 100, width = 220, action:adjust-system-volume)
 * - node:volume-value-text
 */
@Composable
fun DeckFrontConsoleBar(
    selectedSourceIndex: Int,
    isPlaying: Boolean,
    systemVolume: Int,
    onSelectMusicSource: (Int) -> Unit,
    onPreviousTrack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // node:deck-front-console
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // node:source-selector-group
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // node:source-segment-control
            val musicSources = listOf("网易云音乐", "QQ 音乐")
            SegmentControl(
                modifier = Modifier
                    .width(260.dp)
                    .semantics {
                        contentDescription = "切换遥控目标：后台网易云音乐或QQ音乐"
                    },
            ) {
                musicSources.forEachIndexed { index, sourceTitle ->
                    SegmentItem(
                        selected = selectedSourceIndex == index,
                        onClick = { onSelectMusicSource(index) },
                        title = {
                            Text(text = sourceTitle, maxLines = 1)
                        },
                    )
                }
            }
        }

        // node:transport-controls-group
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // node:prev-track-btn (asset:prev-icon -> ic_player_previous)
            IconButton(
                onClick = onPreviousTrack,
                size = IconButtonDefaults.Regular,
                modifier = Modifier.semantics {
                    contentDescription = "上一曲"
                },
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_player_previous),
                    contentDescription = "上一曲",
                )
            }

            // node:play-pause-btn (asset:pause-icon -> ic_player_pause / asset:play-icon -> ic_player_play)
            ToggleIconButton(
                checked = isPlaying,
                onCheckedChange = { onTogglePlayPause() },
                size = ToggleIconButtonDefaults.Max,
                modifier = Modifier.semantics {
                    contentDescription = "播放或暂停后台音乐"
                },
            ) {
                val iconRes = if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play
                val iconAlt = if (isPlaying) "暂停" else "播放"
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = iconAlt,
                )
            }

            // node:next-track-btn (asset:next-icon -> ic_player_next)
            IconButton(
                onClick = onNextTrack,
                size = IconButtonDefaults.Regular,
                modifier = Modifier.semantics {
                    contentDescription = "下一曲"
                },
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_player_next),
                    contentDescription = "下一曲",
                )
            }
        }
    }
}
