package com.pocketlinux

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var runtime: LinuxRuntime
    private lateinit var status: TextView
    private lateinit var library: TextView
    private lateinit var output: TextView
    private lateinit var surface: GameSurface

    private val audio = AudioBridge()
    private val pickLibraryCode = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        runtime = LinuxRuntime(this)
        RuntimeAssets.ensureLayout(this)

        buildInterface()
        refreshStatus()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(13, 17, 23))
        }

        val header = TextView(this).apply {
            text = "POCKETLINUX"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 4, 4, 12)
        }

        root.addView(header)

        surface = GameSurface(this) { message ->
            log(message)
        }

        root.addView(
            surface,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        status = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(190, 205, 220))
            setPadding(4, 10, 4, 8)
        }

        root.addView(status)

        library = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.LTGRAY)
            text = StorageAccess.describe(this@MainActivity)
        }

        root.addView(library)

        output = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.rgb(150, 190, 160))
            setPadding(4, 8, 4, 8)
            text = "PocketLinux iniciado."
        }

        root.addView(output)

        addButtonRow(
            root,
            button("Biblioteca de juegos") { chooseLibrary() },
            button("Vulkan / GPU") { detectVulkan() }
        )

        addButtonRow(
            root,
            button("Estado del runtime") { refreshStatus() },
            button("Terminal Linux") { executeShell() }
        )

        addButtonRow(
            root,
            button("Iniciar audio") {
                val result = audio.start()
                log(
                    if (result) "AudioTrack iniciado"
                    else "Error iniciando AudioTrack"
                )
            },
            button("Detener runtime") {
                runtime.stop()
                audio.stop()
                log("Runtime y audio detenidos")
            }
        )

        addButtonRow(
            root,
            button("Steam") { launchSteam() },
            button("Actualizar estado") { refreshStatus() }
        )

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        setContentView(scroll)
    }

    private fun addButtonRow(
        parent: LinearLayout,
        first: Button,
        second: Button
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val params = LinearLayout.LayoutParams(
            0,
            48,
            1f
        ).apply {
            setMargins(3, 3, 3, 3)
        }

        row.addView(first, params)
        row.addView(second, params)

        parent.addView(row)
    }

    private fun button(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }
    }

    private fun chooseLibrary() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

        startActivityForResult(intent, pickLibraryCode)
    }

    @Deprecated("Activity result compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (
            requestCode == pickLibraryCode &&
            resultCode == RESULT_OK
        ) {
            data?.data?.let { uri ->
                runCatching {
                    StorageAccess.saveTree(this, uri)
                    library.text = StorageAccess.describe(this)
                    log("Biblioteca vinculada mediante SAF")
                }.onFailure {
                    log("Error SAF: ${it.message}")
                }
            }
        }
    }

    private fun refreshStatus() {
        val inventory = runtime.inventory()

        status.text = buildString {
            append(runtime.status())
            append("\n")
            append(inventory.summary())
            append("\n")
            append(NativeBridge.runtimeInfo())
        }
    }

    private fun detectVulkan() {
        Thread {
            val result = NativeBridge.vulkanInfo()

            runOnUiThread {
                log(result)
            }
        }.start()
    }

    private fun executeShell() {
        Thread {
            val result = runtime.startShell(
                "/bin/sh -c 'id; uname -a'"
            )

            runOnUiThread {
                log(
                    result.getOrElse {
                        "Error: ${it.message}"
                    }
                )
                refreshStatus()
            }
        }.start()
    }

    private fun launchSteam() {
        Thread {
            val result = runtime.launchSteam()

            val message = result.fold(
                onSuccess = { process ->
                    "Proceso Steam iniciado. PID: ${process.pid()}"
                },
                onFailure = { error ->
                    "Steam: ${error.message ?: error.javaClass.simpleName}"
                }
            )

            runOnUiThread {
                log(message)
            }
        }.start()
    }

    private fun log(message: String) {
        runOnUiThread {
            output.text = "${output.text}\n$message"
        }
    }

    override fun onDestroy() {
        runtime.stop()
        audio.stop()
        NativeBridge.detachSurface()
        super.onDestroy()
    }
}
