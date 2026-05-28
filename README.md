# 自动点击器 (Auto Clicker)

一个基于安卓系统的自动点击辅助应用，支持自定义准星位置和随机偏移点击。

## 功能特性

- ✅ **可移动准星**：红色十字准星，可拖动到任意位置标记点击目标
- ✅ **悬浮控制球**：可拖拽的控制球，支持隐藏在屏幕边缘
- ✅ **一键启停**：点击控制球即可启动/暂停自动点击
- ✅ **随机偏移**：每次点击在准星附近随机偏移，避免被检测
- ✅ **随机间隔**：点击间隔1-2秒随机，模拟人工操作
- ✅ **GitHub自动打包**：推送代码自动构建APK

## 截图预览

```
┌─────────────────────────┐
│                         │
│         ⊕               │  ← 红色准星（可拖动）
│                         │
│                    ◉    │  ← 控制球（点击启停）
│                         │
└─────────────────────────┘
```

## 使用方法

### 1. 安装应用

- 从 [Releases](../../releases) 页面下载最新APK
- 或自行编译（见下方说明）

### 2. 授予权限

首次打开应用需要授予以下权限：

1. **悬浮窗权限**：点击「授予悬浮窗权限」按钮，在系统设置中允许
2. **无障碍服务**：点击「打开无障碍设置」，在无障碍列表中找到「自动点击器」并开启

### 3. 开始使用

1. 点击「启动服务」按钮
2. 拖动红色准星到目标位置
3. 点击悬浮球开始自动点击
4. 再次点击悬浮球暂停

### 4. 高级操作

- **隐藏控制球**：将控制球拖到屏幕左/右边缘，会自动隐藏一半
- **调整准星**：随时拖动准星到新位置，点击会自动跟随

## 技术参数

| 参数 | 值 | 说明 |
|------|-----|------|
| 点击间隔 | 1-2秒 | 随机间隔，模拟人工 |
| 偏移范围 | ±15像素 | 随机偏移，避免检测 |
| 最小SDK | 24 (Android 7.0) | 支持的最低版本 |
| 目标SDK | 34 (Android 14) | 目标安卓版本 |

## 自行编译

### 环境要求

- JDK 17+
- Android SDK 34
- Gradle 8.2+

### 编译步骤

```bash
# 克隆仓库
git clone https://github.com/YOUR_USERNAME/AutoClicker.git
cd AutoClicker

# 编译Debug版本
./gradlew assembleDebug

# 编译Release版本
./gradlew assembleRelease

# APK输出位置
# app/build/outputs/apk/debug/app-debug.apk
# app/build/outputs/apk/release/app-release.apk
```

## GitHub自动打包

本项目已配置GitHub Actions，推送代码到main分支会自动构建APK并发布：

1. 推送代码到 `main` 或 `master` 分支
2. GitHub Actions自动触发构建
3. 构建完成后，在 [Actions](../../actions) 页面下载APK
4. 或在 [Releases](../../releases) 页面查看自动发布的版本

## 项目结构

```
AutoClicker/
├── app/
│   ├── src/main/
│   │   ├── java/com/autoclicker/
│   │   │   ├── MainActivity.kt           # 主界面
│   │   │   └── service/
│   │   │       ├── FloatingWindowService.kt    # 悬浮窗服务
│   │   │       └── AutoClickAccessibilityService.kt  # 无障碍服务
│   │   ├── res/
│   │   │   ├── layout/activity_main.xml  # 主界面布局
│   │   │   └── xml/accessibility_service_config.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── .github/workflows/android-ci.yml      # CI配置
├── build.gradle.kts
└── settings.gradle.kts
```

## 权限说明

| 权限 | 用途 |
|------|------|
| SYSTEM_ALERT_WINDOW | 显示悬浮窗（准星和控制球） |
| FOREGROUND_SERVICE | 前台服务保活 |
| BIND_ACCESSIBILITY_SERVICE | 无障碍服务实现模拟点击 |

## 注意事项

⚠️ **免责声明**：
- 本应用仅供学习和个人使用
- 请勿用于违反游戏规则或服务条款的场景
- 使用本应用产生的任何后果由用户自行承担

⚠️ **系统要求**：
- Android 7.0 (API 24) 及以上
- 部分厂商ROM可能需要额外设置（如小米的「后台弹出界面」权限）

## 常见问题

**Q: 为什么点击没有反应？**
A: 请确保无障碍服务已开启，部分系统需要重启应用。

**Q: 准星和控制球不显示？**
A: 请检查悬浮窗权限是否已授予。

**Q: 如何完全退出应用？**
A: 点击「停止服务」按钮，然后在系统设置中关闭无障碍服务。

## 开源协议

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！
