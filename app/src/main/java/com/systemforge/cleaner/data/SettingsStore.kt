package com.systemforge.cleaner.data

import android.content.Context

class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("systemforge_settings", Context.MODE_PRIVATE)

    var safTreeUri: String?
        get() = prefs.getString(KEY_SAF_TREE_URI, null)
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_SAF_TREE_URI) else putString(KEY_SAF_TREE_URI, value)
            }.apply()
        }

    companion object {
        private const val KEY_SAF_TREE_URI = "saf_tree_uri"
    }
}
