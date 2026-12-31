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
    fun summary(): String = listOf(
        "PRoot: ${if (proot) "presente" else "ausente"}",
        "Box64: ${if (box64) "presente" else "ausente"}",
        "Wine: ${if (wine) "presente" else "ausente"}",
        "Steam: ${if (steam) "presente" else "ausente"}",
        "Proton: ${if (proton) "presente" else "ausente"}",
        "Turnip: ${if (turnip) "paquete presente (driver no confirmado)" else "ausente"}"
    ).joinToString("\n")
}

object RuntimeAssets {
    fun root(context: Context) =
        File(context.filesDir, "pocketlinux")

    fun rootfs(context: Context) =
        File(root(context), "debian")

    fun bin(context: Context) =
        File(root(context), "bin")

    fun ensureLayout(context: Context) {
        listOf(
            root(context),
            rootfs(context),
            bin(context),
            File(root(context), "tmp"),
            File(root(context), "drivers"),
            File(root(context), "logs")
        ).forEach { it.mkdirs() }
    }

    fun inspect(context: Context): RuntimeInventory {
        val b = bin(context)
        val r = rootfs(context)

        return RuntimeInventory(
            proot = File(b, "proot").exists(),
            box64 = File(b, "box64").exists() ||
                File(r, "usr/local/bin/box64").exists(),
            wine = File(r, "usr/bin/wine").exists() ||
                File(r, "usr/bin/wine64").exists(),
            steam = File(r, "usr/bin/steam").exists() ||
                File(r, "home/pocket/.steam/steam/steam.sh").exists(),
            proton = File(r, "home/pocket/.steam/steam/steamapps/common")
                .listFiles()
                ?.any {
                    it.name.startsWith("Proton") ||
                    it.name.startsWith("GE-Proton")
                } == true,
            turnip = File(root(context), "drivers/turnip").exists()
        )
    }

    fun readManifest(context: Context): JSONObject {
        val file = File(root(context), "runtime-manifest.json")
        return if (file.isFile) {
            runCatching {
                JSONObject(file.readText())
            }.getOrDefault(JSONObject())
        } else {
            JSONObject()
        }
    }
}
