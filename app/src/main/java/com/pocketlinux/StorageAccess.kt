package com.pocketlinux

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

object StorageAccess {
    private const val PREFS = "pocketlinux_storage"
    private const val KEY_TREE = "games_tree"

    fun saveTree(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TREE, uri.toString())
            .apply()
    }

    fun tree(context: Context): DocumentFile? {
        val value = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(KEY_TREE, null) ?: return null

        return DocumentFile.fromTreeUri(
            context,
            Uri.parse(value)
        )
    }

    fun describe(context: Context): String {
        val folder = tree(context) ?: return "Biblioteca no seleccionada"
        return "Biblioteca: ${folder.name ?: folder.uri.lastPathSegment}"
    }

    fun listGames(context: Context): List<DocumentFile> {
        return tree(context)?.listFiles()
            ?.filter { it.isDirectory }
            ?: emptyList()
    }
}
