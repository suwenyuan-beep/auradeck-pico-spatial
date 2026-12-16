package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * Pure Immersive Environment Switcher Tab (更换听歌现场的 3D 环境模型).
 * Selecting a VR room environment opens Immersive Stage while keeping the Main Hub panel open.
 * Selecting REAL_MR returns to transparent real-world MR passthrough (no darkening).
 */
@Composable
fun StageGalleryTabView(
    selectedEnvironment: StageEnvironmentMode,
    isStageOpen: Boolean,
    onSelectEnvironment: (StageEnvironmentMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "沉浸听歌环境",
                    style = PicoTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = "切换现实 MR 透视或独立 3D 虚拟听歌空间 · 进入沉浸模式后主界面保持开启，关闭主界面自动显示底部极简控台",
                    style = PicoTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(selectedEnvironment.accentColor.copy(alpha = 0.24f))
                    .border(1.dp, selectedEnvironment.accentColor.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "当前：${selectedEnvironment.shortLabel}",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }

        // Pure Environment Cards Grid (2 columns — stretches vertically to fill screen when 1 row)
        val envRows = StageEnvironmentMode.entries.chunked(2)
        if (envRows.size == 1) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                envRows.first().forEach { env ->
                    EnvironmentGalleryCard(
                        env = env,
                        isSelected = env == selectedEnvironment,
                        onClick = { onSelectEnvironment(env) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                envRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowItems.forEach { env ->
                            EnvironmentGalleryCard(
                                env = env,
                                isSelected = env == selectedEnvironment,
                                onClick = { onSelectEnvironment(env) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(240.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentGalleryCard(
    env: StageEnvironmentMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0C1220))
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) env.accentColor else Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(20.dp),
            )
            .spatialHoverEffect()
            .clickable(onClick = onClick),
    ) {
        if (env.previewRes != null) {
            Image(
                painter = painterResource(id = env.previewRes),
                contentDescription = env.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Minimalist clean MR passthrough card backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                env.accentColor.copy(alpha = 0.34f),
                                Color(0xFF101827),
                                Color(0xFF090E18),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(env.accentColor.copy(alpha = 0.14f))
                        .border(1.5.dp, env.accentColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "MR",
                        style = PicoTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        ),
                        color = env.lyricGlowColor,
                    )
                }
            }
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.84f),
                    ),
                ),
        )

        // Top-right badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isSelected) env.accentColor.copy(alpha = 0.90f)
                    else Color.Black.copy(alpha = 0.52f),
                )
                .border(
                    width = 1.dp,
                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = if (isSelected) "当前使用" else if (env.isPureVr) "VR 3D 空间" else "MR 透视",
                style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) Color(0xFF0A0F1A) else Color.White,
            )
        }

        // Bottom title & description
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = env.label,
                style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = env.description,
                style = PicoTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
