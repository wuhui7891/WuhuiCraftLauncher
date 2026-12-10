# Wuhui Craft Launcher

一个从零原创的 Android 版 Minecraft: Java Edition 启动器。

- 🎨 UI：Google **Material 3** 风格，黑白配色，强制横屏 + 左侧导航
- 🧩 启动器本体代码**全部从零原创**，不 fork、不复制任何现有启动器
- 🏃 底层仅复用 JRE + LWJGL 运行时（运行时基础设施）

---

## ✨ 功能特性

| 模块 | 说明 |
|------|------|
| 🏠 主界面 | 横屏左右分栏，左侧侧边导航，Material 3 主题（跟随系统/浅色/深色） |
| 👤 账户 | 离线登录 + 外置登录（authlib-injector / Yggdrasil），账户本地管理 |
| 📥 下载中心 | 搜索并下载 Modrinth 模组 / 资源包 / 整合包 / 光影 |
| 📰 资讯 | Minecraft 官方新闻（Mojang 资讯源，含配图） |
| 🎮 键位 | FCL 键位文件导入（按钮/方向键/按键映射） |
| 🎵 音乐库 | 导入本地音频并播放 |
| 🌐 陶瓦联机 | EasyTier 组网跨网络联机（创建房间 / 邀请码加入） |
| ⚙️ 设置 | 主题、内存分配、自定义游戏目录等 |
| 🚀 启动引擎 | 版本下载、启动参数拼接、JVM 启动、JRE/LWJGL 运行时 |

---

## 🛠 技术栈

- **语言 / UI**：Kotlin · Jetpack Compose · Material 3
- **网络**：OkHttp
- **下载**：BMCLAPI 镜像（版本 / 资源 / 依赖库）
- **联机**：EasyTier（组网）+ Android VpnService
- **运行时**：ARM JRE（PojavLauncher 编译的 OpenJDK）+ ARM LWJGL 图形栈（gl4es / ANGLE / vgpu）

---

## 📦 下载

最新构建 APK：

👉 [Releases 页面](https://github.com/wuhui7891/WuhuiCraftLauncher/releases)

> 每次 push 到 master 都会通过 GitHub Actions 自动构建并发布。

---

## 🔧 本地构建

```bash
git clone https://github.com/wuhui7891/WuhuiCraftLauncher.git
cd WuhuiCraftLauncher
# 用 Android Studio 打开，或：
gradle :app:assembleDebug
```

要求：JDK 17、Android SDK（compileSdk 35）。

---

## 📝 关于「从零原创」

本项目**启动器本体代码**全部从零编写，不 fork、不复制 FCL / PojavLauncher / HMCL 等任何现有启动器的代码，包括：

- UI 与导航
- 登录认证（Yggdrasil 协议客户端）
- 版本 / 资源 / 模组下载器
- 键位解析器
- 启动参数拼接器
- JVM 启动器
- 联机 VpnService 集成

底层仅复用两类**运行时基础设施**（类比「跑游戏要先装 Java」，不属于启动器代码）：

1. **ARM JRE** — PojavLauncher 编译的 OpenJDK for Android
2. **ARM LWJGL 图形栈** — gl4es / ANGLE / vgpu 等原生库

---

## ⚠️ 免责声明

本项目仅供学习与交流使用。请通过官方渠道购买正版 Minecraft，本启动器不提供任何游戏资源。
