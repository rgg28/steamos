#include <jni.h>
#include <vulkan/vulkan.h>

#include <sstream>
#include <string>

static std::string vkResultName(VkResult result) {
    switch (result) {
        case VK_SUCCESS:
            return "VK_SUCCESS";
        case VK_ERROR_INITIALIZATION_FAILED:
            return "VK_ERROR_INITIALIZATION_FAILED";
        case VK_ERROR_INCOMPATIBLE_DRIVER:
            return "VK_ERROR_INCOMPATIBLE_DRIVER";
        case VK_ERROR_OUT_OF_HOST_MEMORY:
            return "VK_ERROR_OUT_OF_HOST_MEMORY";
        case VK_ERROR_OUT_OF_DEVICE_MEMORY:
            return "VK_ERROR_OUT_OF_DEVICE_MEMORY";
        default:
            return "VkResult " + std::to_string(result);
    }
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pocketlinux_MainActivity_nativeVulkanInfo(
        JNIEnv* env,
        jobject /* this */) {

    std::ostringstream out;

    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "PocketLinux";
    appInfo.applicationVersion = VK_MAKE_VERSION(0, 4, 0);
    appInfo.pEngineName = "PocketLinux Runtime Lab";
    appInfo.engineVersion = VK_MAKE_VERSION(0, 1, 0);
    appInfo.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &appInfo;

    VkInstance instance = VK_NULL_HANDLE;

    VkResult result = vkCreateInstance(
        &createInfo,
        nullptr,
        &instance
    );

    if (result != VK_SUCCESS) {
        out << "Vulkan instance: ERROR\n";
        out << "Reason: " << vkResultName(result) << "\n";

        return env->NewStringUTF(out.str().c_str());
    }

    out << "Vulkan instance: OK\n";

    uint32_t deviceCount = 0;

    result = vkEnumeratePhysicalDevices(
        instance,
        &deviceCount,
        nullptr
    );

    if (result != VK_SUCCESS) {
        out << "Device enumeration: ERROR\n";
        out << "Reason: " << vkResultName(result) << "\n";

        vkDestroyInstance(instance, nullptr);

        return env->NewStringUTF(out.str().c_str());
    }

    out << "Physical devices: " << deviceCount << "\n";

    if (deviceCount == 0) {
        out << "No Vulkan physical device detected.\n";
        vkDestroyInstance(instance, nullptr);

        return env->NewStringUTF(out.str().c_str());
    }

    VkPhysicalDevice* devices =
        new VkPhysicalDevice[deviceCount];

    result = vkEnumeratePhysicalDevices(
        instance,
        &deviceCount,
        devices
    );

    if (result != VK_SUCCESS) {
        out << "Device enumeration failed: "
            << vkResultName(result) << "\n";

        delete[] devices;
        vkDestroyInstance(instance, nullptr);

        return env->NewStringUTF(out.str().c_str());
    }

    for (uint32_t i = 0; i < deviceCount; i++) {
        VkPhysicalDeviceProperties properties{};

        vkGetPhysicalDeviceProperties(
            devices[i],
            &properties
        );

        out << "\nGPU " << (i + 1) << "\n";
        out << "Name: " << properties.deviceName << "\n";

        out << "Vendor ID: 0x"
            << std::hex << properties.vendorID
            << std::dec << "\n";

        out << "Device ID: 0x"
            << std::hex << properties.deviceID
            << std::dec << "\n";

        out << "Vulkan API: "
            << VK_VERSION_MAJOR(properties.apiVersion)
            << "."
            << VK_VERSION_MINOR(properties.apiVersion)
            << "."
            << VK_VERSION_PATCH(properties.apiVersion)
            << "\n";

        out << "Driver version: "
            << properties.driverVersion
            << "\n";

        switch (properties.deviceType) {
            case VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU:
                out << "Type: Integrated GPU\n";
                break;

            case VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU:
                out << "Type: Discrete GPU\n";
                break;

            case VK_PHYSICAL_DEVICE_TYPE_VIRTUAL_GPU:
                out << "Type: Virtual GPU\n";
                break;

            case VK_PHYSICAL_DEVICE_TYPE_CPU:
                out << "Type: CPU\n";
                break;

            default:
                out << "Type: Other\n";
                break;
        }
    }

    delete[] devices;
    vkDestroyInstance(instance, nullptr);

    return env->NewStringUTF(out.str().c_str());
}
