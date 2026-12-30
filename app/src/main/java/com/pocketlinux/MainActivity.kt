package com.pocketlinux

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var pathLabel: TextView
    private lateinit var list: LinearLayout
    private lateinit var gamesList: LinearLayout
    private var currentDir: File = Environment.getExternalStorageDirectory()
    private val prefs by lazy { getSharedPreferences("pocketlinux", MODE_PRIVATE) }
    private val entries = linkedMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadEntries()
        render()
        if (!Environment.isExternalStorageManager()) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) refresh()
    }

    private fun loadEntries() {
        prefs.all.forEach { (k, v) -> if (v is String) entries[k] = v }
    }

    private fun render() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 16)
            setBackgroundColor(0xFF10131A.toInt())
        }

        val heading = TextView(this).apply {
            text = "POCKETLINUX  •  ARM64"
            textSize = 21f
            setTextColor(0xFFFFFFFF.toInt())
        }
        root.addView(heading)

        val sub = TextView(this).apply {
            text = "Game library • Local storage • No QEMU"
            textSize = 13f
            setTextColor(0xFF9BA7B8.toInt())
            setPadding(0, 4, 0, 16)
        }
        root.addView(sub)

        val permission = Button(this).apply {
            text = "Grant storage access"
            setOnClickListener {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            }
        }
        root.addView(permission)

        val browserTitle = TextView(this).apply {
            text = "PHONE STORAGE — SELECT A .EXE"
            setTextColor(0xFF72D5A5.toInt())
            textSize = 13f
            setPadding(0, 16, 0, 6)
        }
        root.addView(browserTitle)

        pathLabel = TextView(this).apply {
            setTextColor(0xFFCDD6E3.toInt())
            textSize = 12f
            setPadding(0, 4, 0, 10)
        }
        root.addView(pathLabel)

        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        nav.addView(Button(this).apply {
            text = "UP"
            setOnClickListener {
                currentDir.parentFile?.let { currentDir = it }
                refresh()
            }
        })
        nav.addView(Button(this).apply {
            text = "INTERNAL STORAGE"
            setOnClickListener {
                currentDir = Environment.getExternalStorageDirectory()
                refresh()
            }
        })
        root.addView(nav)

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 6, 0, 6)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val savedTitle = TextView(this).apply {
            text = "STEAM SHORTCUTS — PENDING"
            setTextColor(0xFF72D5A5.toInt())
            textSize = 13f
            setPadding(0, 12, 0, 6)
        }
        root.addView(savedTitle)

        val savedScroll = ScrollView(this)
        gamesList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        savedScroll.addView(gamesList)
        root.addView(savedScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.65f
        ))

        setContentView(root)
        refresh()
    }

    private fun refresh() {
        if (!::list.isInitialized) return
        pathLabel.text = currentDir.absolutePath
        list.removeAllViews()

        if (!Environment.isExternalStorageManager()) {
            addRow(list, "Storage permission is not granted", null)
            refreshSaved()
            return
        }

        val children = currentDir.listFiles()
            ?.filter { it.isDirectory || (it.isFile && it.extension.equals("exe", true)) }
            ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            .orEmpty()

        if (children.isEmpty()) addRow(list, "No folders or .exe files here", null)

        children.forEach { file ->
            val label = if (file.isDirectory) "📁  ${file.name}" else "▣  ${file.name}"
            addRow(list, label) {
                if (file.isDirectory) {
                    currentDir = file
                    refresh()
                } else {
                    addGame(file)
                }
            }
        }
        refreshSaved()
    }

    private fun addRow(parent: LinearLayout, label: String, action: (() -> Unit)?) {
        val button = Button(this).apply {
            text = label
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            isAllCaps = false
            setOnClickListener {
                action?.invoke() ?: Toast.makeText(
                    this@MainActivity, label, Toast.LENGTH_SHORT
                ).show()
            }
        }
        parent.addView(button, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun addGame(file: File) {
        val path = file.absolutePath
        entries[path] = file.nameWithoutExtension
        prefs.edit().putString(path, file.nameWithoutExtension).apply()
        Toast.makeText(this, "Added: ${file.name}", Toast.LENGTH_LONG).show()
        refreshSaved()
    }

    private fun refreshSaved() {
        if (!::gamesList.isInitialized) return
        gamesList.removeAllViews()
        if (entries.isEmpty()) {
            addRow(gamesList, "No executables added yet", null)
            return
        }
        entries.toList().forEach { (path, name) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val label = TextView(this).apply {
                text = "$name\n$path"
                textSize = 11f
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(8, 8, 8, 8)
            }
            row.addView(label, LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Button(this).apply {
                text = "REMOVE"
                setOnClickListener {
                    entries.remove(path)
                    prefs.edit().remove(path).apply()
                    refreshSaved()
                }
            })
            gamesList.addView(row)
        }
    }
}
