package com.pocketlinux

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.provider.OpenableColumns

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("pocketlinux", MODE_PRIVATE)
    }

    private val games = linkedMapOf<String, String>()

    private lateinit var library: GridLayout
    private lateinit var countLabel: TextView
    private lateinit var emptyState: TextView

    private val pickExeRequest = 4102

    private val bg = Color.rgb(13, 16, 23)
    private val panel = Color.rgb(25, 30, 41)
    private val muted = Color.rgb(151, 163, 183)
    private val white = Color.rgb(245, 247, 250)
    private val accent = Color.rgb(25, 190, 112)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        hideSystemUI()
        loadGames()
        renderHome()
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun loadGames() {
        games.clear()

        prefs.all.forEach { (key, value) ->
            if (value is String) {
                games[key] = value
            }
        }
    }

    private fun renderHome() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(26), dp(18), dp(26), dp(18))
        }

        // HEADER

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brand = TextView(this).apply {
            text = "POCKETLINUX"
            textSize = 22f
            typeface = Typeface.create(
                "sans-serif-black",
                Typeface.BOLD
            )
            setTextColor(white)
            letterSpacing = 0.08f
        }

        top.addView(
            brand,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        top.addView(
            chip("ARM64  •  ANDROID", accent)
        )

        root.addView(top)

        // NAVIGATION

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(15), 0, dp(15))
        }

        nav.addView(navItem("HOME", true))
        nav.addView(navItem("LIBRARY", false))
        nav.addView(navItem("SETTINGS", false))

        root.addView(nav)

        // HERO

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(
                Color.rgb(28, 43, 48),
                22
            )
            setPadding(
                dp(24),
                dp(20),
                dp(24),
                dp(20)
            )
        }

        val heroText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        heroText.addView(
            text(
                "YOUR GAMES. YOUR DEVICE.",
                12f,
                accent,
                true
            )
        )

        heroText.addView(
            text(
                "One library.\nYour whole collection.",
                27f,
                white,
                true
            ).apply {
                setPadding(0, dp(7), 0, dp(5))
            }
        )

        heroText.addView(
            text(
                "Add Windows games and keep them in their original phone storage location.",
                13f,
                muted,
                false
            )
        )

        hero.addView(
            heroText,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val addHero = actionButton("+ ADD GAME", accent)

        addHero.setOnClickListener {
            chooseExecutable()
        }

        hero.addView(addHero)

        root.addView(
            hero,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(18)
            }
        )

        // LIBRARY TITLE

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        section.addView(
            text("YOUR LIBRARY", 17f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        countLabel = text("0 GAMES", 11f, muted, true)

        section.addView(countLabel)
        root.addView(section)

        // EMPTY STATE

        emptyState = text(
            "YOUR LIBRARY IS WAITING\n\n" +
            "Add a .exe file to create your first game tile.\n\n" +
            "Your game remains in its original location.",
            14f,
            muted,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(
                dp(24),
                dp(32),
                dp(24),
                dp(32)
            )
            background = rounded(panel, 18)
        }

        // GAME GRID

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(12))
        }

        library = GridLayout(this).apply {
            columnCount = 2
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }

        content.addView(
            emptyState,
            LinearLayout.LayoutParams(-1, -2)
        )

        content.addView(
            library,
            LinearLayout.LayoutParams(-1, -2)
        )

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        // FOOTER

        root.addView(
            text(
                "LIBRARY MODE  •  WINDOWS RUNTIME NOT INSTALLED",
                10f,
                muted,
                true
            ).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, 0)
            }
        )

        setContentView(root)

        refreshLibrary()
    }

    private fun refreshLibrary() {

        if (!::library.isInitialized) return

        library.removeAllViews()

        countLabel.text = "${games.size} GAMES"

        emptyState.visibility =
            if (games.isEmpty()) View.VISIBLE else View.GONE

        library.visibility =
            if (games.isEmpty()) View.GONE else View.VISIBLE

        val colors = listOf(
            Color.rgb(34, 74, 87),
            Color.rgb(60, 48, 91),
            Color.rgb(40, 78, 59),
            Color.rgb(85, 54, 44)
        )

        games.toList().forEachIndexed { index, entry ->

            val key = entry.first
            val name = entry.second

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(panel, 16)
                setPadding(
                    dp(12),
                    dp(12),
                    dp(12),
                    dp(12)
                )
                isFocusable = true
                isClickable = true

                setOnClickListener {
                    showGameDetails(key, name)
                }
            }

            val artwork = FrameLayout(this).apply {
                background = rounded(
                    colors[index % colors.size],
                    12
                )
            }

            val artTitle = text(
                name.take(2).uppercase(),
                30f,
                white,
                true
            ).apply {
                gravity = Gravity.CENTER
            }

            artwork.addView(
                artTitle,
                FrameLayout.LayoutParams(-1, -1)
            )

            card.addView(
                artwork,
                LinearLayout.LayoutParams(-1, dp(104))
            )

            card.addView(
                text(name, 15f, white, true).apply {
                    maxLines = 1
                    ellipsize =
                        android.text.TextUtils.TruncateAt.END
                    setPadding(2, dp(10), 2, dp(3))
                }
            )

            card.addView(
                text(
                    "WINDOWS EXECUTABLE",
                    9f,
                    muted,
                    true
                )
            )

            val details = actionButton(
                "VIEW DETAILS",
                Color.rgb(48, 59, 76)
            )

            details.setOnClickListener {
                showGameDetails(key, name)
            }

            card.addView(
                details,
                LinearLayout.LayoutParams(-1, dp(38)).apply {
                    topMargin = dp(10)
                }
            )

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = -2
                columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED,
                    1f
                )
                setMargins(
                    dp(5),
                    dp(5),
                    dp(5),
                    dp(5)
                )
            }

            library.addView(card, params)
        }
    }

    private fun showGameDetails(
        key: String,
        name: String
    ) {

        val message =
            "Game: $name\n\n" +
            "Document reference:\n$key\n\n" +
            "The game is registered in your library.\n\n" +
            "The Windows compatibility runtime is not yet integrated."

        AlertDialog.Builder(this)
            .setTitle(name)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNeutralButton("REMOVE") { _, _ ->
                removeGame(key)
            }
            .setNegativeButton("ADD ANOTHER") { _, _ ->
                chooseExecutable()
            }
            .show()
    }

    private fun removeGame(key: String) {

        games.remove(key)

        prefs.edit()
            .remove(key)
            .apply()

        refreshLibrary()

        Toast.makeText(
            this,
            "Removed from library",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun chooseExecutable() {

        val intent = Intent(
            Intent.ACTION_OPEN_DOCUMENT
        ).apply {

            addCategory(Intent.CATEGORY_OPENABLE)

            type = "*/*"

            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

        try {
            startActivityForResult(
                intent,
                pickExeRequest
            )
        } catch (_: Exception) {

            Toast.makeText(
                this,
                "Unable to open Android file picker",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Deprecated("Legacy Android result API")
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

        if (
            requestCode != pickExeRequest ||
            resultCode != RESULT_OK
        ) return

        val uri = data?.data ?: return

        val fileName =
            queryDisplayName(uri)
                ?: uri.lastPathSegment
                ?: "Windows game.exe"

        if (!fileName.endsWith(".exe", true)) {

            Toast.makeText(
                this,
                "Choose a .exe file",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        try {

            val flags = data.flags and
                Intent.FLAG_GRANT_READ_URI_PERMISSION

            contentResolver.takePersistableUriPermission(
                uri,
                flags
            )

        } catch (_: Exception) {
            // Provider may not support persistent permissions.
        }

        val key = uri.toString()

        val gameName = fileName
            .substringBeforeLast(".")

        games[key] = gameName

        prefs.edit()
            .putString(key, gameName)
            .apply()

        refreshLibrary()

        Toast.makeText(
            this,
            "Added: $gameName",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun queryDisplayName(uri: Uri): String? {

        return try {

            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->

                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else {
                    null
                }
            }

        } catch (_: Exception) {
            null
        }
    }

    private fun navItem(
        label: String,
        selected: Boolean
    ): TextView {

        return text(
            label,
            12f,
            if (selected) accent else muted,
            true
        ).apply {
            setPadding(0, 0, dp(24), 0)
        }
    }

    private fun chip(
        label: String,
        color: Int
    ): TextView {

        return text(
            label,
            10f,
            color,
            true
        ).apply {
            background = rounded(
                Color.rgb(29, 43, 40),
                30
            )
            setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
            )
        }
    }

    private fun actionButton(
        label: String,
        color: Int
    ): Button {

        return Button(this).apply {

            text = label
            textSize = 11f
            isAllCaps = false

            typeface = Typeface.DEFAULT_BOLD

            setTextColor(
                if (color == accent) Color.BLACK else white
            )

            background = rounded(color, 10)

            stateListAnimator = null

            minHeight = dp(38)
            minimumHeight = dp(38)

            setPadding(
                dp(14),
                0,
                dp(14),
                0
            )
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {

        return TextView(this).apply {

            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )
            }
        }
    }

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (
            value * resources.displayMetrics.density
        ).toInt()
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?
    ): Boolean {

        if (keyCode == KeyEvent.KEYCODE_BUTTON_START) {
            chooseExecutable()
            return true
        }

        return super.onKeyDown(keyCode, event)
    }
}
