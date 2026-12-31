#include <jni.h>
#include <android/native_window_jni.h>
#include <android/native_window.h>
#include <android/log.h>
#include <mutex>
#include <string>

#include "pocketlinux_native.h"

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
    if (surface == nullptr) return JNI_FALSE;

    ANativeWindow* next = ANativeWindow_fromSurface(env, surface);
    if (!next) return JNI_FALSE;

    pl_stop_vulkan();

    {
        std::lock_guard<std::mutex> lock(g_mutex);

        if (g_window) {
            ANativeWindow_release(g_window);
        }

        g_window = next;
        g_width = ANativeWindow_getWidth(next);
        g_height = ANativeWindow_getHeight(next);
    }

    if (!pl_start_vulkan(next)) {
        __android_log_print(
            ANDROID_LOG_ERROR,
            TAG,
            "No se pudo iniciar el presentador Vulkan"
        );
        return JNI_FALSE;
    }

    return JNI_TRUE;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pocketlinux_NativeBridge_detachSurface(
    JNIEnv*,
    jobject
) {
    pl_stop_vulkan();

    std::lock_guard<std::mutex> lock(g_mutex);

    if (g_window) {
        ANativeWindow_release(g_window);
        g_window = nullptr;
    }

    g_width = 0;
    g_height = 0;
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
    std::string result;

    {
        std::lock_guard<std::mutex> lock(g_mutex);

        result = g_window
            ? "ANativeWindow conectada"
            : "ANativeWindow desconectada";

        result += "; resolución ";
        result += std::to_string(g_width);
        result += "x";
        result += std::to_string(g_height);
    }

    result += "\n";
    result += pl_vulkan_status();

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
        "Touch action=%d x=%.1f y=%.1f pointer=%d",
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
        "Gamepad %.3f %.3f %.3f %.3f",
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
        "Key code=%d down=%d",
        code, down
    );

    return JNI_TRUE;
}
