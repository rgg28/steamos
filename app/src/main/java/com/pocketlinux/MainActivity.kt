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

    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runtime = LinuxRuntime(this)
        createScreen()
        refreshStatus()
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(Color.rgb(18, 20, 25))
        }

        val title = TextView(this).apply {
            text = "PocketLinux"
            textSize = 30f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 14, 0, 20)
        }

        progress = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            isIndeterminate = true
            visibility = ProgressBar.GONE
        }

        installButton = Button(this).apply {
            text = "Instalar entorno Linux"
            isAllCaps = false
            setOnClickListener { installEnvironment() }
        }

        val activityTitle = TextView(this).apply {
            text = "Actividad"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 8)
        }

        log = TextView(this).apply {
            text = "PocketLinux iniciado."
            textSize = 12f
            setTextColor(Color.rgb(205, 211, 222))
            setTextIsSelectable(true)
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(27, 30, 37))
        }

        val scroll = ScrollView(this).apply {
            addView(log)
        }

        root.addView(title)
        root.addView(status)
        root.addView(progress)
        root.addView(installButton)
        root.addView(activityTitle)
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

    private fun installEnvironment() {
        setBusy(true)
        appendLog("Iniciando preparación del entorno...")

        executor.execute {
            try {
                runtime.install { message ->
                    runOnUiThread { appendLog(message) }
                }

                runOnUiThread {
                    appendLog("Entorno Linux instalado correctamente.")
                    refreshStatus()
                    setBusy(false)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    appendLog("ERROR: ${error.message ?: error.javaClass.simpleName}")
                    refreshStatus()
                    setBusy(false)
                }
            }
        }
    }

    private fun refreshStatus() {
        val installed = runtime.isInstalled()

        status.text = if (installed) {
            "Debian ARM64 instalado · Box64 preparado"
        } else {
            "Entorno Linux todavía no instalado"
        }

        installButton.isEnabled = !installed
        installButton.text = if (installed) {
            "Entorno instalado"
        } else {
            "Instalar entorno Linux"
        }
    }

    private fun setBusy(busy: Boolean) {
        progress.visibility = if (busy) ProgressBar.VISIBLE else ProgressBar.GONE
        installButton.isEnabled = !busy && !runtime.isInstalled()
    }

    private fun appendLog(message: String) {
        log.append("\n$message")
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
