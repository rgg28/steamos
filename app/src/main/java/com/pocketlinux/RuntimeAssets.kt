package com.pocketlinux

import android.content.Context
import java.io.File
import java.io.FileOutputStream

object RuntimeAssets {

    private const val ASSET_ROOT = "runtime"

    fun extract(context: Context) {
        val destination = File(context.filesDir, "pocketlinux/bin")
        destination.mkdirs()

        val requiredFiles = listOf(
            "proot",
            "proot-loader",
            "box64"
        )

        for (name in requiredFiles) {
            val target = File(destination, name)
            copyAsset(context, "$ASSET_ROOT/$name", target)
            check(target.isFile && target.length() > 0) {
                "No se pudo extraer runtime/$name"
            }
            check(target.setExecutable(true, false) || target.canExecute()) {
                "No se pudo marcar $name como ejecutable."
            }
        }

        val libraries = File(destination, "proot-libs")
        copyAsset(context, "$ASSET_ROOT/proot-libs", libraries)

        check(libraries.isDirectory) {
            "No se encontró runtime/proot-libs."
        }
    }

    private fun copyAsset(
        context: Context,
        assetPath: String,
        destination: File
    ) {
        val children = context.assets.list(assetPath) ?: emptyArray()

        if (children.isNotEmpty()) {
            destination.mkdirs()

            for (child in children) {
                copyAsset(
                    context,
                    "$assetPath/$child",
                    File(destination, child)
                )
            }
            return
        }

        destination.parentFile?.mkdirs()

        context.assets.open(assetPath).use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output)
            }
        }
    }
}
