package com.pocketlinux

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

import androidx.documentfile.provider.DocumentFile

import java.io.File

class MainActivity : Activity() {

    companion object {
        private const val REQUEST_STORAGE = 2001

        private const val PREFS = "pocketlinux_runtime"
        private const val KEY_STORAGE_URI = "storage_uri"

        private val BG = Color.rgb(12, 15, 22)
        private val PANEL = Color.rgb(25, 31, 43)
        private val ACCENT = Color.rgb(65, 145, 255)
        private val WHITE = Color.rgb(240, 243, 250)
        private val MUTED = Color.rgb(155, 166, 185)
        private val GREEN = Color.rgb(70, 195, 130)
        private val RED = Color.rgb(225, 85, 90)
        private val YELLOW = Color.rgb(240, 180, 65)
    }

    private lateinit var content: LinearLayout

    private var vulkanLibraryLoaded = false

    private external fun nativeVulkanInfo(): String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        hideSystemBars()

        vulkanLibraryLoaded = try {
            System.loadLibrary("pocketlinux")
            true
        } catch (e: Throwable) {
            false
        }

        buildInterface()
        refreshDiagnostics()
    }

    private fun hideSystemBars() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            setPadding(dp(22), dp(15), dp(22), dp(12))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "POCKET"
            textSize = 25f
            setTextColor(WHITE)
            typeface = Typeface.create(
                "sans-serif-black",
                Typeface.BOLD
            )
        }

        val titleAccent = TextView(this).apply {
            text = "LINUX"
            textSize = 25f
            setTextColor(ACCENT)
            typeface = Typeface.create(
                "sans-serif-black",
                Typeface.BOLD
            )
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(title)
            addView(titleAccent)
        }

        header.addView(
            brand,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        header.addView(
            label("RUNTIME LAB 0.4.0", 11f, MUTED, true)
        )

        root.addView(header)

        root.addView(
            label(
                "ANDROID ARM64 ENVIRONMENT",
                10f,
                MUTED,
                true
            ).apply {
                setPadding(0, dp(4), 0, dp(12))
            }
        )

        val separator = View(this).apply {
            setBackgroundColor(Color.rgb(48, 56, 72))
        }

        root.addView(
            separator,
            LinearLayout.LayoutParams(
                -1,
                dp(1)
            )
        )

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(15), 0, dp(12))
        }

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                -1,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun refreshDiagnostics() {
        content.removeAllViews()

        addSection("DEVICE")

        val deviceCard = card()

        deviceCard.addView(
            label(
                "Android device",
                17f,
                WHITE,
                true
            )
        )

        deviceCard.addView(
            label(
                "${Build.MANUFACTURER} ${Build.MODEL}",
                14f,
                MUTED
            ).withTop(7)
        )

        deviceCard.addView(
            label(
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                13f,
                MUTED
            ).withTop(5)
        )

        deviceCard.addView(
            label(
                "Hardware: ${Build.HARDWARE}",
                13f,
                MUTED
            ).withTop(5)
        )

        deviceCard.addView(
            label(
                "Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString()}",
                13f,
                MUTED
            ).withTop(5)
        )

        content.addView(deviceCard)

        addSection("VULKAN GRAPHICS")

        val vulkanCard = card()

        vulkanCard.addView(
            label(
                "Native Vulkan probe",
                17f,
                WHITE,
                true
            )
        )

        if (!vulkanLibraryLoaded) {
            vulkanCard.addView(
                label(
                    "Native library could not be loaded.",
                    13f,
                    RED
                ).withTop(10)
            )

            vulkanCard.addView(
                label(
                    "Check the ARM64 NDK build and APK libraries.",
                    12f,
                    MUTED
                ).withTop(5)
            )
        } else {
            val result = try {
                nativeVulkanInfo()
            } catch (e: Throwable) {
                "Vulkan query failed: ${e.message}"
            }

            vulkanCard.addView(
                label(
                    result,
                    12f,
                    if (result.contains("Physical devices: 0")) {
                        YELLOW
                    } else if (result.contains("Vulkan instance: OK")) {
                        GREEN
                    } else {
                        RED
                    }
                ).withTop(10)
            )
        }

        content.addView(vulkanCard)

        addSection("STORAGE ACCESS")

        val storageCard = card()

        storageCard.addView(
            label(
                "Shared storage folder",
                17f,
                WHITE,
                true
            )
        )

        val savedUri = getSavedStorageUri()

        storageCard.addView(
            label(
                if (savedUri == null) {
                    "No folder selected."
                } else {
                    "A folder selection is saved."
                },
                13f,
                MUTED
            ).withTop(8)
        )

        storageCard.addView(
            actionButton("SELECT GAME STORAGE FOLDER") {
                openStoragePicker()
            }.withTop(14)
        )

        storageCard.addView(
            actionButton("TEST STORAGE ACCESS") {
                testSharedStorage()
            }.withTop(8)
        )

        content.addView(storageCard)

        addSection("PRIVATE STORAGE")

        val privateCard = card()

        privateCard.addView(
            label(
                "Application storage test",
                17f,
                WHITE,
                true
            )
        )

        privateCard.addView(
            label(
                "Creates and deletes a temporary file in PocketLinux private storage.",
                13f,
                MUTED
            ).withTop(8)
        )

        privateCard.addView(
            actionButton("TEST PRIVATE STORAGE") {
                testPrivateStorage()
            }.withTop(12)
        )

        content.addView(privateCard)

        addSection("RUNTIME STATUS")

        val runtimeCard = card()

        runtimeCard.addView(
            label(
                "Compatibility runtime not installed",
                17f,
                YELLOW,
                true
            )
        )

        runtimeCard.addView(
            label(
                "Steam ARM64, Linux userspace, FEX, Box64, Wine/Proton, DXVK and VKD3D-Proton are not installed by this build.",
                13f,
                MUTED
            ).withTop(8)
        )

        runtimeCard.addView(
            label(
                "No QEMU. No game duplication. No fake launcher.",
                12f,
                GREEN,
                true
            ).withTop(10)
        )

        content.addView(runtimeCard)

        content.addView(
            actionButton("REFRESH DIAGNOSTICS") {
                refreshDiagnostics()
            }.withTop(15)
        )
    }

    private fun openStoragePicker() {
        val intent = Intent(
            Intent.ACTION_OPEN_DOCUMENT_TREE
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }

        try {
            @Suppress("DEPRECATION")
            startActivityForResult(
                intent,
                REQUEST_STORAGE
            )
        } catch (e: Exception) {
            toast("Unable to open Android folder picker.")
        }
    }

    @Deprecated("Uses Android folder picker result")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode != REQUEST_STORAGE ||
            resultCode != RESULT_OK
        ) {
            return
        }

        val uri: Uri = data?.data ?: return

        try {
            val flags = data.flags and (
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )

            contentResolver.takePersistableUriPermission(
                uri,
                flags
            )

            getSharedPreferences(
                PREFS,
                MODE_PRIVATE
            ).edit()
                .putString(KEY_STORAGE_URI, uri.toString())
                .apply()

            toast("Storage folder saved.")
            refreshDiagnostics()

        } catch (e: Exception) {
            toast("Could not persist folder permission: ${e.message}")
        }
    }

    private fun getSavedStorageUri(): Uri? {
        val value = getSharedPreferences(
            PREFS,
            MODE_PRIVATE
        ).getString(KEY_STORAGE_URI, null)

        return try {
            value?.let { Uri.parse(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun testSharedStorage() {
        val uri = getSavedStorageUri()

        if (uri == null) {
            toast("Select a storage folder first.")
            return
        }

        try {
            val folder = DocumentFile.fromTreeUri(
                this,
                uri
            )

            if (folder == null || !folder.isDirectory || !folder.canWrite()) {
                toast("Folder is not writable.")
                return
            }

            val probe = folder.createFile(
                "application/octet-stream",
                "pocketlinux-storage-probe.tmp"
            )

            if (probe == null) {
                toast("Could not create test file.")
                return
            }

            val output = contentResolver.openOutputStream(
                probe.uri,
                "w"
            )

            if (output == null) {
                probe.delete()
                toast("Could not open test file.")
                return
            }

            output.use {
                it.write(
                    "PocketLinux storage test".toByteArray()
                )
                it.flush()
            }

            val deleted = probe.delete()

            if (deleted) {
                toast("Shared storage: READ/WRITE/DELETE OK")
            } else {
                toast("File written, but deletion failed.")
            }

        } catch (e: Exception) {
            toast("Storage test failed: ${e.message}")
        }
    }

    private fun testPrivateStorage() {
        try {
            val probe = File(
                filesDir,
                "pocketlinux-private-probe.tmp"
            )

            probe.writeText("PocketLinux private storage test")

            val readable = probe.readText().isNotEmpty()
            val deleted = probe.delete()

            if (readable && deleted) {
                toast("Private storage: READ/WRITE/DELETE OK")
            } else {
                toast("Private storage test incomplete.")
            }

        } catch (e: Exception) {
            toast("Private storage error: ${e.message}")
        }
    }

    private fun addSection(title: String) {
        content.addView(
            label(
                title,
                11f,
                ACCENT,
                true
            ).withTop(17).withBottom(8)
        )
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
            )
            setBackgroundColor(PANEL)
        }
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun actionButton(
        value: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 11f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(ACCENT)
            stateListAnimator = null
            setOnClickListener { action() }
        }
    }

    private fun View.withTop(value: Int): View {
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.topMargin = dp(value)
        layoutParams = params
        return this
    }

    private fun View.withBottom(value: Int): View {
        val params = layoutParams as? LinearLayout.LayoutParams
            ?: LinearLayout.LayoutParams(-1, -2)

        params.bottomMargin = dp(value)
        layoutParams = params
        return this
    }

    private fun dp(value: Int): Int {
        return (
            value * resources.displayMetrics.density
        ).toInt()
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
