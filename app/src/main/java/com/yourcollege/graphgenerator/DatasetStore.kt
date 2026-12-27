package com.yourcollege.graphgenerator

import android.content.Context

/**
 * Lightweight local persistence for named engineering datasets (backed by SharedPreferences + CSV)
 * and user theme preference. Requires no extra database dependencies.
 */
object DatasetStore {
    private const val PREFS_DATASETS = "saved_datasets"
    private const val PREFS_SETTINGS = "app_settings"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_PREFIX = "ds_"

    fun loadDarkTheme(context: Context, defaultValue: Boolean = true): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME, defaultValue)

    fun saveDarkTheme(context: Context, isDark: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .apply()
    }

    fun listNames(context: Context): List<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
        return prefs.all.keys
            .filter { it.startsWith(KEY_PREFIX) }
            .map { it.removePrefix(KEY_PREFIX) }
            .sorted()
    }

    fun save(context: Context, name: String, csv: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        context.applicationContext
            .getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + clean, csv)
            .apply()
        return true
    }

    fun load(context: Context, name: String): String? =
        context.applicationContext
            .getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .getString(KEY_PREFIX + name.trim(), null)

    fun delete(context: Context, name: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PREFIX + name.trim())
            .apply()
    }
}
