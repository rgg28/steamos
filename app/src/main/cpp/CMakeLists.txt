cmake_minimum_required(VERSION 3.22.1)

project(pocketlinux LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(pocketlinux SHARED
    vulkan_probe.cpp
    runtime_bridge.cpp
)

find_library(log-lib log REQUIRED)
find_library(android-lib android REQUIRED)
find_library(vulkan-lib vulkan)

target_link_libraries(pocketlinux
    ${log-lib}
    ${android-lib}
)

if(vulkan-lib)
    target_link_libraries(pocketlinux ${vulkan-lib})
    target_compile_definitions(pocketlinux PRIVATE POCKETLINUX_HAS_VULKAN=1)
endif()
