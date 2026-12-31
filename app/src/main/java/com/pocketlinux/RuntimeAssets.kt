package com.pocketlinux

import android.content.Context
import java.io.File

object RuntimeAssets {

    private val requiredLibraries = listOf(
        "libbox64.so",
        "libproot.so",
        "libproot-loader.so",
        "libproot-userland.so"
    )

    fun extract(context: Context) {
        val nativeDirectory = File(context.applicationInfo.nativeLibraryDir)

        check(nativeDirectory.isDirectory) {
            "No se encontró el directorio de bibliotecas nativas."
        }

        requiredLibraries.forEach { name ->
            val library = File(nativeDirectory, name)

            check(library.isFile && library.length() > 0L) {
                "Falta el componente nativo: $name"
            }
        }

        val manifest = context.assets.open("runtime/manifest.json")
            .bufferedReader()
            .use { it.readText() }

        check(manifest.contains("\"architecture\": \"arm64-v8a\"")) {
            "El runtime no corresponde a ARM64."
        }
    }

    fun nativeFile(context: Context, name: String): File {
        require(name in requiredLibraries) {
            "Biblioteca no autorizada: $name"
        }

        return File(context.applicationInfo.nativeLibraryDir, name).also {
            check(it.isFile && it.canRead()) {
                "No se encuentra $name"
            }
        }
    }
}
