# PocketLinux

Independent Android-hosted ARM64 gaming launcher prototype. This repository is **not a DroidDeck fork**.

## Current milestone (0.1)
- Android APK targeting ARM64 devices.
- No QEMU, no `qemu-user-static`, no binfmt.
- Reads games from the phone's shared storage; it does not bundle or duplicate game files.
- In-app browser for folders and `.exe` files.
- Saves selected executable paths as local game entries.
- GitHub Actions builds a debug APK.

## Important compatibility status
This is a launcher/storage MVP, **not yet a working Steam/Proton gaming runtime**.

Valve documents Proton + FEX on Steam Frame, but Valve does not generally support Steam for Linux on arbitrary ARM hardware. The Snapdragon 695 / Adreno 619 is also below the Adreno 730-or-newer baseline stated by DroidDeck's 0.2.0 release notes. Steam/Proton/FEX on this phone must therefore be treated as experimental and may fail at graphics/runtime initialization.

The app requests Android's "All files access" special permission so the Linux runtime can eventually access real paths such as `/storage/emulated/0/Games/...`. It does not copy game directories into the APK or rootfs.

## Build
Push this repository to GitHub. The workflow `.github/workflows/build-android.yml` builds:
`app/build/outputs/apk/debug/app-debug.apk`

## Next engineering milestones
1. Validate direct shared-storage access on Android 15 without root.
2. Add a runtime interface and process supervisor.
3. Build/validate ARM64 FEX host runtime without QEMU.
4. Validate Vulkan/Turnip on the target GPU.
5. Only then integrate the Steam ARM64 client and ARM64 Proton/FEX components where licensing and distribution permit.
6. Add a Big Picture boot target only after Steam starts reliably.

## Why no bundled Steam/Proton yet?
A successful APK build is not proof that Steam ARM64 or Windows games work. The native Steam client and Proton ARM64 components are not a general supported Linux ARM distribution for every device. The target Adreno 619 also needs independent driver/runtime validation.
