#include <jni.h>
#include <android/native_window_jni.h>
#include <android/log.h>
#include <string>

#define LOG_TAG "PocketLinux"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pocketlinux_MainActivity_nativeRuntimeInfo(
        JNIEnv* env,
        jobject) {
    std::string result;

#if defined(__aarch64__)
    result += "Android ABI: arm64-v8a\n";
#else
    result += "Android ABI: unsupported\n";
#endif

    result += "Native runtime bridge: initialized\n";
    result += "Window bridge: awaiting Android Surface\n";
    result += "Vulkan: use nativeVulkanInfo() for device detection\n";

    return env->NewStringUTF(result.c_str());
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pocketlinux_MainActivity_nativeValidateSurface(
        JNIEnv*,
        jobject,
        jobject surface) {
    if (surface == nullptr) {
        return JNI_FALSE;
    }

    ANativeWindow* window = ANativeWindow_fromSurface(
        nullptr,
        surface
    );

    if (window == nullptr) {
        return JNI_FALSE;
    }

    ANativeWindow_release(window);
    return JNI_TRUE;
}
