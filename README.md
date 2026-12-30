
# PocketLinux

Independent ARM64 gaming runtime for Android.

## Build targets

### Android application
- Native Android ARM64 application.
- Vulkan hardware detection.
- Android storage access through SAF.
- Native C++ JNI layer.
- GitHub Actions APK build.

### Linux ARM64 compatibility component
- Box64 built from the official upstream source.
- ARM64 dynamic recompiler enabled.
- Linux ARM64 target.
- Built separately from the Android APK.

## Architecture

PocketLinux is an independent implementation.

It does not integrate Winlator, DroidDeck or GameNative.
It does not use QEMU as an execution engine.

Technology components are built independently.

## Runtime integration status

| Component | Status |
|---|---|
| Android ARM64 app | Build configured |
| Vulkan detection | Implemented |
| Box64 Linux ARM64 | Build configured |
| Linux ARM64 userspace | Not integrated |
| glibc runtime | Not integrated |
| Wine | Not integrated |
| Proton | Not integrated |
| DXVK | Not integrated |
| VKD3D-Proton | Not integrated |
| Steam client | Not integrated |
| Android audio bridge | Not integrated |
| Android input bridge | Not integrated |

## Important

The Box64 artifact is a Linux ARM64 executable.
It is not an Android executable and cannot be launched
directly by the current APK.

It requires a compatible Linux ARM64 userspace,
glibc libraries and filesystem environment.

The Android SAF folder URI is not a POSIX mount.
Game files are not copied or duplicated by the
storage diagnostic.

## Build

Run the GitHub Actions workflow:

PocketLinux ARM64 Build

Artifacts:

- PocketLinux-Android-ARM64
- PocketLinux-Box64-Linux-ARM64
