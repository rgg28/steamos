#include <jni.h>
#include <string>

#ifdef POCKETLINUX_HAS_VULKAN
#include <vulkan/vulkan.h>
#endif

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pocketlinux_NativeBridge_vulkanInfo(
    JNIEnv* env,
    jobject
) {
#ifdef POCKETLINUX_HAS_VULKAN

    VkApplicationInfo app{};
    app.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app.pApplicationName = "PocketLinux";
    app.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &app;

    VkInstance instance = VK_NULL_HANDLE;

    VkResult result = vkCreateInstance(
        &createInfo,
        nullptr,
        &instance
    );

    if (result != VK_SUCCESS) {
        std::string error =
            "Vulkan: vkCreateInstance error " +
            std::to_string(static_cast<int>(result));

        return env->NewStringUTF(error.c_str());
    }

    uint32_t count = 0;
    vkEnumeratePhysicalDevices(instance, &count, nullptr);

    std::string output =
        "Vulkan loader operativo. GPU detectadas: " +
        std::to_string(count);

    if (count > 0) {
        VkPhysicalDevice devices[8]{};
        uint32_t amount = count > 8 ? 8 : count;

        vkEnumeratePhysicalDevices(
            instance,
            &amount,
            devices
        );

        VkPhysicalDeviceProperties properties{};
        vkGetPhysicalDeviceProperties(
            devices[0],
            &properties
        );

        output += "\nGPU: ";
        output += properties.deviceName;
    }

    vkDestroyInstance(instance, nullptr);

    return env->NewStringUTF(output.c_str());

#else

    return env->NewStringUTF(
        "Vulkan no disponible en este build."
    );

#endif
}
