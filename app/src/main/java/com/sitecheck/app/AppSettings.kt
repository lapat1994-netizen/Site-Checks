package com.sitecheck.app

import android.content.Context
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.LinearGradient
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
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

    /** Decode the selected wallpaper safely. The original aurora JPEG is malformed
     * in the repository, so fall back to the bundled PNG instead of showing a flat fill. */
    private fun loadWallpaperBitmap(context: Context): Bitmap {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val requested = wallpaperResource(context)
        val selected = try {
            BitmapFactory.decodeResource(context.resources, requested, options)
        } catch (_: RuntimeException) {
            null
        }
        if (selected != null) return selected

        val fallback = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_aurora_ref, options)
        } catch (_: RuntimeException) {
            null
        }
        return fallback ?: throw IllegalStateException(
            "Unable to decode selected wallpaper or bundled aurora fallback"
        )
    }

    /** Adds the selected wallpaper as a true edge-to-edge image layer.
     * CENTER_CROP preserves its aspect ratio; the translucent overlay keeps text readable. */
    fun withWallpaper(context: Context, foreground: View): FrameLayout {
        val frame = FrameLayout(context)
        val wallpaperBitmap = loadWallpaperBitmap(context)
        val wallpaper = ImageView(context).apply {
            setImageBitmap(wallpaperBitmap)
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

    /**
     * Draw the wallpaper directly to the root canvas. This avoids BitmapDrawable /
     * LayerDrawable gravity and bounds inconsistencies seen on some Android renderers.
     * The image is center-cropped, then darkened with a vertical readability gradient.
     */
    fun backgroundDrawable(context: Context): Drawable {
        val options = BitmapFactory.Options().apply { inScaled = false }
        // The original aurora JPEG in the repository is malformed. Fall back to the
        // generated bundled aurora PNG so the app always launches while the photo asset is repaired.
        val requestedResource = wallpaperResource(context)
        val bitmap = BitmapFactory.decodeResource(context.resources, requestedResource, options)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.bg_aurora_ref, options)
            ?: throw IllegalStateException("No usable wallpaper resource for: ${wallpaper(context)}")

        return object : Drawable() {
            private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val source = Rect()

            override fun draw(canvas: Canvas) {
                val b = bounds
                if (b.width() <= 0 || b.height() <= 0 || bitmap.isRecycled) return

                val targetRatio = b.width().toFloat() / b.height().toFloat()
                val bitmapRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
                source.set(0, 0, bitmap.width, bitmap.height)
                if (bitmapRatio > targetRatio) {
                    val cropWidth = (bitmap.height * targetRatio).toInt().coerceIn(1, bitmap.width)
                    val left = (bitmap.width - cropWidth) / 2
                    source.set(left, 0, left + cropWidth, bitmap.height)
                } else {
                    val cropHeight = (bitmap.width / targetRatio).toInt().coerceIn(1, bitmap.height)
                    val top = (bitmap.height - cropHeight) / 2
                    source.set(0, top, bitmap.width, top + cropHeight)
                }

                canvas.save()
                canvas.clipRect(b)
                canvas.drawBitmap(bitmap, source, b, bitmapPaint)
                overlayPaint.shader = LinearGradient(
                    0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
                    intArrayOf(
                        Color.argb(28, 3, 5, 19),
                        Color.argb(58, 5, 7, 24),
                        Color.argb(105, 5, 7, 22),
                        Color.argb(160, 4, 6, 19),
                        Color.argb(218, 3, 5, 17)
                    ),
                    floatArrayOf(0f, 0.22f, 0.48f, 0.74f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(b, overlayPaint)
                overlayPaint.shader = null
                canvas.restore()
            }

            override fun setAlpha(alpha: Int) {
                bitmapPaint.alpha = alpha
                overlayPaint.alpha = alpha
                invalidateSelf()
            }

            override fun setColorFilter(colorFilter: ColorFilter?) {
                bitmapPaint.colorFilter = colorFilter
                invalidateSelf()
            }

            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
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
