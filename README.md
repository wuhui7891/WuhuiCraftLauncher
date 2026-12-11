# Wuhui Craft Launcher

Android 版 Minecraft: Java Edition 启动器。UI 为 Material 3 黑白灰风格，强制横屏 + 左侧导航。

- 🎨 **UI**：Jetpack Compose · Material 3，横屏、左侧紧凑侧边栏
- 🧩 **启动器本体**：自行编写（非 fork），启动流程参考了 FCL / PojavLauncher 的公开实现思路
- 🏃 **运行时**：内置 ARM JRE 8 / 17 / 21 / 25 + ARM LWJGL 图形栈

---

## ✨ 功能

| 模块 | 说明 |
|------|------|
| 🏠 主页 | 横屏双栏，账户卡 / 版本卡 / 启动 / 功能入口 |
| 👤 账户 | 离线登录 + 外置登录（Yggdrasil / authlib-injector），**不含微软登录** |
| 📥 下载 | 游戏版本列表（BMCLAPI 镜像 / 官方源可切换）、Modrinth 模组/资源包/整合包/光影 |
| 📰 资讯 | Mojang 官方新闻，含配图 |
| 🎮 键位 | 兼容 FCL 键位文件（`viewGroups` / 千分比坐标），可导入 |
| 🎵 音乐 | 本地音频导入、播放，游戏内可调 |
| 🌐 陶瓦联机 | EasyTier 组网 + VpnService，创建房间 / 邀请码加入 |
| 📦 版本管理 | 已安装版本列表、安装新版本、**版本修改**（别名 / 隔离 / 启动参数 / JSON 查看） |
| 🧱 内容管理 | 模组 / 材质包 / 光影 / 服务器：自动扫描并解析元数据（名称、版本、加载器、作者、描述） |
| ⚙️ 设置 | 主题、内存、游戏目录、下载源、渲染器、**Java 版本切换** |
| 📜 日志 | 应用内启动日志，启动全流程可查 |

---

## 🛠 技术栈

- **语言 / UI**：Kotlin · Jetpack Compose · Material 3
- **网络**：OkHttp
- **下载源**：BMCLAPI 镜像 / Mojang 官方
- **联机**：EasyTier + Android VpnService
- **运行时**：ARM OpenJDK（8/17/21/25）· ARM LWJGL（MobileGlues / NG-GL4ES / GL4ES / VGPU / Zink）

---

## 📥 下载

最新构建 APK：👉 [Releases](https://github.com/wuhui7891/WuhuiCraftLauncher/releases)

> 每次 push 到 master 自动构建发布。

---

## 🔧 构建

```bash
git clone https://github.com/wuhui7891/WuhuiCraftLauncher.git
cd WuhuiCraftLauncher
gradle :app:assembleDebug
```

要求：JDK 17、Android SDK。

---

## 📝 关于代码来源

**启动器应用层代码为自行编写**（Kotlin / Compose，非 fork 现有启动器），包括 UI、账户认证、下载器、键位解析、参数拼接、日志、内容管理等。

启动逻辑（JVM 参数、`LD_LIBRARY_PATH`、渲染器切换方式）**参考了 FCL（FoldCraftLauncher）与 PojavLauncher 的公开实现**，属于对同类开源项目的学习与借鉴，特此说明。

**复用的运行时基础设施**（不属于启动器业务代码，类比「玩游戏要先装 Java」）：

1. **ARM JRE 8 / 17 / 21 / 25** — PojavLauncher 生态编译的 Android OpenJDK
2. **ARM LWJGL 图形栈** — MobileGlues / gl4es / ANGLE / vgpu / Zink 等原生库
3. **EasyTier / Terracotta 联机库** — 组网与联机

这些二进制均遵循其各自的开源许可。

---

## ⚠️ 免责声明

本项目仅供学习与交流。请通过官方渠道购买正版 Minecraft，本启动器不提供任何游戏资源，与 Mojang / Microsoft 无关。
