package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VisualizerStyle
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

@Composable
fun FullDeckSettingsSheet(
    selectedVisualModel: PlayerVisualModel,
    activeSourceName: String,
    systemVolume: Int,
    isLocalSource: Boolean = false,
    isSpatialAudioEnabled: Boolean,
    visualizerStyle: VisualizerStyle,
    onSelectVisualModel: (PlayerVisualModel) -> Unit,
    onOpenPlayerGallery: () -> Unit = {},
    onToggleSpatialAudio: () -> Unit,
    onSetVisualizerStyle: (VisualizerStyle) -> Unit,
    onOpenSourceLauncher: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(540.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF0181A22))
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "空间音乐伴侣控制台",
                        style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PicoTheme.colorScheme.labelPrimary,
                    )
                    Text(
                        text = activeSourceName,
                        style = PicoTheme.typography.bodySmall,
                        color = PicoTheme.colorScheme.labelSecondary,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "关闭设置",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Section 1: 3D Visual Model Selector & Gallery Entry
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "3D 实体播放器模型",
                        style = PicoTheme.typography.titleSmall,
                        color = PicoTheme.colorScheme.labelSecondary,
                    )
                    Text(
                        text = "进入播放器展厅 ➔",
                        style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF38BDF8),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenPlayerGallery() }
                            .spatialHoverEffect()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerVisualModel.entries.forEach { model ->
                        val isSelected = model == selectedVisualModel
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color(0x33FFB84D) else Color(0x1AFFFFFF),
                                )
                                .spatialHoverEffect()
                                .clickable { onSelectVisualModel(model) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val iconRes = when (model) {
                                    PlayerVisualModel.FLOATING_AURA_VINYL,
                                    PlayerVisualModel.GLASS_LYRIC_PRISM,
                                    PlayerVisualModel.IPOD_CLASSIC_7TH,
                                    PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON,
                                    PlayerVisualModel.SOLAR_ECLIPSE_AURA,
                                    PlayerVisualModel.HOLO_EQUALIZER_STAGE,
                                    PlayerVisualModel.WAVEFORM_PARTICLE_RING -> R.drawable.ic_music_note
                                    PlayerVisualModel.YAMAHA_TT300_DECK,
                                    PlayerVisualModel.CLASSIC_VINYL,
                                    PlayerVisualModel.VERTICAL_TRIPOD_VINYL,
                                    PlayerVisualModel.SPLASH_SCULPTURE_VINYL,
                                    PlayerVisualModel.ANTIQUE_GRAMOPHONE -> R.drawable.ic_queue_music
                                }
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = null,
                                    tint = if (isSelected) VinylPlayerColors.lyricActiveAmber else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = model.displayName,
                                    style = PicoTheme.typography.labelSmall,
                                    color = if (isSelected) VinylPlayerColors.lyricActiveAmber else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Spatial Audio & Visualizer Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "空间声学与声浪动效",
                    style = PicoTheme.typography.titleSmall,
                    color = PicoTheme.colorScheme.labelSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isLocalSource) {
                        // Spatial audio toggle button
                        Button(
                            onClick = onToggleSpatialAudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSpatialAudioEnabled) Color(0x334DF2FF) else Color(0x1AFFFFFF),
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (isSpatialAudioEnabled) "空间音频 · 已开启" else "空间音频 · 已关闭",
                                color = if (isSpatialAudioEnabled) Color(0xFF4DF2FF) else Color.White,
                            )
                        }
                    }

                    // Visualizer mode selector
                    Button(
                        onClick = {
                            val styles = VisualizerStyle.entries
                            val next = styles[(visualizerStyle.ordinal + 1) % styles.size]
                            onSetVisualizerStyle(next)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (visualizerStyle != VisualizerStyle.OFF) Color(0x33FFB84D) else Color(0x1AFFFFFF),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "声浪：${visualizerStyle.displayName}",
                            color = if (visualizerStyle != VisualizerStyle.OFF) VinylPlayerColors.lyricActiveAmber else Color.White,
                        )
                    }
                }
            }

            // Section 3: Audio Source & Permissions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "后台音源应用与权限",
                    style = PicoTheme.typography.titleSmall,
                    color = PicoTheme.colorScheme.labelSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onOpenSourceLauncher,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = "切换/唤起播放器")
                    }
                    Button(
                        onClick = onOpenPermissionGuide,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0x33FFFFFF),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = "权限检查")
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
        }
    }
}
