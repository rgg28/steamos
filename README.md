# PocketLinux

Independent Android ARM64 gaming runtime project.

## Version 0.4.0

### Current implementation

- Native Android ARM64 application.
- Native Vulkan physical-device detection.
- Vulkan loader initialization test.
- Android device and ABI diagnostics.
- Shared storage folder selection through SAF.
- Shared storage read/write/delete test.
- Private storage read/write/delete test.
- Native C++ component compiled with Android NDK.
- GitHub Actions ARM64 APK build.

### Architecture

PocketLinux is an independent project.

It is not a DroidDeck fork.

It does not use QEMU or qemu-user-static.

### Current runtime status

Not yet integrated:

- Linux ARM64 userspace.
- Steam ARM64 client.
- FEX.
- Box64.
- Wine.
- Proton.
- DXVK.
- VKD3D-Proton.
- Gamescope.
- Android graphics and audio bridge.

### Storage policy

PocketLinux does not copy game files during the
storage diagnostic.

The current SAF test only verifies document-provider
read/write/delete access.

SAF access does not provide a POSIX filesystem mount.
Linux runtime compatibility must be tested separately.

### Build

GitHub Actions:

PocketLinux ARM64 Build

Artifact:

PocketLinux-ARM64-0.4.0
