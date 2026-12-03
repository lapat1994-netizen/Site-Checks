package com.sitecheck.app

import android.content.Context
import android.graphics.Color

object AppSettings {
    private const val PREFS = "sitecheck_settings"
    private const val KEY_INTERVAL = "refresh_interval_seconds"
    private const val KEY_THEME = "theme"
    private const val KEY_LANGUAGE = "language"

    val themes = arrayOf("Фиолетовая", "Изумрудная", "Красная", "Синяя", "Чёрная", "Зелёная", "Оранжевая")
    val languages = arrayOf("Русский", "English", "Deutsch", "Español", "Français")

    fun intervalSeconds(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_INTERVAL, 30)

    fun setIntervalSeconds(context: Context, seconds: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_INTERVAL, seconds).apply()
    }

    fun theme(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, "Фиолетовая") ?: "Фиолетовая"

    fun setTheme(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, value).apply()
    }

    fun language(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, languages[0]) ?: languages[0]

    fun setLanguage(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LANGUAGE, value).apply()
    }

    fun background(context: Context): IntArray = when (theme(context)) {
        "Красная" -> intArrayOf(Color.rgb(34, 8, 18), Color.rgb(62, 13, 28), Color.rgb(25, 10, 20))
        "Синяя" -> intArrayOf(Color.rgb(5, 14, 28), Color.rgb(12, 31, 52), Color.rgb(7, 17, 32))
        "Чёрная" -> intArrayOf(Color.rgb(5, 6, 9), Color.rgb(19, 21, 27), Color.rgb(7, 8, 12))
        "Зелёная", "Изумрудная" -> intArrayOf(Color.rgb(4, 24, 22), Color.rgb(8, 48, 42), Color.rgb(5, 25, 25))
        "Оранжевая", "Янтарная" -> intArrayOf(Color.rgb(31, 17, 7), Color.rgb(65, 34, 10), Color.rgb(29, 15, 8))
        "Фиолетовая" -> intArrayOf(Color.rgb(20, 8, 38), Color.rgb(48, 16, 82), Color.rgb(24, 10, 48))
        else -> intArrayOf(Color.rgb(4, 24, 22), Color.rgb(8, 48, 42), Color.rgb(5, 25, 25))
    }

    fun cards(context: Context): IntArray = when (theme(context)) {
        "Красная" -> intArrayOf(Color.rgb(62, 29, 43), Color.rgb(43, 25, 39), Color.rgb(29, 20, 34))
        "Синяя" -> intArrayOf(Color.rgb(20, 43, 65), Color.rgb(17, 34, 53), Color.rgb(12, 26, 43))
        "Чёрная" -> intArrayOf(Color.rgb(35, 38, 46), Color.rgb(23, 25, 31), Color.rgb(13, 15, 20))
        "Зелёная", "Изумрудная" -> intArrayOf(Color.rgb(20, 57, 48), Color.rgb(15, 43, 39), Color.rgb(10, 31, 30))
        "Оранжевая", "Янтарная" -> intArrayOf(Color.rgb(78, 45, 20), Color.rgb(52, 31, 17), Color.rgb(34, 22, 14))
        "Фиолетовая" -> intArrayOf(Color.rgb(67, 35, 105), Color.rgb(48, 24, 78), Color.rgb(31, 16, 55))
        else -> intArrayOf(Color.rgb(20, 57, 48), Color.rgb(15, 43, 39), Color.rgb(10, 31, 30))
    }

    fun accent(context: Context): IntArray = when (theme(context)) {
        "Красная" -> intArrayOf(Color.rgb(255, 43, 76), Color.rgb(190, 0, 43))
        "Синяя" -> intArrayOf(Color.rgb(30, 136, 229), Color.rgb(13, 71, 161))
        "Чёрная" -> intArrayOf(Color.rgb(105, 117, 139), Color.rgb(49, 56, 70))
        "Зелёная", "Изумрудная" -> intArrayOf(Color.rgb(0, 176, 112), Color.rgb(0, 105, 67))
        "Оранжевая", "Янтарная" -> intArrayOf(Color.rgb(245, 130, 32), Color.rgb(180, 75, 8))
        "Фиолетовая" -> intArrayOf(Color.rgb(177, 92, 255), Color.rgb(112, 48, 190))
        else -> intArrayOf(Color.rgb(0, 176, 112), Color.rgb(0, 105, 67))
    }
}
