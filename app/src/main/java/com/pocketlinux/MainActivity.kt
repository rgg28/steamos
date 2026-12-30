package com.pocketlinux

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var runtime: LinuxRuntime
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var progress: ProgressBar

    private lateinit var installButton: Button
    private lateinit var wineButton: Button
    private lateinit var terminalButton: Button
    private lateinit var vulkanButton: Button

    private val executor = Executors.newSingleThreadExecutor()

    private external fun nativeVulkanInfo(): String
    private external fun nativeRuntimeInfo(): String

    companion object {
        init {
            System.loadLibrary("pocketlinux")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        runtime = LinuxRuntime(this)

        createScreen()
        refreshStatus()

        appendLog(nativeRuntimeInfo())
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(17, 19, 24))
        }

        val title = TextView(this).apply {
            text = "PocketLinux"
            textSize = 30f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 12, 0, 20)
        }

        progress = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            isIndeterminate = true
            visibility = ProgressBar.GONE
        }

        installButton = createButton("Instalar entorno Linux") {
            installEnvironment()
        }

        wineButton = createButton("Instalar Wine") {
            installWine()
        }

        terminalButton = createButton("Abrir terminal Linux") {
            openTerminal()
        }

        vulkanButton = createButton("Detectar GPU Vulkan") {
            detectVulkan()
        }

        val logTitle = TextView(this).apply {
            text = "Registro"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 20, 0, 8)
        }

        log = TextView(this).apply {
            text = "PocketLinux iniciado."
            textSize = 12f
            setTextColor(Color.rgb(210, 215, 225))
            setTextIsSelectable(true)
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(29, 32, 39))
        }

        val scroll = ScrollView(this).apply {
            addView(log)
        }

        root.addView(title)
        root.addView(status)
        root.addView(progress)
        root.addView(installButton)
        root.addView(wineButton)
        root.addView(terminalButton)
        root.addView(vulkanButton)
        root.addView(logTitle)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun createButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }
    }

    private fun installEnvironment() {
        runBackground("Instalando PocketLinux...") {
            runtime.install { message ->
                appendLogMain(message)
            }

            appendLogMain("Instalación del entorno completada.")
        }
    }

    private fun installWine() {
        runBackground("Instalando Wine...") {
            runtime.installWine { message ->
                appendLogMain(message)
            }

            appendLogMain("Wine instalado.")
        }
    }

    private fun openTerminal() {
        runBackground("Iniciando terminal Linux...") {
            runtime.execute(
                listOf(
                    "/bin/bash",
                    "-lc",
                    "uname -a; echo; cat /etc/os-release; echo; /usr/bin/box64 --version || true"
                )
            ) { message ->
                appendLogMain(message)
            }
        }
    }

    private fun detectVulkan() {
        appendLog(nativeVulkanInfo())
    }

    private fun runBackground(
        message: String,
        task: () -> Unit
    ) {
        setBusy(true)
        appendLog(message)

        executor.execute {
            try {
                task()

                runOnUiThread {
                    refreshStatus()
                    setBusy(false)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    appendLog(
                        "ERROR: ${error.message ?: error.javaClass.simpleName}"
                    )
                    refreshStatus()
                    setBusy(false)
                }
            }
        }
    }

    private fun refreshStatus() {
        val installed = runtime.isInstalled()

        status.text = if (installed) {
            "Debian ARM64 · Box64 · Entorno instalado"
        } else {
            "Entorno Linux no instalado"
        }

        installButton.isEnabled = !installed
        wineButton.isEnabled = installed
        terminalButton.isEnabled = installed

        installButton.text = if (installed) {
            "Entorno instalado"
        } else {
            "Instalar entorno Linux"
        }
    }

    private fun setBusy(busy: Boolean) {
        progress.visibility =
            if (busy) ProgressBar.VISIBLE else ProgressBar.GONE

        installButton.isEnabled =
            !busy && !runtime.isInstalled()

        wineButton.isEnabled =
            !busy && runtime.isInstalled()

        terminalButton.isEnabled =
            !busy && runtime.isInstalled()

        vulkanButton.isEnabled = !busy
    }

    private fun appendLog(message: String) {
        log.append("\n$message")
    }

    private fun appendLogMain(message: String) {
        runOnUiThread {
            appendLog(message)
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
