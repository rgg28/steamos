package com.pocketlinux

import android.content.Context
import org.json.JSONObject
import java.io.File

data class RuntimeInventory(
    val proot: Boolean,
    val box64: Boolean,
    val wine: Boolean,
    val steam: Boolean,
    val proton: Boolean,
    val turnip: Boolean
) {
    fun summary(): String {
        return listOf(
            "PRoot: ${if (proot) "presente" else "ausente"}",
            "Box64: ${if (box64) "presente" else "ausente"}",
            "Wine: ${if (wine) "presente" else "ausente"}",
            "Steam: ${if (steam) "presente" else "ausente"}",
            "Proton: ${if (proton) "presente" else "ausente"}",
            "Turnip: ${if (turnip) "paquete presente (driver no confirmado)" else "ausente"}"
        ).joinToString("\n")
    }
}

object RuntimeAssets {

    private const val APP_DIRECTORY = "pocketlinux"
    private const val ROOTFS_DIRECTORY = "debian"
    private const val BIN_DIRECTORY = "bin"

    fun root(context: Context): File {
        return File(context.filesDir, APP_DIRECTORY)
    }

    fun rootfs(context: Context): File {
        return File(root(context), ROOTFS_DIRECTORY)
    }

    fun bin(context: Context): File {
        return File(root(context), BIN_DIRECTORY)
    }

    fun temp(context: Context): File {
        return File(root(context), "tmp")
    }

    fun logs(context: Context): File {
        return File(root(context), "logs")
    }

    fun drivers(context: Context): File {
        return File(root(context), "drivers")
    }

    fun ensureLayout(context: Context) {
        listOf(
            root(context),
            rootfs(context),
            bin(context),
            temp(context),
            logs(context),
            drivers(context),
            File(drivers(context), "turnip"),
            File(root(context), "downloads"),
            File(root(context), "proton"),
            File(root(context), "wine")
        ).forEach { directory ->
            if (!directory.exists()) {
                directory.mkdirs()
            }
        }
    }

    fun inspect(context: Context): RuntimeInventory {
        return inspectFromPaths(
            root(context),
            rootfs(context),
            bin(context)
        )
    }

    fun inspectFromPaths(
        base: File,
        rootfs: File,
        bin: File
    ): RuntimeInventory {

        val proot = listOf(
            File(bin, "proot"),
            File(bin, "proot-userland")
        ).any { it.isFile && it.canExecute() }

        val box64 = listOf(
            File(bin, "box64"),
            File(rootfs, "usr/local/bin/box64"),
            File(rootfs, "usr/bin/box64")
        ).any { it.isFile }

        val wine = listOf(
            File(rootfs, "usr/bin/wine"),
            File(rootfs, "usr/bin/wine64"),
            File(rootfs, "usr/local/bin/wine")
        ).any { it.exists() }

        val steam = listOf(
            File(rootfs, "usr/bin/steam"),
            File(rootfs, "usr/games/steam"),
            File(rootfs, "home/pocket/.steam/steam/steam.sh"),
            File(rootfs, "root/.steam/steam/steam.sh")
        ).any { it.exists() }

        val steamApps = listOf(
            File(rootfs, "home/pocket/.steam/steam/steamapps/common"),
            File(rootfs, "root/.steam/steam/steamapps/common")
        )

        val proton = steamApps.any { directory ->
            directory.listFiles()?.any { entry ->
                entry.isDirectory &&
                    (
                        entry.name.startsWith("Proton") ||
                        entry.name.startsWith("GE-Proton")
                    )
            } == true
        } || File(base, "proton").listFiles()?.any {
            it.name.startsWith("Proton") ||
                it.name.startsWith("GE-Proton")
        } == true

        val turnip = listOf(
            File(base, "drivers/turnip"),
            File(base, "drivers/turnip/libvulkan_freedreno.so"),
            File(base, "drivers/turnip/libvulkan_freedreno.so.1")
        ).any { it.exists() }

        return RuntimeInventory(
            proot = proot,
            box64 = box64,
            wine = wine,
            steam = steam,
            proton = proton,
            turnip = turnip
        )
    }

    fun readManifest(context: Context): JSONObject {
        val manifest = File(
            root(context),
            "runtime-manifest.json"
        )

        if (!manifest.isFile) {
            return JSONObject()
        }

        return runCatching {
            JSONObject(manifest.readText())
        }.getOrElse {
            JSONObject()
        }
    }

    fun writeManifest(
        context: Context,
        manifest: JSONObject
    ) {
        ensureLayout(context)

        File(
            root(context),
            "runtime-manifest.json"
        ).writeText(
            manifest.toString(2)
        )
    }

    fun executable(
        context: Context,
        name: String
    ): File? {
        val candidates = when (name.lowercase()) {
            "proot" -> listOf(
                File(bin(context), "proot"),
                File(bin(context), "proot-userland")
            )

            "box64" -> listOf(
                File(bin(context), "box64"),
                File(rootfs(context), "usr/local/bin/box64"),
                File(rootfs(context), "usr/bin/box64")
            )

            else -> listOf(
                File(bin(context), name),
                File(rootfs(context), "usr/bin/$name"),
                File(rootfs(context), "usr/local/bin/$name")
            )
        }

        return candidates.firstOrNull {
            it.isFile && it.canExecute()
        }
    }

    fun verifyRootfs(context: Context): Result<Unit> {
        return runCatching {
            val rootfs = rootfs(context)

            require(File(rootfs, "usr").isDirectory) {
                "Falta el directorio usr del rootfs"
            }

            require(
                File(rootfs, "bin").exists() ||
                    File(rootfs, "usr/bin").exists()
            ) {
                "No se encontraron los ejecutables Linux"
            }

            require(File(rootfs, "etc").isDirectory) {
                "Falta el directorio etc"
            }
        }
    }

    fun verifyHostRuntime(context: Context): Result<Unit> {
        return runCatching {
            val proot = executable(context, "proot")

            require(proot != null) {
                "PRoot ARM64 ejecutable no encontrado"
            }

            require(proot.canExecute()) {
                "PRoot no tiene permisos de ejecución"
            }
        }
    }

    fun runtimeSummary(context: Context): String {
        val inventory = inspect(context)

        return buildString {
            appendLine("PocketLinux Runtime")
            appendLine("===================")
            appendLine(inventory.summary())
            appendLine()
            appendLine(
                "Rootfs: ${
                    if (verifyRootfs(context).isSuccess) {
                        "válido"
                    } else {
                        "no instalado o incompleto"
                    }
                }"
            )
            appendLine(
                "Host runtime: ${
                    if (verifyHostRuntime(context).isSuccess) {
                        "PRoot detectado"
                    } else {
                        "PRoot ausente"
                    }
                }"
            )
        }
    }
}
