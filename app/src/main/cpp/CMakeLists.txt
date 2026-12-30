cmake_minimum_required(VERSION 3.22.1)

project(pocketlinux)

add_library(
    pocketlinux
    SHARED
    vulkan_probe.cpp
)

find_library(
    log-lib
    log
)

find_library(
    vulkan-lib
    vulkan
)

target_link_libraries(
    pocketlinux
    ${log-lib}
    ${vulkan-lib}
)
