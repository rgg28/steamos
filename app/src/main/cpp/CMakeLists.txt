cmake_minimum_required(VERSION 3.22.1)

project(pocketlinux LANGUAGES C CXX)

add_library(
    pocketlinux
    SHARED
    runtime_bridge.cpp
    vulkan_bridge.cpp
)

target_compile_features(
    pocketlinux
    PRIVATE
    cxx_std_17
)

find_library(log-lib log)
find_library(android-lib android)
find_library(vulkan-lib vulkan)

target_link_libraries(
    pocketlinux
    ${log-lib}
    ${android-lib}
)

if(vulkan-lib)
    target_link_libraries(
        pocketlinux
        ${vulkan-lib}
    )

    target_compile_definitions(
        pocketlinux
        PRIVATE
        POCKETLINUX_HAS_VULKAN=1
    )
endif()
