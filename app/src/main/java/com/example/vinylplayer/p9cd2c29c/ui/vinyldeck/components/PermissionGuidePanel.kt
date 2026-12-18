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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.ResetConfirmationSpec
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.AlertDialog
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * Scheme B Frosted Glass Permission Center & Link Diagnostics Panel.
 * Rendered inline inside the Top Frosted Glass Panel (no modal bleed-through).
 */
@Composable
fun PermissionGuidePanel(
    showResetConfirmDialog: Boolean,
    resetConfirmation: ResetConfirmationSpec,
    onReturnToDeck: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onRefreshPermissionGuide: () -> Unit,
    onLaunchBackgroundSource: () -> Unit,
    onRequestResetSessionConfirm: () -> Unit,
    onDismissResetSessionConfirm: () -> Unit,
    onConfirmResetSession: () -> Unit,
    hasLocalAudioPermission: Boolean = true,
    isNotificationPermissionGranted: Boolean = false,
    onRequestLocalAudioPermission: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val allGranted = hasLocalAudioPermission && isNotificationPermissionGranted
    val statusColor = if (allGranted) Color(0xFF34D399) else Color(0xFFFBBF24)
    val statusText = if (allGranted) "全部权限已就绪" else "仍有权限待开启"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "权限诊断顶部导航栏" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "权限中心与联动诊断",
                    style = PicoTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )

                // Status Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.22f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusText,
                        style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }

            // Close / Return Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onReturnToDeck)
                    .semantics { contentDescription = "返回3D黑胶唱机主视图" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "关闭",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // 2. Two Core Permission Cards (Side-by-side Frosted Glass)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PermissionGlassCard(
                iconRes = R.drawable.ic_music_note,
                accentColor = Color(0xFF38BDF8),
                title = "本地音频读取权限",
                description = "用于扫描头盔本地文件夹中的离线音乐、专辑封面与 .lrc 歌词文件。",
                isGranted = hasLocalAudioPermission,
                grantedLabel = "已授权 · 可扫描本地音乐",
                pendingLabel = "未授权 · 无法读取本地歌曲",
                actionLabel = if (hasLocalAudioPermission) "重新检查" else "一键授权",
                onAction = onRequestLocalAudioPermission,
                modifier = Modifier.weight(1f),
            )

            PermissionGlassCard(
                iconRes = R.drawable.ic_launch_external,
                accentColor = Color(0xFFA855F7),
                title = "媒体通知监听权限",
                description = "用于同步汽水音乐 / 网易云音乐 / QQ 音乐的歌名、封面、歌词与切歌控制，需在系统「通知使用权」中打开开关。",
                isGranted = isNotificationPermissionGranted,
                grantedLabel = "已开启 · 可同步外部播放器",
                pendingLabel = "未开启 · 外部歌词无法同步",
                actionLabel = if (isNotificationPermissionGranted) "前往设置核对" else "前往系统开启",
                onAction = onGrantNotificationAccess,
                modifier = Modifier.weight(1f),
            )
        }

        // 3. Helpful Tip Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8)),
            )
            Text(
                text = "联动小贴士：在汽水音乐 / 网易云音乐 / QQ 音乐设置中开启「车载蓝牙歌词」后，可与本应用双通道歌词实时互补。",
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Bottom Action Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassActionPill(
                    label = "刷新状态",
                    onClick = onRefreshPermissionGuide,
                    accent = Color.White.copy(alpha = 0.20f),
                )
                GlassActionPill(
                    label = "唤醒后台音源",
                    onClick = onLaunchBackgroundSource,
                    accent = Color(0xFF38BDF8).copy(alpha = 0.35f),
                )
            }

            GlassActionPill(
                label = "重置会话与歌词缓存",
                onClick = onRequestResetSessionConfirm,
                accent = Color(0xFFF59E0B).copy(alpha = 0.28f),
                borderColor = Color(0xFFFBBF24).copy(alpha = 0.50f),
                modifier = Modifier.semantics {
                    contentDescription = "重置后台媒体会话绑定（需弹窗确认）"
                },
            )
        }
    }

    // Confirmation Dialog for Reset Session
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissResetSessionConfirm,
            title = { Text(text = resetConfirmation.title) },
            content = { Text(text = resetConfirmation.body) },
            buttons = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onDismissResetSessionConfirm,
                        size = ButtonDefaults.Small,
                    ) {
                        Text(text = resetConfirmation.cancelLabel)
                    }
                    Button(
                        onClick = onConfirmResetSession,
                        size = ButtonDefaults.Small,
                    ) {
                        Text(text = resetConfirmation.confirmLabel)
                    }
                }
            },
        )
    }
}

@Composable
private fun PermissionGlassCard(
    iconRes: Int,
    accentColor: Color,
    title: String,
    description: String,
    isGranted: Boolean,
    grantedLabel: String,
    pendingLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeColor = if (isGranted) Color(0xFF34D399) else Color(0xFFFBBF24)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.28f))
                            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeColor.copy(alpha = 0.24f))
                        .border(1.dp, badgeColor.copy(alpha = 0.60f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isGranted) "已开启" else "待开启",
                        style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            Text(
                text = description,
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = if (isGranted) grantedLabel else pendingLabel,
                style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = badgeColor,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isGranted) Color.White.copy(alpha = 0.16f)
                    else Color(0xFF06B6D4).copy(alpha = 0.65f),
                )
                .border(
                    1.dp,
                    if (isGranted) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.58f),
                    RoundedCornerShape(14.dp),
                )
                .spatialHoverEffect()
                .clickable(onClick = onAction)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun GlassActionPill(
    label: String,
    onClick: () -> Unit,
    accent: Color,
    borderColor: Color = Color.White.copy(alpha = 0.32f),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
        )
    }
}
