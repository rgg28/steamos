package com.pocketlinux

import android.content.Context
import java.io.File
import java.io.FileOutputStream

object RuntimeAssets {

    private const val ASSET_ROOT = "runtime"

    private val requiredExecutables = listOf(
        "box64",
        "proot",
        "proot-loader"
    )

    fun extract(context: Context) {
        val runtimeDirectory = File(context.filesDir, "pocketlinux/bin")
        runtimeDirectory.mkdirs()

        requiredExecutables.forEach { name ->
            val target = File(runtimeDirectory, name)
            copyAsset(context, "$ASSET_ROOT/$name", target)

            check(target.isFile && target.length() > 0L) {
                "Falta el componente runtime/$name"
            }

            check(target.setExecutable(true, false) || target.canExecute()) {
                "No se pudo habilitar la ejecución de $name"
            }
        }

        val libraries = File(runtimeDirectory, "proot-libs")
        copyDirectory(context, "$ASSET_ROOT/proot-libs", libraries)

        check(libraries.isDirectory) {
            "Falta runtime/proot-libs"
        }

        val optionalDirectories = listOf(
            "wine",
            "proton",
            "dxvk",
            "vkd3d",
            "turnip"
        )

        optionalDirectories.forEach { name ->
            val source = "$ASSET_ROOT/$name"
            val destination = File(runtimeDirectory, name)

            if (assetExists(context, source)) {
                copyDirectory(context, source, destination)
            }
        }
    }

    private fun assetExists(context: Context, path: String): Boolean {
        return try {
            context.assets.list(path)?.isNotEmpty() == true
        } catch (_: Exception) {
            false
        }
    }

    private fun copyDirectory(
        context: Context,
        assetPath: String,
        destination: File
    ) {
        val children = context.assets.list(assetPath)
            ?: throw IllegalStateException("No existe $assetPath")

        destination.mkdirs()

        for (child in children) {
            val childAsset = "$assetPath/$child"
            val childDestination = File(destination, child)

            val nested = context.assets.list(childAsset)

            if (nested != null && nested.isNotEmpty()) {
                copyDirectory(context, childAsset, childDestination)
            } else {
                copyAsset(context, childAsset, childDestination)
            }
        }
    }

    private fun copyAsset(
        context: Context,
        assetPath: String,
        destination: File
    ) {
        destination.parentFile?.mkdirs()

        context.assets.open(assetPath).use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output)
                output.fd.sync()
            }
        }
    }
}
