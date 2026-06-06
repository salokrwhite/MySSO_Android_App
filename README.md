# MySSO Mobile

[English](README.md) | [简体中文](README.zh-CN.md)

MySSO Mobile is the Android client for the MySSO account system. It works with the MySSO web/backend project and provides account sign-in, captcha and MFA flows, profile management, security settings, consent management, QR-code login confirmation, theme preferences, and multilingual UI.

Web/backend repository: [salokrwhite/MySSO](https://github.com/salokrwhite/MySSO/)

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Miuix UI components
- OkHttp
- Kotlin serialization
- ZXing QR scanning
- AndroidX Security Crypto
- CMake/JNI native hardening module

## Requirements

- Android Studio
- JDK 17
- Android SDK Platform 37
- Android NDK and CMake
- A deployed MySSO backend API

The project includes Gradle Wrapper 8.14.3, so you do not need to install Gradle manually.

## Connect To Your MySSO Backend

The app talks to the MySSO backend through the API base URL configured in [app/build.gradle.kts](app/build.gradle.kts),Change this value before running or packaging your own app:

```kotlin
buildConfigField("String", "DEFAULT_API_BASE", "\"https://YOU_API_DOMAIN/api\"")
```

Notes:

- The value should point to the MySSO API base path, normally ending with `/api`.
- The Android app expects the backend API provided by [salokrwhite/MySSO](https://github.com/salokrwhite/MySSO/).
- The app disables cleartext HTTP traffic by default, so use an HTTPS backend for normal deployment.
- If you deploy your backend under a custom domain, make sure the API routes, captcha, MFA, QR login, profile, and consent endpoints are reachable from the phone.

## Run In Android Studio

1. Clone this repository and open the `APP` directory in Android Studio.
2. Wait for Gradle sync to finish.
3. Install missing SDK, NDK, or CMake components if Android Studio prompts for them.
4. Update `DEFAULT_API_BASE` in `app/build.gradle.kts`.
5. Select the `app` run configuration.
6. Run the app on an Android device or emulator.

## Build Debug APK

From the `APP` directory:

```powershell
.\gradlew.bat clean assembleDebug
```

On macOS or Linux:

```bash
./gradlew clean assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it with:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

The debug package uses the `.debug` application ID suffix, so it can be installed next to a release build.

## Build Release APK

To build a release APK:

```powershell
.\gradlew.bat clean assembleRelease
```

Release APK output:

```text
app/build/outputs/apk/release/
```

Release builds enable code minification and resource shrinking.

## Sign Release Builds

For your own published app, create your own Android signing keystore and add a local `keystore.properties` file in the `APP` directory:

```properties
storeFile=release.jks
storePassword=change-me
keyAlias=mysso
keyPassword=change-me
```

Then run:

```powershell
.\gradlew.bat clean assembleRelease
```

Keep `keystore.properties` and signing key files private. They should not be committed or shared.

The native hardening module embeds the release certificate SHA-256 during release builds. If you change the package name or release signing key, rebuild the release APK so the native checks match your build.

## Customize Your App

Common files to review before publishing:

- [app/build.gradle.kts](app/build.gradle.kts): application ID, SDK versions, version code, version name, API base URL, signing config
- [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml): app name
- [app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml): launcher icon configuration
- [app/src/main/res/xml/network_security_config.xml](app/src/main/res/xml/network_security_config.xml): network security policy
- [app/src/main/cpp/native_hardening.cpp](app/src/main/cpp/native_hardening.cpp): native package/signature checks

Current defaults:

- Application ID: `com.XiaoBaiAccount.mobile`
- Debug application ID: `com.XiaoBaiAccount.mobile.debug`
- Minimum SDK: 32
- Target SDK: 37
- Compile SDK: 37
- Java/Kotlin target: JVM 17
- Main activity: `com.XiaoBaiAccount.mobile.MainActivity`

## Useful Commands

```powershell
.\gradlew.bat tasks
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
.\gradlew.bat clean
```

Use `./gradlew` instead of `.\gradlew.bat` on macOS or Linux.

## Troubleshooting

- Gradle sync fails: install the requested Android SDK, NDK, CMake, and JDK 17.
- App cannot reach the backend: verify `DEFAULT_API_BASE`, HTTPS certificate validity, network connectivity, and backend route availability.
- Release build is unsigned: create `keystore.properties` and point it to your own keystore.
- Login or QR confirmation fails: confirm the mobile app is connected to the same MySSO backend used by the web side.

## License

Use the same license policy as the MySSO web/backend repository, or add a dedicated license file before publishing this Android app as a standalone project.

