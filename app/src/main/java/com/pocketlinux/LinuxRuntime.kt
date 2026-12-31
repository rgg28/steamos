package com.pocketlinux

import android.content.Context
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class LinuxRuntime(context: Context) {

    private val base = RuntimeAssets.root(context)
    private val rootfs = RuntimeAssets.rootfs(context)
    private val bin = RuntimeAssets.bin(context)

    private val busy = AtomicBoolean(false)

    @Volatile
    private var process: Process? = null

    init {
        RuntimeAssets.ensureLayout(context)
    }

    fun isInstalled(): Boolean {
        return File(rootfs, "usr").isDirectory &&
            File(rootfs, "bin").exists()
    }

    fun status(): String {
        return if (isInstalled()) {
            "Debian ARM64 detectado"
        } else {
            "Debian no instalado"
        }
    }

    fun inventory(): RuntimeInventory {
        return RuntimeAssets.inspectFromPaths(base, rootfs, bin)
    }

    private fun proot(): File {
        val executable = File(bin, "proot")

        check(executable.isFile && executable.canExecute()) {
            "PRoot Android ARM64 no está instalado en ${executable.absolutePath}"
        }

        return executable
    }

    private fun rootfsCommand(
        command: String,
        args: List<String> = emptyList()
    ): List<String> {
        return listOf(
            proot().absolutePath,
            "--kill-on-exit",
            "-0",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-w", "/root",
            command
        ) + args
    }

    private fun environment(): Map<String, String> {
        return mapOf(
            "HOME" to "/root",
            "USER" to "root",
            "TERM" to "xterm-256color",
            "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "TMPDIR" to File(base, "tmp").absolutePath
        )
    }

    fun startShell(command: String = "/bin/sh"): Result<String> {
        return runCatching {
            check(busy.compareAndSet(false, true)) {
                "Ya hay un proceso ejecutándose"
            }

            check(isInstalled()) {
                "No existe un rootfs Debian válido"
            }

            val processBuilder = ProcessBuilder(
                rootfsCommand(command)
            )

            processBuilder.directory(base)
            processBuilder.redirectErrorStream(true)
            processBuilder.environment().putAll(environment())

            process = processBuilder.start()

            val output = process!!.inputStream
                .bufferedReader()
                .use { it.readText() }

            val exit = process!!.waitFor()

            check(exit == 0) {
                "El proceso terminó con código $exit:\n$output"
            }

            output
        }.also {
            busy.set(false)
            process = null
        }
    }

    fun launchX86(
        executable: String,
        arguments: List<String> = emptyList()
    ): Result<Process> {
        return runCatching {
            check(isInstalled()) {
                "Debian no está instalado"
            }

            val box64 = File(
                rootfs,
                "usr/local/bin/box64"
            )

            check(box64.exists()) {
                "Box64 no está instalado en Debian"
            }

            val target = File(
                rootfs,
                executable.removePrefix("/")
            )

            check(target.exists()) {
                "No existe el ejecutable: $executable"
            }

            val builder = ProcessBuilder(
                rootfsCommand(
                    "/usr/local/bin/box64",
                    listOf(executable) + arguments
                )
            )

            builder.directory(base)
            builder.redirectErrorStream(true)
            builder.environment().putAll(environment())

            builder.start()
        }
    }

    fun launchSteam(): Result<Process> {
        return runCatching {
            val steam = when {
                File(rootfs, "usr/bin/steam").exists() ->
                    "/usr/bin/steam"

                File(
                    rootfs,
                    "home/pocket/.steam/steam/steam.sh"
                ).exists() ->
                    "/home/pocket/.steam/steam/steam.sh"

                else -> error(
                    "Steam no está instalado dentro de Debian"
                )
            }

            val box64 = File(
                rootfs,
                "usr/local/bin/box64"
            )

            check(box64.exists()) {
                "Falta Box64"
            }

            val builder = ProcessBuilder(
                rootfsCommand(
                    "/usr/local/bin/box64",
                    listOf(steam)
                )
            )

            builder.directory(base)
            builder.redirectErrorStream(true)
            builder.environment().putAll(environment())

            builder.start()
        }
    }

    fun stop() {
        process?.destroy()
        process = null
        busy.set(false)
    }
}
