package com.sitecheck.app

import android.content.Context
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView

object AppSettings {
    private const val PREFS = "sitecheck_settings"
    private const val KEY_INTERVAL = "refresh_interval_seconds"
    private const val KEY_THEME = "theme"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_BACKGROUND = "wallpaper"
    private const val KEY_AUTO_REFRESH = "auto_refresh_enabled"

    val themes = arrayOf("Фиолетовая", "Изумрудная", "Красная", "Синяя", "Чёрная", "Зелёная", "Оранжевая")
    val languages = arrayOf("Русский", "English", "Deutsch", "Español", "Français")
    val wallpapers = arrayOf("aurora", "sunset", "forest", "city")

    fun intervalSeconds(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_INTERVAL, 30)

    fun setIntervalSeconds(context: Context, seconds: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_INTERVAL, seconds.coerceIn(5, 300)).apply()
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

    fun wallpaper(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_BACKGROUND, "aurora") ?: "aurora"

    fun setWallpaper(context: Context, value: String) {
        val safe = if (value in wallpapers) value else "aurora"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_BACKGROUND, safe).apply()
    }

    fun autoRefreshEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_REFRESH, true)

    fun setAutoRefreshEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_REFRESH, enabled).apply()
    }

    fun wallpaperResource(context: Context): Int = when (wallpaper(context)) {
        "sunset" -> R.drawable.bg_sunset_ref
        "forest" -> R.drawable.bg_forest_ref
        "city" -> R.drawable.bg_city_ref
        else -> R.drawable.bg_aurora_photo
    }

    fun wallpaperResource(key: String): Int = when (key) {
        "sunset" -> R.drawable.bg_sunset_ref
        "forest" -> R.drawable.bg_forest_ref
        "city" -> R.drawable.bg_city_ref
        else -> R.drawable.bg_aurora_photo
    }

    fun wallpaperPreviewResource(key: String): Int = when (key) {
        "sunset" -> R.drawable.preview_sunset_ref
        "forest" -> R.drawable.preview_forest_ref
        "city" -> R.drawable.preview_city_ref
        else -> R.drawable.preview_aurora_ref
    }

    fun wallpaperLabel(key: String): String = when (key) {
        "sunset" -> "Закат"
        "forest" -> "Лесное озеро"
        "city" -> "Ночной город"
        else -> "Северное сияние"
    }

    /** Adds the selected wallpaper as a true edge-to-edge image layer.
     * CENTER_CROP preserves its aspect ratio; the translucent overlay keeps text readable. */
    fun withWallpaper(context: Context, foreground: View): FrameLayout {
        val frame = FrameLayout(context)
        val wallpaper = ImageView(context).apply {
            setImageResource(wallpaperResource(context))
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        frame.addView(wallpaper, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val overlay = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(48, 3, 5, 19),
                    Color.argb(72, 5, 7, 24),
                    Color.argb(112, 5, 7, 22),
                    Color.argb(170, 4, 6, 19),
                    Color.argb(226, 3, 5, 17)
                )
            )
        }
        frame.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        frame.addView(foreground, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        return frame
    }

    fun backgroundDrawable(context: Context): Drawable {
        val bitmap = BitmapFactory.decodeResource(context.resources, wallpaperResource(context))
        val image = BitmapDrawable(context.resources, bitmap).apply { gravity = Gravity.FILL }
        // Keep the aurora and mountain ridge visible in the upper third, then
        // fade to near-black behind long cards exactly as in the reference screens.
        val overlay = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb(62, 3, 5, 19),
                Color.argb(78, 5, 7, 24),
                Color.argb(110, 5, 7, 22),
                Color.argb(164, 4, 6, 19),
                Color.argb(222, 3, 5, 17)
            )
        )
        return LayerDrawable(arrayOf(image, overlay))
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
        "Красная" -> intArrayOf(Color.rgb(255, 75, 108), Color.rgb(190, 0, 43))
        "Синяя" -> intArrayOf(Color.rgb(70, 160, 255), Color.rgb(13, 71, 161))
        "Чёрная" -> intArrayOf(Color.rgb(165, 177, 200), Color.rgb(49, 56, 70))
        "Зелёная", "Изумрудная" -> intArrayOf(Color.rgb(0, 205, 137), Color.rgb(0, 105, 67))
        "Оранжевая", "Янтарная" -> intArrayOf(Color.rgb(255, 157, 70), Color.rgb(180, 75, 8))
        "Фиолетовая" -> intArrayOf(Color.rgb(190, 105, 255), Color.rgb(112, 48, 190))
        else -> intArrayOf(Color.rgb(0, 205, 137), Color.rgb(0, 105, 67))
    }
}
