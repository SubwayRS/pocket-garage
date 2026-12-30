# 随身车库 (Pocket Garage)

离线高仿豪华品牌安卓桌面小组件合集（**保时捷 / 宝马 / 奔驰 · 迈巴赫**），主打 **4×2（2×4）** 桌面卡片，支持深浅色切换、中英/公英里切换、自定义车辆数据，以及**应用内 Gitee 自动检查更新**。

- **GitHub**：https://github.com/SubwayRS/pocket-garage
- **Gitee（国内镜像 & 自动更新源）**：https://gitee.com/subwayrs/pocket-garage

> 最新安装包可在 [Gitee Releases](https://gitee.com/subwayrs/pocket-garage/releases) 或 [GitHub Releases](https://github.com/SubwayRS/pocket-garage/releases) 下载。

---

## 实测对比效果

### 宝马 & 奔驰 / 迈巴赫（v3.3）

![六款车型的 Android 15 模拟器实测](docs/bba-4x2-compare.png)

### 保时捷 4×4（v3.3）

![Taycan 远程控制](docs/porsche-4x4.png)

### 保时捷 4×2（v2.2+）

![保时捷 4×2 对比图](docs/porsche-4x2-compare.png)

---

## 支持品牌与组件

从 v3.4 起，在系统小组件选择器的「随身车库」分组中，保时捷对应「Porsche Connect」和「车辆快捷控制」，宝马对应「远程服务」和「车辆概览」，奔驰和迈巴赫均为「梅赛德斯-奔驰」。同名组件可通过预览图和车型说明区分。桌面是否显示组件名或说明取决于启动器。

| 品牌 | 车型 | 组件样式 | 亮点 |
| --- | --- | --- | --- |
| **保时捷** | Taycan / 911 Carrera S | 4×2 车辆状态 + 4×4 远程控制 | 官方 14.2.1 布局与 `Porsche Next` 字体，默认纯净版（可选底部快捷车控键） |
| **宝马** | M4 雷霆版 / M3 雷霆版 / X7 M60i | 4×2 车控 + 蓝底总览（4×2，拉高至 4×4 可显示四键） | `BMWTypeNextPro` 官方字体，深钴蓝渐变 + 6 键纯白线框 / `ALL GOOD` 叠实车 + 45° 斜切续航条 |
| **奔驰 / 迈巴赫** | G 500 / 迈巴赫 S 680 / E 300 L | 官方聚光灯 4×2 版 | 官方三叉星 / 玫瑰金双 M 聚光灯底图，`Corporate A` 衬线体标题，可选底部纯黑 5 键细竖线栏 |

## 其他特性

- **完全离线演示**：不连接真实车辆接口，不收集任何账号或隐私数据。
- **自定义数据**：可在 App 内单独修改任意车型的显示名称、电量/油量、续航里程与总里程，修改实时同步到桌面小组件。
- **交互模拟**：点击锁车/解锁、通风/空调、闪灯、鸣笛、寻车均有状态反馈与时间刷新。
- **Gitee 自动更新**：App 启动时静默检查更新，也可点击右上角「检查更新」手动拉取 Gitee 最新发布；检查下载文件的 APK 文件头并支持调起系统安装器（如匿名直链受限会自动引导跳转浏览器下载）。

## 本地编译

- JDK 17
- Android SDK 35（`compileSdk 35` / `minSdk 26` / `targetSdk 35`）
- Gradle 8.11.1（零第三方依赖，纯原生 Android API）

```bash
gradle assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 自动化发版（GitHub Actions + Gitee 同步）

仓库已内置 CI/CD 工作流：推送 `v*` 标签后，GitHub Actions 会自动编译 APK、发布 GitHub Release，并同步代码、标签与 APK 附件到 Gitee Release。

### 保持 v3.2 安装签名

v3.2 使用原开发机的 Android 调试证书签名。v3.3 和 v3.4 沿用该证书签署 Release 构建，支持覆盖安装。请保管好原签名文件，切换密钥前需先验证升级兼容性。

在原构建机上使用 -LocalRelease -NoPush 生成 APK 和带 SHA-256 的版本清单。先推送 main，将同名 APK 上传至对应标签的 GitHub 发布草稿，再推送标签。工作流核对文件摘要后发布草稿，并同步同一份 APK 到 Gitee。

### 本地签名发版示例

```powershell
.\scripts\release.ps1 -Version 3.5 -LocalRelease -NoPush -Notes "1. 新增功能说明`n2. 问题修复说明"
```

### 一次性 Secrets 配置（GitHub 仓库 → Settings → Secrets → Actions）

- **必填（启用自动同步 Gitee Release）**：`GITEE_TOKEN`（在 Gitee「设置 → 私人令牌」生成，勾选 `projects` 与 `pull_requests` 或完整仓库权限）
- **可选（启用固定正式签名）**：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`（未配置时自动使用 debug 签名）

## 开源协议与免责声明

- 代码以 [MIT License](LICENSE) 开源。
- 本项目仅供个人学习、桌面美化与开源交流使用，与 Porsche、BMW、Mercedes-Benz / Maybach 等品牌无任何官方关联或授权关系。涉及的品牌名称、标志与相关视觉元素版权归各自权利人所有。
