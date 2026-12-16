# 声境 · AuraDeck — PICO OS 6 空间黑胶音乐台

**声境 · AuraDeck** 是一款基于 **PICO Spatial SDK** 与 **SpatialUI (Jetpack Compose)** 构建的空间计算音乐播放器与后台伴听中枢。它既可以在 **Shared Space（多任务共享空间）** 中作为桌面 3D 实体摆件伴听本地曲库或网易云/QQ 音乐，也支持一键进入 **Full Space（沉浸音乐舞台 Stage）** 体验 360° 音浪环绕。

---

## 核心特性（对标 PICO 空间应用架构）

### 1. 五窗口 + 沉浸舞台多容器协同
- **`main` (Volumetric 3D 体积窗)**：桌面级 3D 实体播放器摆件，支持轻点盘面播放/暂停、实体物理按键按压回弹、动态 OLED 跑马屏与底部 `Augment` 快捷控台。
- **`DesktopLyricWindow` (Planar 透明悬浮窗)**：独立可拖拽的 3D 桌面悬浮歌词胶囊，支持 5 套主题配色。
- **`MainHubWindow` (Planar 主控驾驶舱)**：严格遵循 PICO `SpatialUI` 规范（原生 `Material.Regular` 玻璃、`TabBar` 视点跟随 `followViewpoints`、动态封面氛围光、实时频谱条、展厅/曲库/空间声场四维导航）。
- **`PlaylistWindow` (Planar 独立曲库窗)**：独立可拖拽本地音频列表。
- **`VisualizerWindow` (Volumetric 3D 声波星环窗)**：24 柱 3D 立体频谱与双层能量环，支持一键切换 3 种可视化风格。
- **`immersive_concert_stage` (`Stage` 全浸音乐舞台)**：支持 MR 混合现实到 Full Space 全沉浸平滑过渡（`Immersion(0..100)`），呈现 32 柱 360° 环绕立体声浪舞台与悬浮播控坞。

### 2. 一机一设 · 5 款差异化 3D 实体播放器
全部在 [SpatialPlayerModelBuilders.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/ui/vinyldeck/components/SpatialPlayerModelBuilders.kt) 中独立建模与驱动：
1. **经典胡桃木黑胶唱机 (`CLASSIC_VINYL`)**：12 寸旋转黑胶 + 动态封面圆标 + 播放自动摆入/暂停抬起的精密黄铜唱臂。
2. **赛博朋克能量台 (`CYBERPUNK_DECK`)**：高精 PBR 底座 + 悬浮全息光盘 + 双轨能量环 + 16 柱环形 FFT 频谱。
3. **复古电子管 Hi-Fi 胆机 (`RETRO_TUBE_AMP`)**：立式唱片封套 + 双真实摆动动圈 VU 表针 + 随低频呼吸的透明真空管灯丝。
4. **北欧极简极光音响 (`BAUHAUS_MINIMALIST`)**：无重力悬浮方片封面 + 哑光微孔点阵屏 + 透明声学极光柱。
5. **透明机械磁带随身听 (`RETRO_WALKMAN`)**：透明亚克力磁带仓 + 双旋转磁带齿轮 + 侧面 8 段实时电平 LED 灯条。

### 3. 真实音频 FFT 与空间声场 (`ObjectAudioComponent`)
- **真实频谱驱动**：[MusicVisualizerEngine.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/platform/MusicVisualizerEngine.kt) 优先挂载 `android.media.audiofx.Visualizer` 实时 FFT（绑定本地 `MediaPlayer.audioSessionId`），在第三方应用受限时优雅降级为节奏律动引擎。
- **可调空间声场**：支持 `桌面近场监听`、`房间环绕声场`、`沉浸音乐厅` 三种 `ObjectAudioComponent` 方向性与混响衰减模式。

---

## 二次开发与开源扩展指南
- **新增实体播放器皮肤**：在 `PlayerVisualModel`（[VinylDeckModels.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/domain/model/VinylDeckModels.kt)）添加枚举项，并在 `SpatialPlayerModelBuilders.kt` 中新增对应的 3D `Entity` 装配函数即可。
- **自定义预设外部音乐源**：编辑 `app/src/main/assets/music_players_config.json` 即可增删包名与展示名称。
- **编译与运行**：
  ```bash
  ./gradlew :app:assembleDebug
  ```

---

## 内置示例音频授权声明（Music Attribution）
- **Swansong / Already There / Cherubs / Let It In** — Music by **Josh Woodward** (`https://www.joshwoodward.com/`), licensed under **Creative Commons Attribution 4.0 International (CC BY 4.0)**.
- 如内置 **シャイニングスター (Shining Star)** — **音楽：魔王魂** (`https://maou.audio/`).
