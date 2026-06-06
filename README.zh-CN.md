# MySSO Mobile

[English](README.md) | [简体中文](README.zh-CN.md)

MySSO Mobile 是 MySSO 账号系统配套的 Android 客户端。它需要和 MySSO Web/后端项目配合使用，支持账号登录、验证码和 MFA、资料管理、安全设置、授权应用管理、扫码登录确认、主题偏好以及多语言界面。

Web/后端仓库：[salokrwhite/MySSO](https://github.com/salokrwhite/MySSO/)

## 技术栈

- Kotlin
- Jetpack Compose
- Material 3
- Miuix UI 组件
- OkHttp
- Kotlin serialization
- ZXing 扫码
- AndroidX Security Crypto
- CMake/JNI 原生加固模块

## 环境要求

- Android Studio
- JDK 17
- Android SDK Platform 37
- Android NDK 和 CMake
- 已部署好的 MySSO 后端 API

项目已经包含 Gradle Wrapper 8.14.3，不需要单独安装 Gradle。

## 对接 MySSO 后端

App 通过 [app/build.gradle.kts](app/build.gradle.kts) 中的 API 地址连接后端。在运行或打包你自己的 App 前，请把它改成你的 MySSO 后端 API 地址：

```kotlin
buildConfigField("String", "DEFAULT_API_BASE", "\"https://YOU_API_DOMAIN/api\"")
```

说明：

- 该地址应指向 MySSO API 基础路径，通常以 `/api` 结尾。
- Android App 需要对接 [salokrwhite/MySSO](https://github.com/salokrwhite/MySSO/) 提供的后端 API。
- App 默认禁用明文 HTTP 流量，正式部署建议使用 HTTPS。
- 如果后端部署在自定义域名下，请确认手机可以访问 API、验证码、MFA、扫码登录、用户资料和授权管理相关接口。

## 在 Android Studio 中运行

1. 克隆仓库，并用 Android Studio 打开 `APP` 目录。
2. 等待 Gradle 同步完成。
3. 如果 Android Studio 提示缺少 SDK、NDK 或 CMake，按提示安装。
4. 修改 `app/build.gradle.kts` 中的 `DEFAULT_API_BASE`。
5. 选择 `app` 运行配置。
6. 在 Android 真机或模拟器上运行。

## 编译 Debug APK

在 `APP` 目录执行：

```powershell
.\gradlew.bat clean assembleDebug
```

macOS 或 Linux 使用：

```bash
./gradlew clean assembleDebug
```

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

安装到设备：

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Debug 包会使用 `.debug` 应用 ID 后缀，因此可以和 Release 包同时安装。

## 编译 Release APK

生成 Release APK：

```powershell
.\gradlew.bat clean assembleRelease
```

Release APK 输出目录：

```text
app/build/outputs/apk/release/
```

Release 构建会开启代码混淆和资源压缩。

## 签名 Release 包

发布你自己的 App 时，请创建自己的 Android 签名 keystore，并在 `APP` 目录新建本地 `keystore.properties`：

```properties
storeFile=release.jks
storePassword=change-me
keyAlias=mysso
keyPassword=change-me
```

然后执行：

```powershell
.\gradlew.bat clean assembleRelease
```

请妥善保管 `keystore.properties` 和签名密钥文件，不要提交或公开分享。

原生加固模块会在 Release 构建时把发布证书 SHA-256 编译进 native 代码。如果你修改了应用包名或发布签名密钥，请重新构建 Release APK，确保原生校验信息匹配。

## 自定义你的 App

发布前常见需要检查的文件：

- [app/build.gradle.kts](app/build.gradle.kts)：应用 ID、SDK 版本、版本号、API 地址、签名配置
- [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml)：应用名称
- [app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml)：启动图标配置
- [app/src/main/res/xml/network_security_config.xml](app/src/main/res/xml/network_security_config.xml)：网络安全策略
- [app/src/main/cpp/native_hardening.cpp](app/src/main/cpp/native_hardening.cpp)：原生包名/签名校验

当前默认配置：

- 应用 ID：`com.XiaoBaiAccount.mobile`
- Debug 应用 ID：`com.XiaoBaiAccount.mobile.debug`
- Minimum SDK：32
- Target SDK：37
- Compile SDK：37
- Java/Kotlin 目标版本：JVM 17
- 主 Activity：`com.XiaoBaiAccount.mobile.MainActivity`

## 常用命令

```powershell
.\gradlew.bat tasks
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
.\gradlew.bat clean
```

macOS 或 Linux 请使用 `./gradlew`，不要使用 `.\gradlew.bat`。

## 常见问题

- Gradle 同步失败：按提示安装 Android SDK、NDK、CMake，并确认使用 JDK 17。
- App 无法连接后端：检查 `DEFAULT_API_BASE`、HTTPS 证书、网络连通性和后端接口是否可访问。
- Release 包未签名：创建 `keystore.properties`，并指向你自己的 keystore。
- 登录或扫码确认失败：确认移动端连接的是 Web 端对应的同一个 MySSO 后端。

## 许可证

请沿用 MySSO Web/后端仓库的许可证策略，或在将 Android App 作为独立项目发布前补充单独的许可证文件。

