package com.pocketlinux

import android.content.Context
import android.system.Os
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class LinuxRuntime(private val context: Context) {

    private val base = File(context.filesDir, "pocketlinux")
    private val rootfs = File(base, "debian")
    private val bin = File(base, "bin")

    companion object {
        private const val RELEASE_API =
            "https://api.github.com/repos/termux/proot-distro/releases/latest"

        private const val RELEASE_ASSET_PREFIX = "debian-"
        private const val RELEASE_ASSET_SUFFIX = "-aarch64-pd"
    }

    fun isInstalled(): Boolean {
        return File(rootfs, "usr/bin").isDirectory &&
            File(rootfs, "usr/local/bin/box64").canExecute() &&
            File(bin, "proot").canExecute() &&
            File(bin, "proot-loader").isFile
    }

    fun install(progress: (String) -> Unit) {
        base.mkdirs()
        bin.mkdirs()

        progress("Preparando componentes Android...")
        RuntimeAssets.extract(context)

        check(File(bin, "proot").canExecute()) {
            "PRoot no está disponible."
        }
        check(File(bin, "proot-loader").isFile) {
            "Falta proot-loader."
        }
        check(File(bin, "box64").canExecute()) {
            "Box64 no está disponible."
        }

        if (!File(rootfs, "usr/bin").isDirectory) {
            val archive = File(base, "debian-rootfs.tar.xz")

            progress("Buscando la imagen Debian ARM64...")
            val downloadUrl = findDebianRootfsUrl()

            progress("Descargando Debian ARM64...")
            download(downloadUrl, archive, progress)

            progress("Extrayendo Debian...")
            rootfs.mkdirs()
            extractTarXz(archive, rootfs)
            archive.delete()
        }

        progress("Configurando Debian...")
        configureRootfs()

        progress("Instalando Box64 en Debian...")
        installBox64()

        progress("Instalando dependencias Linux, Wine y Steam...")
        runGuestCommand(
            listOf("/bin/bash", "-lc", setupScript()),
            progress
        )

        progress("Entorno Linux preparado.")
    }

    private fun findDebianRootfsUrl(): String {
        val connection = URL(RELEASE_API).openConnection()
            as HttpURLConnection

        connection.connectTimeout = 20000
        connection.readTimeout = 30000
        connection.setRequestProperty(
            "Accept",
            "application/vnd.github+json"
        )
        connection.setRequestProperty(
            "User-Agent",
            "PocketLinux"
        )

        try {
            check(connection.responseCode == 200) {
                "No se pudo consultar la versión de Debian: HTTP ${connection.responseCode}"
            }

            val release = connection.inputStream.bufferedReader().use {
                JSONObject(it.readText())
            }

            val assets = release.getJSONArray("assets")

            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.getString("name")

                if (
                    name.startsWith(RELEASE_ASSET_PREFIX) &&
                    name.contains(RELEASE_ASSET_SUFFIX) &&
                    name.endsWith(".tar.xz")
                ) {
                    return asset.getString("browser_download_url")
                }
            }

            throw IllegalStateException(
                "La última versión de PRoot-Distro no contiene una imagen Debian ARM64 reconocible."
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun configureRootfs() {
        File(rootfs, "etc").mkdirs()
        File(rootfs, "root").mkdirs()
        File(rootfs, "tmp").mkdirs()
        File(rootfs, "dev").mkdirs()
        File(rootfs, "proc").mkdirs()
        File(rootfs, "sys").mkdirs()

        File(rootfs, "etc/resolv.conf").writeText(
            "nameserver 1.1.1.1\nnameserver 8.8.8.8\n"
        )

        File(rootfs, "etc/apt/sources.list").writeText(
            """
            deb http://deb.debian.org/debian stable main contrib non-free non-free-firmware
            deb http://deb.debian.org/debian stable-updates main contrib non-free non-free-firmware
            deb http://security.debian.org/debian-security stable-security main contrib non-free non-free-firmware
            """.trimIndent() + "\n"
        )
    }

    private fun installBox64() {
        val source = File(bin, "box64")
        val destination = File(rootfs, "usr/local/bin/box64")

        destination.parentFile?.mkdirs()
        source.copyTo(destination, overwrite = true)

        check(destination.setExecutable(true, false) || destination.canExecute()) {
            "No se pudo instalar Box64."
        }
    }

    private fun setupScript(): String = """
        set -e

        dpkg --add-architecture amd64
        dpkg --add-architecture i386

        apt-get update

        DEBIAN_FRONTEND=noninteractive apt-get install -y \
            ca-certificates \
            curl \
            wget \
            dbus \
            xz-utils \
            libgl1:amd64 \
            libvulkan1:amd64 \
            libasound2:amd64 \
            libx11-6:amd64 \
            libxext6:amd64 \
            libxrandr2:amd64 \
            libxrender1:amd64 \
            libxi6:amd64 \
            libxcursor1:amd64 \
            libxinerama1:amd64 \
            libxcomposite1:amd64 \
            libxdamage1:amd64 \
            libxfixes3:amd64 \
            libxss1:amd64 \
            libxtst6:amd64 \
            libnss3:amd64 \
            libgbm1:amd64 \
            libdrm2:amd64 \
            lib32gcc-s1:amd64 \
            lib32stdc++6:amd64 \
            lib32z1:amd64

        DEBIAN_FRONTEND=noninteractive apt-get install -y \
            steam-installer:amd64 \
            wine64:amd64

        apt-get clean
        rm -rf /var/lib/apt/lists/*
    """.trimIndent()

    private fun createGuestProcess(command: List<String>): Process {
        val proot = File(bin, "proot").absolutePath
        val loader = File(bin, "proot-loader").absolutePath
        val libraries = File(bin, "proot-libs").absolutePath

        val args = mutableListOf(
            proot,
            "--link2symlink",
            "-0",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-w", "/root"
        )

        args.addAll(command)

        val temporary = File(base, "tmp")
        temporary.mkdirs()

        return ProcessBuilder(args)
            .directory(base)
            .redirectErrorStream(true)
            .apply {
                environment()["PROOT_LOADER"] = loader
                environment()["PROOT_TMP_DIR"] = temporary.absolutePath
                environment()["LD_LIBRARY_PATH"] =
                    libraries + ":" +
                    (environment()["LD_LIBRARY_PATH"] ?: "")
            }
            .start()
    }

    private fun runGuestCommand(
        command: List<String>,
        progress: (String) -> Unit
    ) {
        val process = createGuestProcess(command)

        val reader = Thread {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line -> progress(line) }
            }
        }

        reader.isDaemon = true
        reader.start()

        val exitCode = process.waitFor()
        reader.join()

        check(exitCode == 0) {
            "La configuración de Debian terminó con código $exitCode."
        }
    }

    private fun download(
        address: String,
        destination: File,
        progress: (String) -> Unit
    ) {
        val connection = URL(address).openConnection()
            as HttpURLConnection

        connection.connectTimeout = 30000
        connection.readTimeout = 60000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "PocketLinux/0.5.0")

        try {
            connection.connect()

            check(connection.responseCode in 200..299) {
                "Error HTTP ${connection.responseCode} al descargar Debian."
            }

            val total = connection.contentLengthLong
            var received = 0L

            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(1024 * 1024)

                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break

                        output.write(buffer, 0, count)
                        received += count

                        if (total > 0) {
                            progress(
                                "Descargando Debian: ${received * 100 / total}%"
                            )
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractTarXz(
        archive: File,
        destination: File
    ) {
        val rootPath = destination.canonicalFile.toPath()
        val buffer = ByteArray(64 * 1024)

        XZCompressorInputStream(
            BufferedInputStream(archive.inputStream())
        ).use { xz ->
            TarArchiveInputStream(xz).use { tar ->
                while (true) {
                    val entry = tar.nextEntry ?: break
                    val output = File(destination, entry.name)

                    val canonical = output.canonicalFile.toPath()

                    require(canonical.startsWith(rootPath)) {
                        "Ruta insegura en Debian: ${entry.name}"
                    }

                    when {
                        entry.isDirectory -> output.mkdirs()

                        entry.isSymbolicLink -> {
                            output.parentFile?.mkdirs()
                            if (output.exists()) output.delete()
                            Os.symlink(entry.linkName, output.absolutePath)
                        }

                        entry.isFile -> {
                            output.parentFile?.mkdirs()

                            FileOutputStream(output).use { stream ->
                                var remaining = entry.size

                                while (remaining > 0) {
                                    val count = tar.read(
                                        buffer,
                                        0,
                                        minOf(
                                            buffer.size.toLong(),
                                            remaining
                                        ).toInt()
                                    )

                                    check(count > 0) {
                                        "Archivo TAR incompleto: ${entry.name}"
                                    }

                                    stream.write(buffer, 0, count)
                                    remaining -= count
                                }
                            }

                            if ((entry.mode and 73) != 0) {
                                output.setExecutable(true, false)
                            }
                        }
                    }
                }
            }
        }
    }
}
