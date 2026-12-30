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
    private val temp = File(base, "tmp")

    companion object {
        private const val RELEASE_API =
            "https://api.github.com/repos/termux/proot-distro/releases/latest"

        private const val USER_AGENT = "PocketLinux/0.6.0"
    }

    fun isInstalled(): Boolean {
        return File(rootfs, "usr/bin/bash").exists() &&
            File(bin, "proot").canExecute() &&
            File(bin, "proot-loader").exists() &&
            File(bin, "box64").canExecute()
    }

    fun install(progress: (String) -> Unit) {
        base.mkdirs()
        bin.mkdirs()
        temp.mkdirs()

        progress("Comprobando runtimes...")
        RuntimeAssets.extract(context)

        check(File(bin, "proot").canExecute()) {
            "PRoot ARM64 no está instalado."
        }

        check(File(bin, "proot-loader").exists()) {
            "No se encontró proot-loader."
        }

        check(File(bin, "box64").canExecute()) {
            "Box64 ARM64 no está instalado."
        }

        if (!File(rootfs, "usr/bin/bash").exists()) {
            val archive = File(base, "debian-rootfs.tar.xz")

            progress("Consultando imagen Debian ARM64...")
            val url = findDebianRootfsUrl()

            progress("Descargando Debian ARM64...")
            download(url, archive, progress)

            progress("Extrayendo sistema Debian...")
            rootfs.mkdirs()
            extractTarXz(archive, rootfs)
            archive.delete()
        }

        configureRootfs()

        progress("Instalando Box64...")
        installBox64()

        progress("Configurando arquitectura x86_64...")
        runGuest(
            listOf(
                "/usr/bin/env",
                "DEBIAN_FRONTEND=noninteractive",
                "/bin/bash",
                "-lc",
                """
                set -e
                dpkg --add-architecture amd64
                apt-get update
                """.trimIndent()
            ),
            progress
        )

        progress("Instalando dependencias ARM64...")
        runGuest(
            listOf(
                "/bin/bash",
                "-lc",
                """
                set -e
                apt-get install -y \
                    ca-certificates \
                    curl \
                    wget \
                    git \
                    dbus \
                    dbus-x11 \
                    xz-utils \
                    unzip \
                    tar \
                    procps \
                    iproute2 \
                    pulseaudio \
                    libvulkan1 \
                    mesa-utils \
                    x11-utils \
                    xauth \
                    xwayland
                """.trimIndent()
            ),
            progress
        )

        progress("Instalando bibliotecas x86_64...")
        runGuest(
            listOf(
                "/bin/bash",
                "-lc",
                """
                set -e
                apt-get install -y \
                    libc6:amd64 \
                    libstdc++6:amd64 \
                    libgcc-s1:amd64 \
                    libvulkan1:amd64 \
                    libgl1:amd64 \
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
                """.trimIndent()
            ),
            progress
        )

        File(base, "installed.version").writeText("0.6.0\n")

        progress("Debian ARM64 y Box64 preparados.")
    }

    fun execute(
        command: List<String>,
        progress: (String) -> Unit
    ): Int {
        check(isInstalled()) {
            "PocketLinux todavía no está instalado."
        }

        return runGuest(command, progress)
    }

    fun installWine(progress: (String) -> Unit) {
        check(isInstalled()) {
            "Primero instala el entorno Linux."
        }

        progress("Instalando Wine x86_64...")
        runGuest(
            listOf(
                "/bin/bash",
                "-lc",
                """
                set -e
                apt-get update
                apt-get install -y wine wine64 wine32
                """.trimIndent()
            ),
            progress
        )
    }

    private fun findDebianRootfsUrl(): String {
        val connection = URL(RELEASE_API).openConnection()
            as HttpURLConnection

        connection.connectTimeout = 20000
        connection.readTimeout = 30000
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.setRequestProperty(
            "Accept",
            "application/vnd.github+json"
        )

        try {
            check(connection.responseCode == 200) {
                "Error consultando Debian: HTTP ${connection.responseCode}"
            }

            val release = connection.inputStream.bufferedReader().use {
                JSONObject(it.readText())
            }

            val assets = release.getJSONArray("assets")

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.getString("name")

                if (
                    name.startsWith("debian-") &&
                    name.contains("aarch64") &&
                    name.endsWith(".tar.xz")
                ) {
                    return asset.getString("browser_download_url")
                }
            }

            throw IllegalStateException(
                "No se encontró un rootfs Debian ARM64 en la publicación."
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun configureRootfs() {
        listOf(
            "dev",
            "proc",
            "sys",
            "tmp",
            "root",
            "run"
        ).forEach {
            File(rootfs, it).mkdirs()
        }

        File(rootfs, "etc/resolv.conf").apply {
            parentFile?.mkdirs()
            writeText(
                "nameserver 1.1.1.1\n" +
                    "nameserver 8.8.8.8\n"
            )
        }

        File(rootfs, "etc/hostname").writeText("pocketlinux\n")

        File(rootfs, "etc/hosts").writeText(
            "127.0.0.1 localhost\n" +
                "127.0.1.1 pocketlinux\n"
        )

        File(rootfs, "etc/apt/sources.list").writeText(
            """
            deb https://deb.debian.org/debian stable main contrib non-free non-free-firmware
            deb https://deb.debian.org/debian stable-updates main contrib non-free non-free-firmware
            deb https://security.debian.org/debian-security stable-security main contrib non-free non-free-firmware
            """.trimIndent() + "\n"
        )
    }

    private fun installBox64() {
        val source = File(bin, "box64")
        val destination = File(rootfs, "usr/local/bin/box64")

        check(source.isFile && source.length() > 0L) {
            "No se encontró el binario Box64."
        }

        destination.parentFile?.mkdirs()
        source.copyTo(destination, overwrite = true)

        check(destination.setExecutable(true, false) || destination.canExecute()) {
            "No se pudo habilitar Box64."
        }
    }

    private fun createProcess(command: List<String>): Process {
        val args = mutableListOf(
            File(bin, "proot").absolutePath,
            "--link2symlink",
            "-0",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "/dev/urandom",
            "-w", "/root"
        )

        args.addAll(command)

        return ProcessBuilder(args)
            .directory(base)
            .redirectErrorStream(true)
            .apply {
                environment()["PROOT_LOADER"] =
                    File(bin, "proot-loader").absolutePath

                environment()["PROOT_TMP_DIR"] = temp.absolutePath

                environment()["LD_LIBRARY_PATH"] =
                    File(bin, "proot-libs").absolutePath
            }
            .start()
    }

    private fun runGuest(
        command: List<String>,
        progress: (String) -> Unit
    ): Int {
        val process = createProcess(command)

        val reader = Thread {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    progress(line)
                }
            }
        }

        reader.isDaemon = true
        reader.start()

        val exitCode = process.waitFor()
        reader.join()

        check(exitCode == 0) {
            "El comando Linux terminó con código $exitCode."
        }

        return exitCode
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
        connection.setRequestProperty("User-Agent", USER_AGENT)

        try {
            check(connection.responseCode in 200..299) {
                "Error HTTP ${connection.responseCode} descargando Debian."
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

                    output.fd.sync()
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
                        "Ruta TAR no válida: ${entry.name}"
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
