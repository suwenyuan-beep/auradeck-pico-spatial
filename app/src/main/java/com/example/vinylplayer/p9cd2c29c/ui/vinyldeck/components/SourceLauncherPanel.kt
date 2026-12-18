package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerCandidate
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

private val CardGlass = Color.White.copy(alpha = 0.14f)
private val CardGlassBorder = Color.White.copy(alpha = 0.30f)
private val NeteaseCoral = Color(0xFFFF5A4E)
private val QqEmerald = Color(0xFF22C55E)
private val CyanAccent = Color(0xFF38BDF8)
private val AmberWarn = Color(0xFFFFB84D)

/**
 * Redesigned Scheme B Frosted Glass External Audio Source Manager ("外部音源管理").
 */
@Composable
fun SourceLauncherPanel(
    sourceSessionStatus: String,
    installedOnlyMode: Boolean,
    defaultFallbackPackage: String,
    installedPlayers: List<InstalledPlayerCandidate>,
    onReturnToDeck: () -> Unit,
    onOpenPermissionFromLauncher: () -> Unit,
    onLaunchNeteaseApp: () -> Unit,
    onLaunchQqMusicApp: () -> Unit,
    onLaunchSodaMusicApp: () -> Unit = {},
    onLaunchCustomPackage: (String) -> Unit,
    onWakeActiveSource: () -> Unit,
    isPermissionGranted: Boolean = true,
    activeSourceName: String = "未连接",
    onOpenNotificationPermission: () -> Unit = onOpenPermissionFromLauncher,
    modifier: Modifier = Modifier,
) {
    val isConnected = activeSourceName.isNotBlank() &&
        !activeSourceName.contains("未") &&
        !activeSourceName.contains("离线")

    val neteaseCandidate = installedPlayers.firstOrNull { it.packageName == "com.netease.cloudmusic" }
    val qqCandidate = installedPlayers.firstOrNull { it.packageName == "com.tencent.qqmusic" }
    val sodaCandidate = installedPlayers.firstOrNull { it.packageName == "com.luna.music" }
    val extraPlayers = installedPlayers.filter {
        it.packageName != "com.netease.cloudmusic" &&
            it.packageName != "com.tencent.qqmusic" &&
            it.packageName != "com.luna.music"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "外部音源管理",
                    style = PicoTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) QqEmerald else AmberWarn),
                    )
                    Text(
                        text = if (isConnected) "已连接 · $activeSourceName" else "待连接 · 请打开音乐 App",
                        style = PicoTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardGlass)
                        .border(1.dp, CardGlassBorder, RoundedCornerShape(16.dp))
                        .spatialHoverEffect()
                        .clickable(onClick = onOpenPermissionFromLauncher)
                        .semantics { contentDescription = "权限诊断" }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "权限诊断",
                        style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CardGlass)
                        .border(1.dp, CardGlassBorder, CircleShape)
                        .spatialHoverEffect()
                        .clickable(onClick = onReturnToDeck)
                        .semantics { contentDescription = "关闭" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✕",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        // 2. Notification Permission Banner (shown whenever notification listener is not enabled)
        if (!isPermissionGranted) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmberWarn.copy(alpha = 0.22f))
                    .border(1.dp, AmberWarn.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "通知监听权限未开启 · 外部 App 歌名、歌词与遥控切歌暂不可用",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberWarn.copy(alpha = 0.42f))
                        .border(1.dp, AmberWarn, RoundedCornerShape(12.dp))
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
        }

        // 3. Primary Quick-Link Music Apps (2 Wide Frosted Cards)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "快捷联动音乐 App",
                style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.90f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val sodaActive = activeSourceName.contains("汽水")
                SourceAppPrimaryCard(
                    title = "汽水音乐",
                    subtitle = when {
                        sodaActive -> "后台运行中 · 正在同步歌词与封面"
                        sodaCandidate != null -> "已安装 · 点击一键唤起并连接"
                        else -> "未检测到安装 · 点击尝试唤起"
                    },
                    badgeColor = Color(0xFF00E5B4),
                    buttonText = if (sodaActive) "切回应用" else "一键打开",
                    isPrimaryHighlight = sodaActive,
                    onClick = onLaunchSodaMusicApp,
                    modifier = Modifier.weight(1f),
                )

                val neteaseActive = activeSourceName.contains("网易云")
                SourceAppPrimaryCard(
                    title = "网易云音乐",
                    subtitle = when {
                        neteaseActive -> "后台运行中 · 正在同步歌词与封面"
                        neteaseCandidate != null -> "已安装 · 点击一键唤起并连接"
                        else -> "未检测到安装 · 点击尝试唤起"
                    },
                    badgeColor = NeteaseCoral,
                    buttonText = if (neteaseActive) "切回应用" else "打开应用",
                    isPrimaryHighlight = neteaseActive,
                    onClick = onLaunchNeteaseApp,
                    modifier = Modifier.weight(1f),
                )

                val qqActive = activeSourceName.contains("QQ")
                SourceAppPrimaryCard(
                    title = "QQ 音乐",
                    subtitle = when {
                        qqActive -> "后台运行中 · 正在同步歌词与封面"
                        qqCandidate != null -> "已安装 · 点击一键唤起并连接"
                        else -> "未检测到安装 · 点击尝试唤起"
                    },
                    badgeColor = QqEmerald,
                    buttonText = if (qqActive) "切回应用" else "一键打开",
                    isPrimaryHighlight = qqActive,
                    onClick = onLaunchQqMusicApp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 4. More Installed Audio Apps
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "更多已安装音频应用",
                style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.90f),
            )
            if (extraPlayers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = if (installedOnlyMode) {
                            "暂未扫描到其他第三方音频 App（已安装 Spotify、Apple Music 等将自动显示于此）"
                        } else {
                            "默认回退包名：$defaultFallbackPackage"
                        },
                        style = PicoTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(extraPlayers, key = { it.packageName }) { player ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardGlass)
                                .border(1.dp, CardGlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyanAccent.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_music_note),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = player.displayName,
                                style = PicoTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                                    .spatialHoverEffect()
                                    .clickable { onLaunchCustomPackage(player.packageName) }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "打开",
                                    style = PicoTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Bottom Tip & One-Tap Wake Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "在音乐 App 中开启「车载蓝牙歌词」，即可在此空间面板同步显示歌词、封面与切歌控制",
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(CyanAccent.copy(alpha = 0.72f), Color(0xFF06B6D4).copy(alpha = 0.82f)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .spatialHoverEffect()
                    .clickable(onClick = onWakeActiveSource)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "一键唤起当前音源",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SourceAppPrimaryCard(
    title: String,
    subtitle: String,
    badgeColor: Color,
    buttonText: String,
    isPrimaryHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isPrimaryHighlight) badgeColor.copy(alpha = 0.16f) else CardGlass,
            )
            .border(
                width = if (isPrimaryHighlight) 1.5.dp else 1.dp,
                color = if (isPrimaryHighlight) badgeColor.copy(alpha = 0.75f) else CardGlassBorder,
                shape = RoundedCornerShape(18.dp),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_music_note),
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    style = PicoTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isPrimaryHighlight) badgeColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                )
                .border(
                    1.dp,
                    if (isPrimaryHighlight) Color.White.copy(alpha = 0.55f) else CardGlassBorder,
                    RoundedCornerShape(14.dp),
                )
                .spatialHoverEffect()
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = buttonText,
                style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
    }
}
