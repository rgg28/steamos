#pragma once

#include <android/native_window.h>
#include <string>

bool pl_start_vulkan(ANativeWindow* window);
void pl_stop_vulkan();
std::string pl_vulkan_status();
