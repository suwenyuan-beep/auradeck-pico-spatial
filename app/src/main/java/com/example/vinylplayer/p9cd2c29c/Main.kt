package com.example.vinylplayer.p9cd2c29c

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.example.vinylplayer.p9cd2c29c.platform.DesktopLyricWindowActivity
import com.example.vinylplayer.p9cd2c29c.platform.MainHubWindowActivity
import com.example.vinylplayer.p9cd2c29c.platform.VinylTurntableWindowActivity
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.MainHubCenterScreen
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows.DebugStageBroadcastHook
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows.DesktopLyricStandaloneWindow
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows.ImmersiveMusicStageWindow
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows.VinylTurntableStandaloneWindow
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.Immersion
import com.pico.spatial.ui.foundation.dsl.Placement
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize

const val STAGE_CONCERT_ID = "immersive_concert_stage"
const val TURNTABLE_WINDOW_ID = "VinylTurntableWindow"
const val MAIN_HUB_SUMMON_ID = "MainHubSummonWindow"

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        // 1. Primary Startup Window: Main Planar Hub Panel (with Cold-Start Splash Screen bound here)
        DefaultWindowContainer {
            PicoTheme {
                DebugStageBroadcastHook()
                MainHubCenterScreen()
            }
        }

        // 1b. Summoned Main Planar Hub Window: Opened from the 3D Volumetric Player, snapped to its RIGHT!
        WindowContainer(
            id = MAIN_HUB_SUMMON_ID,
            form = Form.Planar,
            defaultSize = WindowContainerSize(width = 1040.dp, height = 680.dp),
            enableMaterialBackground = false,
            targetActivity = MainHubWindowActivity::class.java,
            placement = {
                val turntable = containers.firstOrNull { it.id == TURNTABLE_WINDOW_ID }
                if (turntable != null) {
                    Placement.right(turntable, offset = 28.dp)
                } else {
                    Placement.none()
                }
            },
        ) {
            PicoTheme {
                MainHubCenterScreen()
            }
        }

        // 2. 3D Volumetric Music Player Component: Automatically opened alongside Main Hub, positioned on its LEFT!
        WindowContainer(
            id = TURNTABLE_WINDOW_ID,
            form = Form.Volumetric,
            resizeType = ContainerResizeType.ContentSize,
            defaultSize = WindowContainerSize(width = 640.dp, height = 427.dp, depth = 427.dp),
            enableMaterialBackground = false,
            targetActivity = VinylTurntableWindowActivity::class.java,
            placement = {
                val mainHub = containers.firstOrNull { it.id == "main" || it.id == MAIN_HUB_SUMMON_ID }
                if (mainHub != null) {
                    Placement.left(mainHub, offset = 28.dp)
                } else {
                    Placement.none()
                }
            },
        ) {
            Box(
                modifier = Modifier.windowConstraints(
                    minWidth = 320.dp,
                    minHeight = 320.dp,
                    maxWidth = 2400.dp,
                    maxHeight = 1600.dp,
                ),
            ) {
                PicoTheme {
                    VinylTurntableStandaloneWindow()
                }
            }
        }

        // 3. 3D Desktop Single-Line Lyric Capsule Window: Positioned to the RIGHT of Main Hub
        WindowContainer(
            id = "DesktopLyricWindow",
            form = Form.Planar,
            defaultSize = WindowContainerSize(width = 640.dp, height = 148.dp),
            enableMaterialBackground = false,
            targetActivity = DesktopLyricWindowActivity::class.java,
            placement = {
                val mainHub = containers.firstOrNull { it.id == "main" || it.id == MAIN_HUB_SUMMON_ID }
                val turntable = containers.firstOrNull { it.id == TURNTABLE_WINDOW_ID }
                when {
                    mainHub != null -> Placement.right(mainHub, offset = 24.dp)
                    turntable != null -> Placement.right(turntable, offset = 24.dp)
                    else -> Placement.none()
                }
            },
        ) {
            DesktopLyricStandaloneWindow()
        }

        // 4. Full Space Immersive Music Concert Stage (Environment x Effect)
        Stage(
            id = STAGE_CONCERT_ID,
            immersion = Immersion(default = 0, min = 0, max = 100),
        ) {
            PicoTheme {
                ImmersiveMusicStageWindow()
            }
        }
    }
