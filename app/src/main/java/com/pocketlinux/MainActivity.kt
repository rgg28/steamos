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
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private data class Game(
        val name: String,
        val uri: String
    )

    private val prefs by lazy {
        getSharedPreferences("pocketlinux_library", MODE_PRIVATE)
    }

    private val games = mutableListOf<Game>()

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var homeButton: Button
    private lateinit var libraryButton: Button
    private lateinit var settingsButton: Button

    private var currentScreen = "HOME"

    private val bg = Color.rgb(13, 16, 23)
    private val panel = Color.rgb(24, 29, 40)
    private val panelLight = Color.rgb(33, 40, 54)
    private val accent = Color.rgb(75, 145, 255)
    private val white = Color.rgb(240, 243, 250)
    private val muted = Color.rgb(151, 161, 180)
    private val green = Color.rgb(75, 200, 140)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        loadGames()
        buildInterface()
    }

    private fun hideSystemBars() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22), dp(14), dp(22), dp(10))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logo = TextView(this).apply {
            text = "POCKET"
            textSize = 23f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }

        val logoAccent = TextView(this).apply {
            text = "LINUX"
            textSize = 23f
            setTextColor(accent)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }

        val logoGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(logo)
            addView(logoAccent)
        }

        val subtitle = TextView(this).apply {
            text = "ANDROID GAMING ENVIRONMENT"
            textSize = 9f
            setTextColor(muted)
            letterSpacing = 0.12f
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(logoGroup)
            addView(subtitle)
        }

        header.addView(
            brand,
            LinearLayout.LayoutParams(0, dp(55), 1f)
        )

        val version = TextView(this).apply {
            text = "ARM64  •  0.3.0"
            textSize = 11f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = rounded(panelLight, 9)
        }

        header.addView(version)
        root.addView(header)

        val divider = View(this).apply {
            setBackgroundColor(Color.rgb(43, 50, 65))
        }

        root.addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(10)
            }
        )

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        homeButton = navButton("HOME")
        libraryButton = navButton("LIBRARY")
        settingsButton = navButton("SETTINGS")

        homeButton.setOnClickListener {
            showScreen("HOME")
        }

        libraryButton.setOnClickListener {
            showScreen("LIBRARY")
        }

        settingsButton.setOnClickListener {
            showScreen("SETTINGS")
        }

        navigation.addView(
            homeButton,
            LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(6)
            }
        )

        navigation.addView(
            libraryButton,
            LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(6)
            }
        )

        navigation.addView(
            settingsButton,
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        root.addView(navigation)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(0, dp(12), 0, dp(10))
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
        showScreen(currentScreen)
    }

    private fun showScreen(screen: String) {
        currentScreen = screen
        content.removeAllViews()

        updateNavigation()

        when (screen) {
            "HOME" -> showHome()
            "LIBRARY" -> showLibrary()
            "SETTINGS" -> showSettings()
        }
    }

    private fun updateNavigation() {
        setNavState(homeButton, currentScreen == "HOME")
        setNavState(libraryButton, currentScreen == "LIBRARY")
        setNavState(settingsButton, currentScreen == "SETTINGS")
    }

    private fun setNavState(button: Button, selected: Boolean) {
        button.background = rounded(
            if (selected) accent else panel,
            10
        )
        button.setTextColor(if (selected) Color.WHITE else muted)
    }

    private fun navButton(label: String): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setPadding(dp(8), 0, dp(8), 0)
            stateListAnimator = null
        }
    }

    private fun showHome() {
        addLabel("WELCOME BACK", 11f, accent, true, 0, 5)

        addLabel(
            "Your games.\nYour device.",
            32f,
            white,
            true,
            0,
            12
        )

        addLabel(
            "Your portable gaming library.",
            15f,
            muted,
            false,
            0,
            20
        )

        val hero = panelCard()

        hero.addView(
            makeLabel(
                "GAME LIBRARY",
                12f,
                accent,
                true
            )
        )

        hero.addView(
            makeLabel(
                "${games.size} GAMES ADDED",
                25f,
                white,
                true
            ).apply {
                setPadding(0, dp(8), 0, dp(4))
            }
        )

        hero.addView(
            makeLabel(
                "Manage your Windows game collection.",
                13f,
                muted
            )
        )

        hero.addView(
            actionButton("OPEN LIBRARY") {
                showScreen("LIBRARY")
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply {
                topMargin = dp(18)
            }
        )

        content.addView(hero)

        val addPanel = panelCard()

        addPanel.addView(
            makeLabel(
                "ADD A GAME",
                17f,
                white,
                true
            )
        )

        addPanel.addView(
            makeLabel(
                "Select a Windows .exe file from your phone storage.",
                13f,
                muted
            ).apply {
                setPadding(0, dp(8), 0, dp(14))
            }
        )

        addPanel.addView(
            actionButton("+  ADD GAME") {
                openGamePicker()
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        content.addView(
            addPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        )

        if (games.isNotEmpty()) {
            addLabel("RECENTLY ADDED", 12f, muted, true, 0, 10)

            games.take(3).forEach { game ->
                addGameCard(game)
            }
        }
    }

    private fun showLibrary() {
        addLabel("YOUR COLLECTION", 11f, accent, true, 0, 6)

        addLabel(
            "Game Library",
            29f,
            white,
            true,
            0,
            5
        )

        addLabel(
            "${games.size} games in your collection",
            13f,
            muted,
            false,
            0,
            18
        )

        content.addView(
            actionButton("+  ADD NEW GAME") {
                openGamePicker()
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply {
                bottomMargin = dp(16)
            }
        )

        if (games.isEmpty()) {
            val empty = panelCard()

            val icon = makeLabel(
                "＋",
                45f,
                accent,
                true
            )

            icon.gravity = Gravity.CENTER

            empty.addView(
                icon,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(65)
                )
            )

            val title = makeLabel(
                "Your library is empty",
                19f,
                white,
                true
            )

            title.gravity = Gravity.CENTER
            empty.addView(title)

            val description = makeLabel(
                "Add your first Windows game to see it here.",
                13f,
                muted
            )

            description.gravity = Gravity.CENTER

            empty.addView(
                description,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(8)
                }
            )

            empty.addView(
                actionButton("SELECT GAME FILE") {
                    openGamePicker()
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(48)
                ).apply {
                    topMargin = dp(20)
                }
            )

            content.addView(empty)
        } else {
            games.toList().forEach { game ->
                addGameCard(game)
            }
        }
    }

    private fun showSettings() {
        addLabel("CONFIGURATION", 11f, accent, true, 0, 6)

        addLabel(
            "Settings",
            29f,
            white,
            true,
            0,
            18
        )

        val device = panelCard()

        device.addView(
            makeLabel(
                "DEVICE",
                11f,
                accent,
                true
            )
        )

        device.addView(
            makeLabel(
                "Android ARM64",
                19f,
                white,
                true
            ).apply {
                setPadding(0, dp(8), 0, dp(5))
            }
        )

        device.addView(
            makeLabel(
                "PocketLinux interface version 0.3.0",
                13f,
                muted
            )
        )

        content.addView(device)

        val runtime = panelCard()

        runtime.addView(
            makeLabel(
                "WINDOWS COMPATIBILITY",
                11f,
                accent,
                true
            )
        )

        runtime.addView(
            makeLabel(
                "Runtime not integrated",
                18f,
                white,
                true
            ).apply {
                setPadding(0, dp(8), 0, dp(5))
            }
        )

        runtime.addView(
            makeLabel(
                "This version manages your game library. It does not yet execute Windows .exe files. Wine, Box64/FEX and graphics integration are still pending.",
                13f,
                muted
            )
        )

        content.addView(
            runtime,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        )

        val storage = panelCard()

        storage.addView(
            makeLabel(
                "LIBRARY DATA",
                11f,
                accent,
                true
            )
        )

        storage.addView(
            makeLabel(
                "${games.size} saved game entries",
                16f,
                white,
                true
            ).apply {
                setPadding(0, dp(8), 0, dp(12))
            }
        )

        storage.addView(
            actionButton(
                "CLEAR GAME LIBRARY",
                Color.rgb(170, 55, 65)
            ) {
                confirmClearLibrary()
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        content.addView(
            storage,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        )
    }

    private fun addGameCard(game: Game) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
            background = rounded(panel, 13)
            isClickable = true
            isFocusable = true
        }

        val icon = TextView(this).apply {
            text = game.name.take(1).uppercase()
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(accent, 12)
        }

        card.addView(
            icon,
            LinearLayout.LayoutParams(dp(54), dp(54))
        )

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, dp(5), 0)
        }

        details.addView(
            makeLabel(
                game.name,
                16f,
                white,
                true
            )
        )

        details.addView(
            makeLabel(
                "WINDOWS EXECUTABLE",
                10f,
                muted,
                true
            ).apply {
                setPadding(0, dp(5), 0, 0)
            }
        )

        card.addView(
            details,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val menu = TextView(this).apply {
            text = "⋮"
            textSize = 27f
            setTextColor(white)
            gravity = Gravity.CENTER
            background = rounded(panelLight, 10)
        }

        card.addView(
            menu,
            LinearLayout.LayoutParams(dp(42), dp(45))
        )

        card.setOnClickListener {
            showGameDetails(game)
        }

        menu.setOnClickListener {
            showGameDetails(game)
        }

        content.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        )
    }

    private fun showGameDetails(game: Game) {
        AlertDialog.Builder(this)
            .setTitle(game.name)
            .setMessage(
                "Game file saved in your PocketLinux library.\n\n" +
                "The Windows execution runtime is not integrated yet. " +
                "This entry cannot launch the game in this version."
            )
            .setPositiveButton("OK", null)
            .setNeutralButton("REMOVE") { _, _ ->
                games.removeAll { it.uri == game.uri }
                saveGames()
                showScreen(currentScreen)
                toast("Game removed")
            }
            .show()
    }

    private fun openGamePicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }

            @Suppress("DEPRECATION")
            startActivityForResult(intent, 1001)

        } catch (e: Exception) {
            toast("Unable to open file picker")
        }
    }

    @Deprecated("Uses the Android document picker result")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != 1001 || resultCode != RESULT_OK) return

        val uri = data?.data ?: return

        val name = getFileName(uri)

        if (!name.lowercase().endsWith(".exe")) {
            toast("Please select a Windows .exe file")
            return
        }

        try {
            val flags = data.flags and
                Intent.FLAG_GRANT_READ_URI_PERMISSION

            contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: Exception) {
            // Some document providers do not support persistent grants.
        }

        if (games.any { it.uri == uri.toString() }) {
            toast("This game is already in your library")
            showScreen("LIBRARY")
            return
        }

        games.add(
            Game(
                name = name.substringBeforeLast("."),
                uri = uri.toString()
            )
        )

        saveGames()
        showScreen("LIBRARY")
        toast("Game added to library")
    }

    private fun getFileName(uri: Uri): String {
        var result = "Unknown.exe"

        try {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(
                        android.provider.OpenableColumns.DISPLAY_NAME
                    )

                    if (index >= 0) {
                        result = cursor.getString(index) ?: result
                    }
                }
            }
        } catch (_: Exception) {
        }

        return result
    }

    private fun loadGames() {
        games.clear()

        try {
            val array = JSONArray(
                prefs.getString("games", "[]") ?: "[]"
            )

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                games.add(
                    Game(
                        name = item.getString("name"),
                        uri = item.getString("uri")
                    )
                )
            }
        } catch (_: Exception) {
            games.clear()
        }
    }

    private fun saveGames() {
        val array = JSONArray()

        games.forEach { game ->
            array.put(
                JSONObject().apply {
                    put("name", game.name)
                    put("uri", game.uri)
                }
            )
        }

        prefs.edit()
            .putString("games", array.toString())
            .apply()
    }

    private fun confirmClearLibrary() {
        AlertDialog.Builder(this)
            .setTitle("Clear library?")
            .setMessage(
                "This removes all saved game entries from PocketLinux. It does not delete your original game files."
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CLEAR") { _, _ ->
                games.clear()
                saveGames()
                showScreen("SETTINGS")
                toast("Library cleared")
            }
            .show()
    }

    private fun panelCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(panel, 15)
        }
    }

    private fun actionButton(
        label: String,
        color: Int = accent,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(color, 11)
            stateListAnimator = null
            setOnClickListener { action() }
        }
    }

    private fun makeLabel(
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

    private fun addLabel(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0,
        bottom: Int = 0
    ) {
        val label = makeLabel(value, size, color, bold)

        content.addView(
            label,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(top)
                bottomMargin = dp(bottom)
            }
        )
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
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
