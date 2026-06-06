#include <jni.h>
#include <android/log.h>
#include <fcntl.h>
#include <unistd.h>

#include <algorithm>
#include <array>
#include <cctype>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <sstream>
#include <string>
#include <vector>

#ifndef MYSSO_EXPECTED_PACKAGE
#define MYSSO_EXPECTED_PACKAGE ""
#endif

#ifndef MYSSO_EXPECTED_SIGNATURE_SHA256
#define MYSSO_EXPECTED_SIGNATURE_SHA256 ""
#endif

namespace {

constexpr int kDebugger = 1 << 0;
constexpr int kTracerPid = 1 << 1;
constexpr int kRootSignal = 1 << 2;
constexpr int kPackageMismatch = 1 << 3;
constexpr int kSignatureMismatch = 1 << 4;
constexpr int kUnknownInstaller = 1 << 5;
constexpr int kNativeLibMissing = 1 << 6;
constexpr int kNativeLibUnexpectedPath = 1 << 7;

std::string jStringToString(JNIEnv *env, jstring value) {
    if (value == nullptr) return "";
    const char *raw = env->GetStringUTFChars(value, nullptr);
    if (raw == nullptr) return "";
    std::string result(raw);
    env->ReleaseStringUTFChars(value, raw);
    return result;
}

std::string trim(std::string value) {
    auto notSpace = [](unsigned char ch) { return !std::isspace(ch); };
    value.erase(value.begin(), std::find_if(value.begin(), value.end(), notSpace));
    value.erase(std::find_if(value.rbegin(), value.rend(), notSpace).base(), value.end());
    return value;
}

std::string upperHex(std::string value) {
    value.erase(std::remove_if(value.begin(), value.end(), [](char ch) {
        return ch == ':' || ch == '-' || std::isspace(static_cast<unsigned char>(ch));
    }), value.end());
    std::transform(value.begin(), value.end(), value.begin(), [](unsigned char ch) {
        return static_cast<char>(std::toupper(ch));
    });
    return value;
}

bool fileExists(const char *path) {
    return access(path, F_OK) == 0;
}

bool hasRootSignals() {
    constexpr std::array<const char *, 12> paths = {
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su",
        "/system/bin/magisk",
        "/sbin/magisk"
    };
    return std::any_of(paths.begin(), paths.end(), fileExists);
}

int readTracerPid() {
    int fd = open("/proc/self/status", O_RDONLY | O_CLOEXEC);
    if (fd < 0) return 0;

    std::array<char, 4096> buffer{};
    const ssize_t readBytes = read(fd, buffer.data(), buffer.size() - 1);
    close(fd);
    if (readBytes <= 0) return 0;
    buffer[static_cast<size_t>(readBytes)] = '\0';

    const char *marker = "TracerPid:";
    const char *found = std::strstr(buffer.data(), marker);
    if (found == nullptr) return 0;
    found += std::strlen(marker);
    return std::atoi(found);
}

bool isDebuggerAttached(JNIEnv *env) {
    jclass debugClass = env->FindClass("android/os/Debug");
    if (debugClass == nullptr) {
        env->ExceptionClear();
        return false;
    }
    jmethodID method = env->GetStaticMethodID(debugClass, "isDebuggerConnected", "()Z");
    if (method == nullptr) {
        env->ExceptionClear();
        env->DeleteLocalRef(debugClass);
        return false;
    }
    const bool attached = env->CallStaticBooleanMethod(debugClass, method) == JNI_TRUE;
    env->DeleteLocalRef(debugClass);
    return attached;
}

bool isInstallerRecognized(const std::string &installer) {
    if (installer.empty()) return false;
    constexpr std::array<const char *, 5> trustedInstallers = {
        "com.android.vending",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.huawei.appmarket"
    };
    return std::any_of(trustedInstallers.begin(), trustedInstallers.end(), [&](const char *known) {
        return installer == known;
    });
}

struct NativeLibState {
    bool found = false;
    bool unexpectedPath = false;
};

NativeLibState inspectNativeLibraryMap() {
    NativeLibState state;
    FILE *maps = std::fopen("/proc/self/maps", "re");
    if (maps == nullptr) return state;

    std::array<char, 1024> line{};
    while (std::fgets(line.data(), static_cast<int>(line.size()), maps) != nullptr) {
        std::string entry(line.data());
        if (entry.find("libmysso_hardening.so") == std::string::npos) continue;
        state.found = true;
        if (entry.find("/data/app/") == std::string::npos && entry.find("/mnt/expand/") == std::string::npos) {
            state.unexpectedPath = true;
        }
    }
    std::fclose(maps);
    return state;
}

std::vector<std::string> splitReasons(const std::string &value) {
    std::vector<std::string> reasons;
    std::stringstream stream(value);
    std::string item;
    while (std::getline(stream, item, ',')) {
        item = trim(item);
        if (!item.empty()) reasons.push_back(item);
    }
    return reasons;
}

jobjectArray makeStringArray(JNIEnv *env, const std::vector<std::string> &values) {
    jclass stringClass = env->FindClass("java/lang/String");
    auto result = static_cast<jobjectArray>(env->NewObjectArray(
        static_cast<jsize>(values.size()),
        stringClass,
        nullptr
    ));
    for (jsize i = 0; i < static_cast<jsize>(values.size()); ++i) {
        jstring item = env->NewStringUTF(values[static_cast<size_t>(i)].c_str());
        env->SetObjectArrayElement(result, i, item);
        env->DeleteLocalRef(item);
    }
    env->DeleteLocalRef(stringClass);
    return result;
}

} // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_XiaoBaiAccount_mobile_security_NativeHardening_checkNative(
    JNIEnv *env,
    jobject,
    jstring packageName,
    jobjectArray signatureSha256Digests,
    jstring installerPackageName,
    jstring sourceDir
) {
    int flags = 0;
    const std::string actualPackage = jStringToString(env, packageName);
    const std::string expectedPackage = MYSSO_EXPECTED_PACKAGE;
    const std::string expectedSignature = upperHex(MYSSO_EXPECTED_SIGNATURE_SHA256);
    const std::string installer = jStringToString(env, installerPackageName);
    const std::string apkSourceDir = jStringToString(env, sourceDir);

    if (isDebuggerAttached(env)) flags |= kDebugger;
    if (readTracerPid() > 0) flags |= kTracerPid;
    if (hasRootSignals()) flags |= kRootSignal;
    if (!expectedPackage.empty() && actualPackage != expectedPackage) flags |= kPackageMismatch;

    if (!expectedSignature.empty()) {
        bool signatureMatched = false;
        const jsize count = signatureSha256Digests == nullptr ? 0 : env->GetArrayLength(signatureSha256Digests);
        for (jsize i = 0; i < count; ++i) {
            auto item = static_cast<jstring>(env->GetObjectArrayElement(signatureSha256Digests, i));
            signatureMatched = signatureMatched || upperHex(jStringToString(env, item)) == expectedSignature;
            env->DeleteLocalRef(item);
        }
        if (!signatureMatched) flags |= kSignatureMismatch;
    }

    if (!isInstallerRecognized(installer)) flags |= kUnknownInstaller;
    if (
        apkSourceDir.empty() ||
        (apkSourceDir.find("/data/app/") == std::string::npos &&
            apkSourceDir.find("/mnt/expand/") == std::string::npos)
    ) {
        flags |= kNativeLibUnexpectedPath;
    }

    const NativeLibState libState = inspectNativeLibraryMap();
    if (!libState.found) flags |= kNativeLibMissing;
    if (libState.unexpectedPath) flags |= kNativeLibUnexpectedPath;

    if (flags != 0) {
        __android_log_print(ANDROID_LOG_WARN, "MySSONativeHardening", "risk flags=%d", flags);
    }
    return flags;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_com_XiaoBaiAccount_mobile_security_NativeHardening_describeNative(
    JNIEnv *env,
    jobject,
    jint flags
) {
    std::vector<std::string> reasons;
    if ((flags & kDebugger) != 0) reasons.emplace_back("debugger");
    if ((flags & kTracerPid) != 0) reasons.emplace_back("tracer_pid");
    if ((flags & kRootSignal) != 0) reasons.emplace_back("root_signal");
    if ((flags & kPackageMismatch) != 0) reasons.emplace_back("package_mismatch");
    if ((flags & kSignatureMismatch) != 0) reasons.emplace_back("signature_mismatch");
    if ((flags & kUnknownInstaller) != 0) reasons.emplace_back("unknown_installer");
    if ((flags & kNativeLibMissing) != 0) reasons.emplace_back("native_lib_missing");
    if ((flags & kNativeLibUnexpectedPath) != 0) reasons.emplace_back("native_lib_unexpected_path");
    return makeStringArray(env, reasons);
}
