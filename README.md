# 声境 · AuraDeck — PICO OS 6 空间黑胶音乐台

> **【PICO Space Program 参赛作品】**  
> 一款基于 **PICO Spatial SDK** 与 **SpatialUI (Jetpack Compose)** 打造的 PICO OS 6 原生空间计算 3D 黑胶音乐播放器与沉浸私享视听空间。

---

## 项目简介

**声境 · AuraDeck** 将实体 Hi-Fi 音响美学与空间计算交互融为一体：

- **Shared Space（多任务共享空间）**：以真实比例的 3D 实体黑胶唱机、留声机、iPod Classic 与悬浮声波雕塑摆放在你的桌面或空中，支持本地音乐库播放及外部音乐 App（网易云音乐 / QQ 音乐 / 酷狗 / 汽水音乐等）后台联动控台。
- **Full Space（靛蓝私享影院沉浸空间）**：一键进入高精度烘焙的 3D 私人影音室，巨幕电视实时呈现专辑封面、动态歌词与播控交互，支持自由漫游与视角微调。

---

## 核心特性

### 1. 12 款差异化 3D 空间实体播放器
全部在 [SpatialPlayerModelBuilders.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/ui/vinyldeck/components/SpatialPlayerModelBuilders.kt) 与 [SpatialPlayer3DStage.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/ui/vinyldeck/components/SpatialPlayer3DStage.kt) 中独立建模、材质渲染与实时驱动：

1. **Yamaha TT-300 经典直驱黑胶机（默认旗舰）**：高精度 5 通道 PBR 实体建模，33⅓ RPM 匀速旋转黑胶 + 实时专辑封面，支持 60fps 唱臂落针入轨动画与落针延迟出声。
2. **经典胡桃木黑胶唱机**：北美黑胡桃实木底座 + 12 寸黑胶 + 黄铜机械唱臂落针联动 + 复古液晶状态条。
3. **声境金环雕像黑胶 · Sculpture**：直立艺术黑胶盘面与立体悬浮音符星芒，前置实体切歌金属键。
4. **复古铜号留声机 · Gramophone**：雕花胡桃木底座 + 锻铜大喇叭 + 侧置联动手摇柄。
5. **立式三脚架炫彩黑胶 · Tripod**：浅橡木三脚支架 + 乳白流光 RGB 氛围环 + 竖置微音轨黑胶。
6. **经典银白 iPod Classic 7 代**：阳极氧化铝机身 + 4:3 实时彩屏封面 + 可点击 Click Wheel 控台。
7. **极简透明玻璃歌词音箱 · Prism**：无边框高透玻璃悬浮歌词幕墙 + 底座左右实体切歌按键。
8. **悬浮光环黑胶 · Aura**：无底座悬浮黑胶 + 56 柱暖金对数频段 FFT 频谱 + 浮空同步歌词。
9. **极光声波流体星环 · Ribbon**：108 柱极光渐变流动音柱 + 微重力悬浮方形水晶封面。
10. **悬浮日冕放射音场 · Eclipse**：72 柱 360° 径向日冕音浪 + 双公转星轨。
11. **环抱式全息音浪舞台 · Stage**：150° 弧形 48 柱全息均衡器光墙 + 悬浮媒体卡。
12. **极简白线五环波纹 · Pulse**：48 根高频竖针 + 4 层径向雷达扫绘三维山峰线框。

### 2. 多容器空间协同架构
- **3D 体积播放器窗（Volumetric Window）**：支持系统原生空间缩放把手（`ContainerResizeType.ContentSize`）、实体触控点击与底部折叠快捷 `Augment` 控台。
- **主控驾驶舱（MainHub Planar Window）**：严格遵循 PICO SpatialUI 规范，支持本地音乐库管理、外部音乐源切换、3D 展厅切换、沉浸舞台入口与桌面歌词/权限设置。
- **独立 3D 桌面悬浮歌词窗**：支持 4 种空间排版样式与自定义主题色，可独立拖拽摆放。
- **靛蓝私享影院沉浸房（Immersive Stage）**：高精度烘焙 PBR 室内空间，支持巨幕电视实时播控、电视开关、歌词显示与一键退出沉浸。

### 3. 对数音乐频段 FFT 实时可视化
- [MusicVisualizerEngine.kt](app/src/main/java/com/example/vinylplayer/p9cd2c29c/platform/MusicVisualizerEngine.kt) 基于 `android.media.audiofx.Visualizer` 对 40 Hz–10 kHz 音乐频段进行对数分频与 VU 平滑包络，驱动所有 3D 音柱、低音单元与光环实时律动。
- 支持用户将本地歌曲按文件夹放入设备的 `Music` 目录自动扫描加载，并支持读取内嵌/自定义封面与 `.lrc` 歌词。

---

## 构建与运行

- **包名 (`applicationId`)**：`com.yuha.auradeck`
- **最低系统要求**：PICO OS 6（Android API 32+）
- **构建 Release APK**：
  ```bash
  ./gradlew assembleRelease
  ```
- **构建 Debug APK**：
  ```bash
  ./gradlew assembleDebug
  ```

---

## 素材与音乐授权声明（Attribution）

- **Built-in Demo Tracks** — *Swansong*, *Already There*, *Cherubs*, *Let It In* by **Josh Woodward** (`https://www.joshwoodward.com/`), licensed under **Creative Commons Attribution 4.0 International (CC BY 4.0)**.
- **3D Model Reference** — *Yamaha TT-300 Record Player* (adapted and optimized for PICO OS 6 mobile real-time rendering).
