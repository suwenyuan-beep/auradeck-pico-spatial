package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * 播放器陈列展厅 (Player Gallery Panel)
 * 践行“一机一设”原则：展示每一款播放设备专属的独立机体、封面展示形态、信息屏幕、实体控制硬件与声光律动。
 */
@Composable
fun PlayerGalleryPanel(
    selectedVisualModel: PlayerVisualModel,
    onSelectModel: (PlayerVisualModel) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(820.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF212151E))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "📻",
                        fontSize = 24.sp,
                    )
                    Column {
                        Text(
                            text = "播放器陈列展厅",
                            style = PicoTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = "一机一设 · 独立机体结构 · 专属屏幕 · 实体控制硬件 · 声学共振",
                            style = PicoTheme.typography.bodySmall,
                            color = PicoTheme.colorScheme.labelSecondary,
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "关闭展厅",
                        tint = Color(0xFFD1D5DB),
                    )
                }
            }

            // Horizontal Showcase Cards Row
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(PlayerVisualModel.entries) { model ->
                    PlayerModelShowcaseCard(
                        model = model,
                        isSelected = model == selectedVisualModel,
                        onSelect = { onSelectModel(model) },
                    )
                }
            }

            // Bottom Footnote
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "提示：切换播放器将重构当前空间中的 3D 实体模型与对应的物理交互按键",
                    style = PicoTheme.typography.labelSmall,
                    color = PicoTheme.colorScheme.labelTertiary,
                )
                Text(
                    text = "4 款专属声学硬件已就绪",
                    style = PicoTheme.typography.labelSmall,
                    color = Color(0xFF38BDF8),
                )
            }
        }
    }
}

@Composable
private fun PlayerModelShowcaseCard(
    model: PlayerVisualModel,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = Color(android.graphics.Color.parseColor(model.accentColorHex))

    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, accentColor, RoundedCornerShape(18.dp))
    } else {
        Modifier.border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
    }

    Box(
        modifier = modifier
            .width(360.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(borderModifier)
            .background(
                if (isSelected) {
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.15f),
                            Color(0xCC181C26),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x88202533),
                            Color(0xCC161922),
                        ),
                    )
                },
            )
            .spatialHoverEffect()
            .clickable { onSelect() }
            .padding(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card Top Row: Title + Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = model.displayName,
                        style = PicoTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = model.categoryTitle.uppercase(),
                        style = PicoTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        ),
                        color = accentColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) accentColor else Color(0x33FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isSelected) "当前使用中" else model.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color(0xFF0F172A) else Color.White,
                    )
                }
            }

            // Device Description
            Text(
                text = model.description,
                style = PicoTheme.typography.bodySmall,
                color = Color(0xFFB0B7C3),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Independent Design Specs Table (一机一设规范)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x400A0D14))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SpecItem(icon = "💿", label = "封面展示", desc = model.coverStyle)
                SpecItem(icon = "📟", label = "屏幕载体", desc = model.screenStyle)
                SpecItem(icon = "🎛️", label = "物理操控", desc = model.controlStyle)
                SpecItem(icon = "⚡", label = "声光律动", desc = model.visualizerStyleDesc)
            }

            // Tag Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                model.tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x22FFFFFF))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "#$tag",
                            fontSize = 10.sp,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action Button
            Button(
                onClick = onSelect,
                modifier = Modifier.fillMaxWidth().spatialHoverEffect(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) accentColor else Color(0x33FFFFFF),
                    contentColor = if (isSelected) Color(0xFF0F172A) else Color.White,
                ),
            ) {
                Text(
                    text = if (isSelected) "✓ 正在空间中使用" else "📻 启用此播放器",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun SpecItem(
    icon: String,
    label: String,
    desc: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = icon,
            fontSize = 11.sp,
        )
        Text(
            text = "$label:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF94A3B8),
            modifier = Modifier.width(52.dp),
        )
        Text(
            text = desc,
            fontSize = 11.sp,
            color = Color(0xFFE2E8F0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
