package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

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
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

@Composable
fun LocalMusicPlaylistPanel(
    localSongs: List<LocalSongItem>,
    currentSong: LocalSongItem?,
    isPlaying: Boolean,
    isScanning: Boolean,
    onSelectSong: (LocalSongItem) -> Unit,
    onRescan: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF0181A22))
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_music_note),
                        contentDescription = "本地音乐",
                        tint = VinylPlayerColors.lyricActiveAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "本地音乐库 (${localSongs.size} 首)",
                        style = PicoTheme.typography.headlineSmall,
                        color = PicoTheme.colorScheme.labelPrimary,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "关闭",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Path & Rescan Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "目录: /sdcard/Music",
                    style = PicoTheme.typography.bodySmall,
                    color = PicoTheme.colorScheme.labelSecondary,
                )
                Button(
                    onClick = onRescan,
                    size = ButtonDefaults.Small,
                ) {
                    Text(text = if (isScanning) "扫描中…" else "重新扫描")
                }
            }

            // Song List
            if (localSongs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "未在本地 /sdcard/Music 发现音频文件",
                            style = PicoTheme.typography.bodyMedium,
                            color = PicoTheme.colorScheme.labelSecondary,
                        )
                        Text(
                            text = "可将 mp3/flac 歌曲和同名 .lrc 放入 PICO 的 Music 文件夹",
                            style = PicoTheme.typography.bodySmall,
                            color = PicoTheme.colorScheme.labelTertiary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(localSongs) { _, song ->
                        val isSelected = song.filePath == currentSong?.filePath
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) Color(0x33FFB84D) else Color(0x18FFFFFF))
                                .clickable { onSelectSong(song) }
                                .spatialHoverEffect()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Track number or playing animation icon
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) VinylPlayerColors.lyricActiveAmber else Color(0x33FFFFFF)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            id = if (isSelected && isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                                        ),
                                        contentDescription = null,
                                        tint = if (isSelected) Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                // Title and artist
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = song.title,
                                        style = PicoTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) VinylPlayerColors.lyricActiveAmber else PicoTheme.colorScheme.labelPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = song.artist,
                                            style = PicoTheme.typography.bodySmall,
                                            color = PicoTheme.colorScheme.labelSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (song.hasLrc) {
                                            Text(
                                                text = "• LRC歌词",
                                                style = PicoTheme.typography.bodySmall,
                                                color = Color(0xFF64D2FF),
                                            )
                                        }
                                    }
                                }

                                // Duration
                                val durSec = (song.durationMs / 1000).toInt()
                                if (durSec > 0) {
                                    Text(
                                        text = String.format("%02d:%02d", durSec / 60, durSec % 60),
                                        style = PicoTheme.typography.bodySmall,
                                        color = PicoTheme.colorScheme.labelTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
