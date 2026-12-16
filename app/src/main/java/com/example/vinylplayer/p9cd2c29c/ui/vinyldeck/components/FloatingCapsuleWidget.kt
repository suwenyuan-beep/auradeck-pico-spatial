package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * Sleek Spatial Companion Dock.
 * Floats beneath the 3D Turntable, providing quick access to multi-window modules
 * (Independent Lyrics Window, Local Music Library, Settings) and track metadata,
 * while leaving all playback controls to the authentic 3D physical buttons on the deck.
 */
@Composable
fun FloatingCapsuleWidget(
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    isPlaying: Boolean,
    isLocalSource: Boolean,
    activeSourceId: String,
    showLyricsWindow: Boolean,
    showPlaylistWindow: Boolean,
    onToggleLyricsWindow: () -> Unit,
    onTogglePlaylistWindow: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchActiveApp: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF0181A22))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Status indicator LED (Amber when playing, Cool Gray when paused)
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (isPlaying) Color(0xFFFFB84D) else Color(0x66FFFFFF)),
        )

        // Track metadata info
        Column(
            modifier = Modifier.width(160.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = trackTitle,
                style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = PicoTheme.colorScheme.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = trackArtist,
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = PicoTheme.colorScheme.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "• $trackElapsed",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = PicoTheme.colorScheme.labelTertiary,
                )
            }
        }

        // Vertical divider
        Box(
            modifier = Modifier
                .size(width = 1.dp, height = 22.dp)
                .background(Color(0x22FFFFFF)),
        )

        // Module 1: Independent Draggable Lyrics Window Button
        Button(
            onClick = onToggleLyricsWindow,
            size = ButtonDefaults.Small,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (showLyricsWindow) Color(0x66FFB84D) else Color(0x25FFFFFF),
            ),
            modifier = Modifier.spatialHoverEffect(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_launch_external),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (showLyricsWindow) Color(0xFFFFB84D) else Color.White,
                )
                Text(
                    text = "歌词大屏",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (showLyricsWindow) Color(0xFFFFB84D) else Color.White,
                )
            }
        }

        // Module 2: Independent Draggable Local Music Playlist Button
        Button(
            onClick = onTogglePlaylistWindow,
            size = ButtonDefaults.Small,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (showPlaylistWindow) Color(0x664DF2FF) else Color(0x25FFFFFF),
            ),
            modifier = Modifier.spatialHoverEffect(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_queue_music),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = if (showPlaylistWindow) Color(0xFF4DF2FF) else Color.White,
                )
                Text(
                    text = "曲库窗口",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (showPlaylistWindow) Color(0xFF4DF2FF) else Color.White,
                )
            }
        }

        // Module 3: Launch Native Active Music App (QQ Music / NetEase Cloud Music)
        IconButton(
            onClick = onLaunchActiveApp,
            size = IconButtonDefaults.Small,
            modifier = Modifier.spatialHoverEffect(),
        ) {
            val iconRes = when (activeSourceId) {
                "qqmusic" -> R.drawable.ic_qqmusic_source
                "soda" -> R.drawable.ic_soda_source
                else -> R.drawable.ic_netease_source
            }
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = "唤起当前播放器",
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp),
            )
        }

        // Module 4: Settings & Visual Models (Turntable / Marshall / Crystal Aura)
        IconButton(
            onClick = onOpenSettings,
            size = IconButtonDefaults.Small,
            modifier = Modifier.spatialHoverEffect(),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_settings),
                contentDescription = "播放器设置与模型切换",
                tint = Color(0xFFE5E7EB),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
