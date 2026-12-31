#define VK_USE_PLATFORM_ANDROID_KHR 1

#include <algorithm>
#include <jni.h>
#include <android/native_window.h>
#include <android/log.h>
#include <vulkan/vulkan.h>

#include <atomic>
#include <chrono>
#include <cstdint>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

#include "pocketlinux_native.h"

#define TAG "PocketLinuxVulkan"

namespace {

struct Renderer {
    ANativeWindow* window = nullptr;

    VkInstance instance = VK_NULL_HANDLE;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkPhysicalDevice physical = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;

    uint32_t queueFamily = UINT32_MAX;
    VkQueue queue = VK_NULL_HANDLE;

    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkFormat format = VK_FORMAT_UNDEFINED;
    VkExtent2D extent{};

    std::vector<VkImage> images;
    std::vector<VkImageView> views;
    std::vector<VkFramebuffer> framebuffers;

    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkCommandPool commandPool = VK_NULL_HANDLE;
    std::vector<VkCommandBuffer> commands;

    VkSemaphore acquired = VK_NULL_HANDLE;
    VkSemaphore rendered = VK_NULL_HANDLE;
    VkFence fence = VK_NULL_HANDLE;

    std::atomic<bool> running{false};
    std::thread worker;

    std::mutex statusMutex;
    std::string status = "Vulkan sin iniciar";

    void setStatus(const std::string& value) {
        std::lock_guard<std::mutex> lock(statusMutex);
        status = value;

        __android_log_print(
            ANDROID_LOG_INFO,
            TAG,
            "%s",
            value.c_str()
        );
    }

    bool createInstance() {
        const char* extensions[] = {
            VK_KHR_SURFACE_EXTENSION_NAME,
            VK_KHR_ANDROID_SURFACE_EXTENSION_NAME
        };

        VkApplicationInfo app{
            VK_STRUCTURE_TYPE_APPLICATION_INFO
        };

        app.pApplicationName = "PocketLinux";
        app.applicationVersion = 1;
        app.pEngineName = "PocketLinux";
        app.engineVersion = 1;
        app.apiVersion = VK_API_VERSION_1_0;

        VkInstanceCreateInfo info{
            VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO
        };

        info.pApplicationInfo = &app;
        info.enabledExtensionCount = 2;
        info.ppEnabledExtensionNames = extensions;

        VkResult result = vkCreateInstance(
            &info,
            nullptr,
            &instance
        );

        if (result != VK_SUCCESS) {
            setStatus(
                "vkCreateInstance error: " +
                std::to_string(static_cast<int>(result))
            );
            return false;
        }

        return true;
    }

    bool createSurface() {
        VkAndroidSurfaceCreateInfoKHR info{
            VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR
        };

        info.window = window;

        VkResult result = vkCreateAndroidSurfaceKHR(
            instance,
            &info,
            nullptr,
            &surface
        );

        if (result != VK_SUCCESS) {
            setStatus(
                "vkCreateAndroidSurfaceKHR error: " +
                std::to_string(static_cast<int>(result))
            );
            return false;
        }

        return true;
    }

    bool choosePhysicalDevice() {
        uint32_t count = 0;

        VkResult result = vkEnumeratePhysicalDevices(
            instance,
            &count,
            nullptr
        );

        if (result != VK_SUCCESS || count == 0) {
            setStatus("No se encontraron GPU Vulkan");
            return false;
        }

        std::vector<VkPhysicalDevice> devices(count);

        result = vkEnumeratePhysicalDevices(
            instance,
            &count,
            devices.data()
        );

        if (result != VK_SUCCESS) {
            setStatus("Error enumerando GPU Vulkan");
            return false;
        }

        for (VkPhysicalDevice candidate : devices) {
            uint32_t familyCount = 0;

            vkGetPhysicalDeviceQueueFamilyProperties(
                candidate,
                &familyCount,
                nullptr
            );

            std::vector<VkQueueFamilyProperties> families(
                familyCount
            );

            vkGetPhysicalDeviceQueueFamilyProperties(
                candidate,
                &familyCount,
                families.data()
            );

            for (uint32_t i = 0; i < familyCount; ++i) {
                VkBool32 present = VK_FALSE;

                result = vkGetPhysicalDeviceSurfaceSupportKHR(
                    candidate,
                    i,
                    surface,
                    &present
                );

                if (
                    result == VK_SUCCESS &&
                    (families[i].queueFlags &
                     VK_QUEUE_GRAPHICS_BIT) &&
                    present
                ) {
                    physical = candidate;
                    queueFamily = i;

                    VkPhysicalDeviceProperties properties{};

                    vkGetPhysicalDeviceProperties(
                        candidate,
                        &properties
                    );

                    setStatus(
                        std::string("GPU Vulkan: ") +
                        properties.deviceName
                    );

                    return true;
                }
            }
        }

        setStatus(
            "No existe una cola compatible con gráficos y presentación"
        );

        return false;
    }

    bool createDevice() {
        float priority = 1.0f;

        VkDeviceQueueCreateInfo queueInfo{
            VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO
        };

        queueInfo.queueFamilyIndex = queueFamily;
        queueInfo.queueCount = 1;
        queueInfo.pQueuePriorities = &priority;

        const char* extensions[] = {
            VK_KHR_SWAPCHAIN_EXTENSION_NAME
        };

        VkPhysicalDeviceFeatures features{};

        VkDeviceCreateInfo info{
            VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO
        };

        info.queueCreateInfoCount = 1;
        info.pQueueCreateInfos = &queueInfo;
        info.enabledExtensionCount = 1;
        info.ppEnabledExtensionNames = extensions;
        info.pEnabledFeatures = &features;

        VkResult result = vkCreateDevice(
            physical,
            &info,
            nullptr,
            &device
        );

        if (result != VK_SUCCESS) {
            setStatus(
                "vkCreateDevice error: " +
                std::to_string(static_cast<int>(result))
            );
            return false;
        }

        vkGetDeviceQueue(
            device,
            queueFamily,
            0,
            &queue
        );

        return queue != VK_NULL_HANDLE;
    }

    bool createSwapchain() {
        VkSurfaceCapabilitiesKHR capabilities{};

        VkResult result =
            vkGetPhysicalDeviceSurfaceCapabilitiesKHR(
                physical,
                surface,
                &capabilities
            );

        if (result != VK_SUCCESS) {
            setStatus("Error consultando capacidades de superficie");
            return false;
        }

        uint32_t formatCount = 0;

        vkGetPhysicalDeviceSurfaceFormatsKHR(
            physical,
            surface,
            &formatCount,
            nullptr
        );

        if (formatCount == 0) {
            setStatus("La superficie no ofrece formatos Vulkan");
            return false;
        }

        std::vector<VkSurfaceFormatKHR> formats(formatCount);

        vkGetPhysicalDeviceSurfaceFormatsKHR(
            physical,
            surface,
            &formatCount,
            formats.data()
        );

        VkSurfaceFormatKHR selected = formats[0];

        for (const auto& candidate : formats) {
            if (
                candidate.format == VK_FORMAT_B8G8R8A8_UNORM &&
                candidate.colorSpace ==
                    VK_COLOR_SPACE_SRGB_NONLINEAR_KHR
            ) {
                selected = candidate;
                break;
            }
        }

        format = selected.format;

        uint32_t presentCount = 0;

        vkGetPhysicalDeviceSurfacePresentModesKHR(
            physical,
            surface,
            &presentCount,
            nullptr
        );

        std::vector<VkPresentModeKHR> modes(presentCount);

        if (presentCount > 0) {
            vkGetPhysicalDeviceSurfacePresentModesKHR(
                physical,
                surface,
                &presentCount,
                modes.data()
            );
        }

        VkPresentModeKHR presentMode =
            VK_PRESENT_MODE_FIFO_KHR;

        for (VkPresentModeKHR mode : modes) {
            if (mode == VK_PRESENT_MODE_MAILBOX_KHR) {
                presentMode = mode;
                break;
            }
        }

        if (capabilities.currentExtent.width != UINT32_MAX) {
            extent = capabilities.currentExtent;
        } else {
            extent.width = static_cast<uint32_t>(
                ANativeWindow_getWidth(window)
            );

            extent.height = static_cast<uint32_t>(
                ANativeWindow_getHeight(window)
            );

            extent.width = std::max(
                capabilities.minImageExtent.width,
                std::min(
                    capabilities.maxImageExtent.width,
                    extent.width
                )
            );

            extent.height = std::max(
                capabilities.minImageExtent.height,
                std::min(
                    capabilities.maxImageExtent.height,
                    extent.height
                )
            );
        }

        if (extent.width == 0 || extent.height == 0) {
            setStatus("Dimensiones de superficie Vulkan no válidas");
            return false;
        }

        uint32_t imageCount =
            capabilities.minImageCount + 1;

        if (
            capabilities.maxImageCount > 0 &&
            imageCount > capabilities.maxImageCount
        ) {
            imageCount = capabilities.maxImageCount;
        }

        VkCompositeAlphaFlagBitsKHR composite =
            VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR;

        const VkCompositeAlphaFlagBitsKHR choices[] = {
            VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR,
            VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR,
            VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR,
            VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR
        };

        for (VkCompositeAlphaFlagBitsKHR choice : choices) {
            if (
                capabilities.supportedCompositeAlpha & choice
            ) {
                composite = choice;
                break;
            }
        }

        VkImageUsageFlags usage =
            VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT;

        if (
            !(capabilities.supportedUsageFlags &
              VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT)
        ) {
            setStatus(
                "La superficie no admite COLOR_ATTACHMENT"
            );
            return false;
        }

        VkSwapchainCreateInfoKHR info{
            VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR
        };

        info.surface = surface;
        info.minImageCount = imageCount;
        info.imageFormat = format;
        info.imageColorSpace = selected.colorSpace;
        info.imageExtent = extent;
        info.imageArrayLayers = 1;
        info.imageUsage = usage;
        info.imageSharingMode = VK_SHARING_MODE_EXCLUSIVE;
        info.preTransform = capabilities.currentTransform;
        info.compositeAlpha = composite;
        info.presentMode = presentMode;
        info.clipped = VK_TRUE;
        info.oldSwapchain = VK_NULL_HANDLE;

        result = vkCreateSwapchainKHR(
            device,
            &info,
            nullptr,
            &swapchain
        );

        if (result != VK_SUCCESS) {
            setStatus(
                "vkCreateSwapchainKHR error: " +
                std::to_string(static_cast<int>(result))
            );
            return false;
        }

        uint32_t actualCount = 0;

        vkGetSwapchainImagesKHR(
            device,
            swapchain,
            &actualCount,
            nullptr
        );

        images.resize(actualCount);

        result = vkGetSwapchainImagesKHR(
            device,
            swapchain,
            &actualCount,
            images.data()
        );

        if (result != VK_SUCCESS || actualCount == 0) {
            setStatus("No se pudieron obtener imágenes de swapchain");
            return false;
        }

        views.resize(actualCount);

        for (uint32_t i = 0; i < actualCount; ++i) {
            VkImageViewCreateInfo viewInfo{
                VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO
            };

            viewInfo.image = images[i];
            viewInfo.viewType = VK_IMAGE_VIEW_TYPE_2D;
            viewInfo.format = format;

            viewInfo.components = {
                VK_COMPONENT_SWIZZLE_IDENTITY,
                VK_COMPONENT_SWIZZLE_IDENTITY,
                VK_COMPONENT_SWIZZLE_IDENTITY,
                VK_COMPONENT_SWIZZLE_IDENTITY
            };

            viewInfo.subresourceRange.aspectMask =
                VK_IMAGE_ASPECT_COLOR_BIT;

            viewInfo.subresourceRange.baseMipLevel = 0;
            viewInfo.subresourceRange.levelCount = 1;
            viewInfo.subresourceRange.baseArrayLayer = 0;
            viewInfo.subresourceRange.layerCount = 1;

            result = vkCreateImageView(
                device,
                &viewInfo,
                nullptr,
                &views[i]
            );

            if (result != VK_SUCCESS) {
                setStatus("Error creando VkImageView");
                return false;
            }
        }

        return true;
    }

    bool createRenderResources() {
        VkAttachmentDescription attachment{};

        attachment.format = format;
        attachment.samples = VK_SAMPLE_COUNT_1_BIT;
        attachment.loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
        attachment.storeOp = VK_ATTACHMENT_STORE_OP_STORE;
        attachment.stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
        attachment.stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
        attachment.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
        attachment.finalLayout = VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;

        VkAttachmentReference reference{};
        reference.attachment = 0;
        reference.layout =
            VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        VkSubpassDescription subpass{};
        subpass.pipelineBindPoint =
            VK_PIPELINE_BIND_POINT_GRAPHICS;
        subpass.colorAttachmentCount = 1;
        subpass.pColorAttachments = &reference;

        VkSubpassDependency dependency{};

        dependency.srcSubpass = VK_SUBPASS_EXTERNAL;
        dependency.dstSubpass = 0;

        dependency.srcStageMask =
            VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;

        dependency.dstStageMask =
            VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;

        dependency.dstAccessMask =
            VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;

        VkRenderPassCreateInfo passInfo{
            VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO
        };

        passInfo.attachmentCount = 1;
        passInfo.pAttachments = &attachment;
        passInfo.subpassCount = 1;
        passInfo.pSubpasses = &subpass;
        passInfo.dependencyCount = 1;
        passInfo.pDependencies = &dependency;

        VkResult result = vkCreateRenderPass(
            device,
            &passInfo,
            nullptr,
            &renderPass
        );

        if (result != VK_SUCCESS) {
            setStatus("Error creando render pass");
            return false;
        }

        framebuffers.resize(views.size());

        for (size_t i = 0; i < views.size(); ++i) {
            VkFramebufferCreateInfo info{
                VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO
            };

            info.renderPass = renderPass;
            info.attachmentCount = 1;
            info.pAttachments = &views[i];
            info.width = extent.width;
            info.height = extent.height;
            info.layers = 1;

            result = vkCreateFramebuffer(
                device,
                &info,
                nullptr,
                &framebuffers[i]
            );

            if (result != VK_SUCCESS) {
                setStatus("Error creando framebuffer");
                return false;
            }
        }

        VkCommandPoolCreateInfo poolInfo{
            VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO
        };

        poolInfo.flags =
            VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;

        poolInfo.queueFamilyIndex = queueFamily;

        result = vkCreateCommandPool(
            device,
            &poolInfo,
            nullptr,
            &commandPool
        );

        if (result != VK_SUCCESS) {
            setStatus("Error creando command pool");
            return false;
        }

        commands.resize(framebuffers.size());

        VkCommandBufferAllocateInfo allocInfo{
            VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO
        };

        allocInfo.commandPool = commandPool;
        allocInfo.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
        allocInfo.commandBufferCount =
            static_cast<uint32_t>(commands.size());

        result = vkAllocateCommandBuffers(
            device,
            &allocInfo,
            commands.data()
        );

        if (result != VK_SUCCESS) {
            setStatus("Error reservando command buffers");
            return false;
        }

        for (size_t i = 0; i < commands.size(); ++i) {
            VkCommandBufferBeginInfo begin{
                VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO
            };

            result = vkBeginCommandBuffer(
                commands[i],
                &begin
            );

            if (result != VK_SUCCESS) {
                setStatus("Error iniciando command buffer");
                return false;
            }

            VkClearValue clear{};
            clear.color = {{
                0.035f,
                0.055f,
                0.09f,
                1.0f
            }};

            VkRenderPassBeginInfo render{
                VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO
            };

            render.renderPass = renderPass;
            render.framebuffer = framebuffers[i];
            render.renderArea.extent = extent;
            render.clearValueCount = 1;
            render.pClearValues = &clear;

            vkCmdBeginRenderPass(
                commands[i],
                &render,
                VK_SUBPASS_CONTENTS_INLINE
            );

            vkCmdEndRenderPass(commands[i]);

            result = vkEndCommandBuffer(commands[i]);

            if (result != VK_SUCCESS) {
                setStatus("Error finalizando command buffer");
                return false;
            }
        }

        VkSemaphoreCreateInfo semaphoreInfo{
            VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO
        };

        result = vkCreateSemaphore(
            device,
            &semaphoreInfo,
            nullptr,
            &acquired
        );

        if (result != VK_SUCCESS) return false;

        result = vkCreateSemaphore(
            device,
            &semaphoreInfo,
            nullptr,
            &rendered
        );

        if (result != VK_SUCCESS) return false;

        VkFenceCreateInfo fenceInfo{
            VK_STRUCTURE_TYPE_FENCE_CREATE_INFO
        };

        fenceInfo.flags = VK_FENCE_CREATE_SIGNALED_BIT;

        result = vkCreateFence(
            device,
            &fenceInfo,
            nullptr,
            &fence
        );

        if (result != VK_SUCCESS) return false;

        return true;
    }

    bool initialize() {
        if (!createInstance()) return false;
        if (!createSurface()) return false;
        if (!choosePhysicalDevice()) return false;
        if (!createDevice()) return false;
        if (!createSwapchain()) return false;
        if (!createRenderResources()) return false;

        setStatus(
            "Vulkan Android activo: dispositivo, swapchain y render pass"
        );

        return true;
    }

    void draw() {
        VkResult result = vkWaitForFences(
            device,
            1,
            &fence,
            VK_TRUE,
            UINT64_MAX
        );

        if (result != VK_SUCCESS) return;

        uint32_t imageIndex = 0;

        result = vkAcquireNextImageKHR(
            device,
            swapchain,
            UINT64_MAX,
            acquired,
            VK_NULL_HANDLE,
            &imageIndex
        );

        if (
            result == VK_ERROR_OUT_OF_DATE_KHR ||
            result == VK_SUBOPTIMAL_KHR
        ) {
            setStatus(
                "Swapchain obsoleta: requiere recreación"
            );
            running = false;
            return;
        }

        if (result != VK_SUCCESS) {
            setStatus(
                "Error adquiriendo imagen: " +
                std::to_string(static_cast<int>(result))
            );
            running = false;
            return;
        }

        if (imageIndex >= commands.size()) {
            running = false;
            return;
        }

        result = vkResetFences(
            device,
            1,
            &fence
        );

        if (result != VK_SUCCESS) {
            running = false;
            return;
        }

        VkPipelineStageFlags waitStage =
            VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;

        VkSubmitInfo submit{
            VK_STRUCTURE_TYPE_SUBMIT_INFO
        };

        submit.waitSemaphoreCount = 1;
        submit.pWaitSemaphores = &acquired;
        submit.pWaitDstStageMask = &waitStage;
        submit.commandBufferCount = 1;
        submit.pCommandBuffers = &commands[imageIndex];
        submit.signalSemaphoreCount = 1;
        submit.pSignalSemaphores = &rendered;

        result = vkQueueSubmit(
            queue,
            1,
            &submit,
            fence
        );

        if (result != VK_SUCCESS) {
            setStatus("Error enviando comandos Vulkan");
            running = false;
            return;
        }

        VkPresentInfoKHR present{
            VK_STRUCTURE_TYPE_PRESENT_INFO_KHR
        };

        present.waitSemaphoreCount = 1;
        present.pWaitSemaphores = &rendered;
        present.swapchainCount = 1;
        present.pSwapchains = &swapchain;
        present.pImageIndices = &imageIndex;

        result = vkQueuePresentKHR(
            queue,
            &present
        );

        if (
            result == VK_ERROR_OUT_OF_DATE_KHR ||
            result == VK_SUBOPTIMAL_KHR
        ) {
            setStatus(
                "Presentación Vulkan necesita recrear swapchain"
            );
            running = false;
        } else if (result != VK_SUCCESS) {
            setStatus(
                "Error de presentación Vulkan: " +
                std::to_string(static_cast<int>(result))
            );
            running = false;
        }
    }

    void cleanup() {
        if (device != VK_NULL_HANDLE) {
            vkDeviceWaitIdle(device);

            if (fence != VK_NULL_HANDLE) {
                vkDestroyFence(device, fence, nullptr);
                fence = VK_NULL_HANDLE;
            }

            if (acquired != VK_NULL_HANDLE) {
                vkDestroySemaphore(
                    device, acquired, nullptr
                );
                acquired = VK_NULL_HANDLE;
            }

            if (rendered != VK_NULL_HANDLE) {
                vkDestroySemaphore(
                    device, rendered, nullptr
                );
                rendered = VK_NULL_HANDLE;
            }

            if (commandPool != VK_NULL_HANDLE) {
                vkDestroyCommandPool(
                    device, commandPool, nullptr
                );
                commandPool = VK_NULL_HANDLE;
            }

            for (VkFramebuffer framebuffer : framebuffers) {
                vkDestroyFramebuffer(
                    device, framebuffer, nullptr
                );
            }

            framebuffers.clear();
            commands.clear();

            if (renderPass != VK_NULL_HANDLE) {
                vkDestroyRenderPass(
                    device, renderPass, nullptr
                );
                renderPass = VK_NULL_HANDLE;
            }

            for (VkImageView view : views) {
                vkDestroyImageView(
                    device, view, nullptr
                );
            }

            views.clear();
            images.clear();

            if (swapchain != VK_NULL_HANDLE) {
                vkDestroySwapchainKHR(
                    device, swapchain, nullptr
                );
                swapchain = VK_NULL_HANDLE;
            }

            vkDestroyDevice(device, nullptr);
            device = VK_NULL_HANDLE;
            queue = VK_NULL_HANDLE;
        }

        if (
            surface != VK_NULL_HANDLE &&
            instance != VK_NULL_HANDLE
        ) {
            vkDestroySurfaceKHR(
                instance, surface, nullptr
            );
            surface = VK_NULL_HANDLE;
        }

        if (instance != VK_NULL_HANDLE) {
            vkDestroyInstance(instance, nullptr);
            instance = VK_NULL_HANDLE;
        }

        if (window != nullptr) {
            ANativeWindow_release(window);
            window = nullptr;
        }

        physical = VK_NULL_HANDLE;
        queueFamily = UINT32_MAX;

        setStatus("Vulkan detenido");
    }
};

Renderer g_renderer;
std::mutex g_rendererMutex;

}

bool pl_start_vulkan(ANativeWindow* window) {
    if (!window) return false;

    pl_stop_vulkan();

    std::lock_guard<std::mutex> lock(g_rendererMutex);

    g_renderer.window = window;
    ANativeWindow_acquire(window);

    if (!g_renderer.initialize()) {
        g_renderer.cleanup();
        return false;
    }

    g_renderer.running = true;

    g_renderer.worker = std::thread([] {
        while (g_renderer.running.load()) {
            g_renderer.draw();

            if (g_renderer.running.load()) {
                std::this_thread::sleep_for(
                    std::chrono::milliseconds(16)
                );
            }
        }
    });

    return true;
}

void pl_stop_vulkan() {
    std::lock_guard<std::mutex> lock(g_rendererMutex);

    g_renderer.running = false;

    if (g_renderer.worker.joinable()) {
        g_renderer.worker.join();
    }

    if (
        g_renderer.instance != VK_NULL_HANDLE ||
        g_renderer.device != VK_NULL_HANDLE ||
        g_renderer.window != nullptr
    ) {
        g_renderer.cleanup();
    }
}

std::string pl_vulkan_status() {
    std::lock_guard<std::mutex> lock(
        g_renderer.statusMutex
    );

    return g_renderer.status;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pocketlinux_NativeBridge_vulkanInfo(
    JNIEnv* env,
    jobject
) {
    const std::string status = pl_vulkan_status();
    return env->NewStringUTF(status.c_str());
}
