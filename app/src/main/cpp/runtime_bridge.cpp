#include <jni.h>
#include <android/native_window_jni.h>
#include <android/native_window.h>
#include <android/log.h>
#include <mutex>
#include <string>

#define TAG "PocketLinuxNative"

static std::mutex g_mutex;
static ANativeWindow* g_window = nullptr;
static int g_width = 0;
static int g_height = 0;

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pocketlinux_NativeBridge_attachSurface(
    JNIEnv* env,
    jobject,
    jobject surface
) {
    ANativeWindow* next = ANativeWindow_fromSurface(env, surface);

    if (!next) return JNI_FALSE;

    std::lock_guard<std::mutex> lock(g_mutex);

    if (g_window) {
        ANativeWindow_release(g_window);
    }

    g_window = next;
    g_width = ANativeWindow_getWidth(g_window);
    g_height = ANativeWindow_getHeight(g_window);

    return JNI_TRUE;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pocketlinux_NativeBridge_detachSurface(
    JNIEnv*,
    jobject
) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (g_window) {
        ANativeWindow_release(g_window);
        g_window = nullptr;
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pocketlinux_NativeBridge_resize(
    JNIEnv*,
    jobject,
    jint width,
    jint height
) {
    std::lock_guard<std::mutex> lock(g_mutex);
    g_width = width;
    g_height = height;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pocketlinux_NativeBridge_runtimeInfo(
    JNIEnv* env,
    jobject
) {
    std::string result = "Native ARM64 bridge: ";

    {
        std::lock_guard<std::mutex> lock(g_mutex);

        result += g_window ? "surface conectada" : "surface desconectada";
        result += "; resolución ";
        result += std::to_string(g_width);
        result += "x";
        result += std::to_string(g_height);
    }

    return env->NewStringUTF(result.c_str());
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pocketlinux_NativeBridge_touch(
    JNIEnv*,
    jobject,
    jint action,
    jfloat x,
    jfloat y,
    jint pointer
) {
    __android_log_print(
        ANDROID_LOG_DEBUG,
        TAG,
        "Touch: action=%d x=%.1f y=%.1f pointer=%d",
        action, x, y, pointer
    );
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pocketlinux_NativeBridge_axis(
    JNIEnv*,
    jobject,
    jfloat x,
    jfloat y,
    jfloat rx,
    jfloat ry
) {
    __android_log_print(
        ANDROID_LOG_DEBUG,
        TAG,
        "Gamepad: %.3f %.3f %.3f %.3f",
        x, y, rx, ry
    );
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pocketlinux_NativeBridge_key(
    JNIEnv*,
    jobject,
    jint code,
    jboolean down
) {
    __android_log_print(
        ANDROID_LOG_DEBUG,
        TAG,
        "Key: code=%d down=%d",
        code, down
    );

    return JNI_TRUE;
}
