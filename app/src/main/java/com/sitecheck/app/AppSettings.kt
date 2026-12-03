package com.sitecheck.app

import android.content.Context
import android.graphics.Color

object AppSettings {
    private const val PREFS = "sitecheck_settings"
    private const val KEY_INTERVAL = "refresh_interval_seconds"
    private const val KEY_THEME = "theme"
    private const val KEY_LANGUAGE = "language"

    val themes = arrayOf("Красная", "Синяя", "Изумрудная", "Фиолетовая", "Янтарная")
    val languages = arrayOf("Русский", "English", "Deutsch", "Español", "Français")
    fun intervalSeconds(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_INTERVAL, 30)
    fun setIntervalSeconds(context: Context, seconds: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_INTERVAL, seconds).apply()
    }
    fun theme(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, themes[0]) ?: themes[0]
    fun setTheme(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, value).apply()
    }
    fun language(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, languages[0]) ?: languages[0]
    fun setLanguage(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LANGUAGE, value).apply()
    }
    fun background(context: Context): IntArray = when (theme(context)) {
        "Синяя" -> intArrayOf(Color.rgb(5,14,28), Color.rgb(12,31,52), Color.rgb(7,17,32))
        "Изумрудная" -> intArrayOf(Color.rgb(4,24,22), Color.rgb(8,48,42), Color.rgb(5,25,25))
        "Фиолетовая" -> intArrayOf(Color.rgb(19,10,32), Color.rgb(43,20,65), Color.rgb(18,12,34))
        "Янтарная" -> intArrayOf(Color.rgb(31,20,8), Color.rgb(61,39,12), Color.rgb(29,19,9))
        else -> intArrayOf(Color.rgb(34,8,18), Color.rgb(62,13,28), Color.rgb(25,10,20))
    }
    fun cards(context: Context): IntArray = when (theme(context)) {
        "Синяя" -> intArrayOf(Color.rgb(20,43,65), Color.rgb(17,34,53), Color.rgb(12,26,43))
        "Изумрудная" -> intArrayOf(Color.rgb(20,57,48), Color.rgb(15,43,39), Color.rgb(10,31,30))
        "Фиолетовая" -> intArrayOf(Color.rgb(54,34,76), Color.rgb(38,25,58), Color.rgb(25,19,43))
        "Янтарная" -> intArrayOf(Color.rgb(75,49,22), Color.rgb(51,36,19), Color.rgb(34,26,17))
        else -> intArrayOf(Color.rgb(62,29,43), Color.rgb(43,25,39), Color.rgb(29,20,34))
    }
    fun accent(context: Context): IntArray = when (theme(context)) {
        "Синяя" -> intArrayOf(Color.rgb(30,136,229), Color.rgb(13,71,161))
        "Изумрудная" -> intArrayOf(Color.rgb(0,160,120), Color.rgb(0,92,70))
        "Фиолетовая" -> intArrayOf(Color.rgb(142,68,173), Color.rgb(81,35,115))
        "Янтарная" -> intArrayOf(Color.rgb(230,145,35), Color.rgb(160,85,12))
        else -> intArrayOf(Color.rgb(255,43,76), Color.rgb(190,0,43))
    }
}