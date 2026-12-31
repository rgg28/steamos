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

target_compile_options(
    pocketlinux
    PRIVATE
    -Wall
    -Wextra
    -Wno-unused-parameter
)

find_library(log-lib log REQUIRED)
find_library(android-lib android REQUIRED)
find_library(vulkan-lib vulkan REQUIRED)

target_link_libraries(
    pocketlinux
    PRIVATE
    ${log-lib}
    ${android-lib}
    ${vulkan-lib}
)
