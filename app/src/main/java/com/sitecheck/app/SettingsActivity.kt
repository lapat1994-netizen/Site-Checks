package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class SettingsActivity : Activity() {
    private lateinit var root: LinearLayout
    private val ink = Color.rgb(246, 245, 255)
    private val muted = Color.rgb(188, 190, 211)
    private val accent: Int get() = AppSettings.accent(this)[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
        if (intent.getBooleanExtra("open_updates", false)) checkForUpdate()
    }

    private fun render() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(10))
        }
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(5, 8, 24)
        window.navigationBarColor = Color.rgb(5, 8, 24)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(22), dp(8) + bars.top, dp(22), dp(10) + bars.bottom)
            insets
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(SiteCheckUi.label(this, "‹", 38f, ink, false, Gravity.CENTER).apply {
            isClickable = true
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(50)))
        header.addView(View(this), LinearLayout.LayoutParams(dp(54), dp(1)))
        header.addView(SiteCheckUi.label(this, "Настройки", 25f, ink, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(54)))

        val scroll = ScrollView(this).apply { clipToPadding = false }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(6), dp(22), dp(20))
        }
        scroll.addView(body)
        body.addView(SiteCheckUi.label(this, "Оформление", 17f, ink, true).apply {
            setPadding(dp(3), dp(5), 0, dp(9))
        })
        addSettingRow(body, R.drawable.ic_settings_palette_ref, "Тема приложения", "Выберите цветовую схему", "") {
            chooseTheme()
        }
        addSettingRow(body, R.drawable.ic_settings_wallpaper_ref, "Фон приложения", "Выберите фон из коллекции", "") {
            scroll.post { scroll.smoothScrollTo(0, wallpaperSectionTop(body)) }
        }

        body.addView(buildWallpaperPicker(), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(2)
            bottomMargin = dp(24)
        })

        addSettingRow(body, R.drawable.ic_settings_language_ref, "Язык", AppText.t(this, AppSettings.language(this)), "") {
            chooseLanguage()
        }
        val monitoringGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = SiteCheckUi.softPanel(this@SettingsActivity, 18)
            setPadding(dp(7), dp(3), dp(7), dp(3))
        }
        monitoringGroup.addView(buildAutoRefreshRow(grouped = true), LinearLayout.LayoutParams(-1, dp(65)))
        monitoringGroup.addView(SiteCheckUi.divider(this), LinearLayout.LayoutParams(-1, dp(1)).apply {
            leftMargin = dp(52)
            rightMargin = dp(5)
        })
        addSettingRow(
            monitoringGroup,
            R.drawable.ic_settings_timer_ref,
            "Интервал проверки",
            "${AppSettings.intervalSeconds(this)} ${AppText.t(this, "секунд")}",
            "",
            grouped = true
        ) { chooseInterval() }
        body.addView(monitoringGroup, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
            bottomMargin = dp(8)
        })
        val version = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0" } catch (_: Exception) { "2.0.0" }
        addSettingRow(body, R.drawable.ic_settings_info_ref, "О приложении", "Версия $version", "") {
            showAbout()
        }

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buildBottomNavigation(), LinearLayout.LayoutParams(-1, dp(68)))
        setContentView(AppSettings.withWallpaper(this, root))
    }

    private fun wallpaperSectionTop(body: LinearLayout): Int {
        var top = 0
        for (i in 0 until body.childCount) {
            val child = body.getChildAt(i)
            if (child.tag == "wallpaper_picker") return top
            top += child.height + (child.layoutParams as? LinearLayout.LayoutParams)?.topMargin.orZero()
        }
        return top
    }

    private fun Int?.orZero(): Int = this ?: 0

    private fun addSettingRow(
        parent: LinearLayout,
        iconRes: Int,
        title: String,
        subtitle: String,
        value: String,
        grouped: Boolean = false,
        action: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = if (grouped) null else SiteCheckUi.softPanel(this@SettingsActivity, 17)
            isClickable = true
            isFocusable = true
            contentDescription = when (title) {
                "Тема приложения" -> "setting:$title;value:${AppSettings.theme(this@SettingsActivity)}"
                "Интервал проверки" -> "setting:$title;value:${AppSettings.intervalSeconds(this@SettingsActivity)}"
                else -> "setting:$title"
            }
            setOnClickListener { action() }
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = title
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(9) })
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        labels.addView(SiteCheckUi.label(this, title, 14f, ink, true))
        labels.addView(SiteCheckUi.label(this, subtitle, 11f, muted).apply {
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        if (value.isNotBlank()) {
            row.addView(SiteCheckUi.label(this, value, 11f, accent, true, Gravity.END or Gravity.CENTER_VERTICAL),
                LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
        }
        row.addView(SiteCheckUi.label(this, "›", 28f, ink, false, Gravity.CENTER))
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(if (grouped) 65 else 70)).apply {
            bottomMargin = if (grouped) 0 else dp(2)
        })
    }

    private fun buildBottomNavigation(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.argb(228, 10, 8, 28))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.argb(160, 145, 79, 205))
            }
        }
        fun item(icon: String, title: String, selected: Boolean, action: () -> Unit): View =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(4), dp(4), dp(4))
                if (selected) background = SiteCheckUi.pill(this@SettingsActivity, true)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                addView(SiteCheckUi.label(this@SettingsActivity, icon, 23f,
                    if (selected) Color.WHITE else muted, true, Gravity.CENTER))
                addView(SiteCheckUi.label(this@SettingsActivity, title, 10f,
                    if (selected) Color.WHITE else muted, selected, Gravity.CENTER))
            }
        bar.addView(item("⌂", "Главная", false) { finish() }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("◎", "Страны", false) {
            startActivity(Intent(this, CountryPingActivity::class.java))
        }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("⚙", "Настройки", true) { }, LinearLayout.LayoutParams(0, -1, 1f))
        return bar
    }

    private fun buildWallpaperPicker(): View {
        val container = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            tag = "wallpaper_picker"
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(14), dp(1), dp(2), dp(3))
        }
        val keys = AppSettings.wallpapers
        keys.forEach { key ->
            val selected = AppSettings.wallpaper(this) == key
            val frame = FrameLayout(this)
            val image = ImageView(this).apply {
                setImageResource(AppSettings.wallpaperPreviewResource(key))
                contentDescription = "wallpaper:$key"
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(if (selected) 2 else 1), if (selected) SiteCheckUi.purple else Color.argb(150, 135, 125, 165))
                    setColor(Color.rgb(12, 14, 30))
                }
                clipToOutline = true
                isClickable = true
                setOnClickListener {
                    AppSettings.setWallpaper(this@SettingsActivity, key)
                    setResult(RESULT_OK)
                    render()
                }
            }
            frame.addView(image, FrameLayout.LayoutParams(dp(79), dp(140)))
            val border = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.TRANSPARENT)
                    setStroke(
                        dp(if (selected) 2 else 1),
                        if (selected) SiteCheckUi.purple else Color.argb(130, 135, 125, 165)
                    )
                }
                isClickable = false
                isFocusable = false
            }
            frame.addView(border, FrameLayout.LayoutParams(dp(79), dp(140)))
            if (selected) {
                val check = SiteCheckUi.label(this, "✓", 14f, Color.WHITE, true, Gravity.CENTER).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(SiteCheckUi.purple)
                    }
                }
                frame.addView(check, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP or Gravity.END).apply {
                    topMargin = dp(5); rightMargin = dp(5)
                })
            }
            row.addView(frame, LinearLayout.LayoutParams(dp(79), dp(140)).apply {
                rightMargin = dp(12)
            })
        }
        container.addView(row)
        return container
    }

    private fun buildAutoRefreshRow(grouped: Boolean = false): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = if (grouped) null else SiteCheckUi.softPanel(this@SettingsActivity, 17)
        }
        val refreshIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_settings_refresh_ref)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Иконка автообновления"
        }
        row.addView(refreshIcon, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(9) })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        labels.addView(SiteCheckUi.label(this, "Автообновление", 14f, ink, true))
        labels.addView(SiteCheckUi.label(this, "Автоматическая проверка сайтов", 11f, muted).apply {
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val toggle = Switch(this).apply {
            isChecked = AppSettings.autoRefreshEnabled(this@SettingsActivity)
            contentDescription = "toggle:auto-refresh"
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            trackTintList = ColorStateList.valueOf(if (isChecked) SiteCheckUi.purple else Color.rgb(88, 88, 108))
            setOnCheckedChangeListener { _, checked ->
                AppSettings.setAutoRefreshEnabled(this@SettingsActivity, checked)
                trackTintList = ColorStateList.valueOf(if (checked) SiteCheckUi.purple else Color.rgb(88, 88, 108))
                setResult(RESULT_OK)
            }
        }
        row.addView(toggle)
        return row
    }

    private fun chooseTheme() {
        val current = AppSettings.theme(this)
        val index = AppSettings.themes.indexOf(current).coerceAtLeast(0)
        val labels = AppSettings.themes.map { AppText.t(this, it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(AppText.t(this, "Тема приложения"))
            .setSingleChoiceItems(labels, index) { dialog, which ->
                AppSettings.setTheme(this, AppSettings.themes[which])
                setResult(RESULT_OK)
                dialog.dismiss()
                render()
            }
            .setNegativeButton(AppText.t(this, "Отмена"), null)
            .show()
    }

    private fun chooseLanguage() {
        val current = AppSettings.language(this)
        val index = AppSettings.languages.indexOf(current).coerceAtLeast(0)
        val labels = AppSettings.languages.map { AppText.t(this, it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(AppText.t(this, "Язык"))
            .setSingleChoiceItems(labels, index) { dialog, which ->
                AppSettings.setLanguage(this, AppSettings.languages[which])
                setResult(RESULT_OK)
                dialog.dismiss()
                render()
            }
            .setNegativeButton(AppText.t(this, "Отмена"), null)
            .show()
    }

    private fun chooseInterval() {
        val values = intArrayOf(5, 10, 15, 20, 30, 60)
        val labels = values.map { "$it ${AppText.t(this, "секунд")}" }.toTypedArray()
        val index = values.indexOf(AppSettings.intervalSeconds(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(AppText.t(this, "Интервал проверки"))
            .setSingleChoiceItems(labels, index) { dialog, which ->
                AppSettings.setIntervalSeconds(this, values[which])
                setResult(RESULT_OK)
                dialog.dismiss()
                render()
            }
            .setNegativeButton(AppText.t(this, "Отмена"), null)
            .show()
    }

    private fun showAbout() {
        val version = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0" } catch (_: Exception) { "2.0.0" }
        AlertDialog.Builder(this)
            .setTitle("SiteCheck")
            .setMessage("Версия $version\n\nМониторинг доступности сайтов, измерение сетевой задержки и диагностика VPN-подключения.\n\nBY LAPAT")
            .setPositiveButton(AppText.t(this, "Понятно"), null)
            .setNeutralButton("Проверить обновления") { _, _ -> checkForUpdate() }
            .show()
    }

    private fun checkForUpdate() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Проверка обновления")
            .setMessage("Проверяю последние версии SiteCheck…")
            .setNegativeButton(AppText.t(this, "Отмена"), null)
            .create()
        dialog.show()
        Thread {
            var message: String
            var downloadUrl: String? = null
            try {
                val connection = (URL("https://api.github.com/repos/lapat1994-netizen/Site-Checks/releases?per_page=30").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12000
                    readTimeout = 12000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "SiteCheck-Android")
                }
                val code = connection.responseCode
                if (code == 200) {
                    val releases = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                    var latestTag = ""
                    var latestVersion = ""
                    var latestParts: List<Int>? = null
                    for (i in 0 until releases.length()) {
                        val release = releases.getJSONObject(i)
                        if (release.optBoolean("draft", false)) continue
                        val tag = release.optString("tag_name")
                        val match = Regex("(\\d+)\\.(\\d+)\\.(\\d+)").find(tag) ?: continue
                        val parts = match.groupValues.drop(1).map { it.toIntOrNull() ?: 0 }
                        if (latestParts == null || compareVersions(parts, latestParts!!) > 0) {
                            latestParts = parts
                            latestTag = tag
                            latestVersion = match.value
                            downloadUrl = null
                            val assets = release.optJSONArray("assets")
                            if (assets != null) {
                                for (assetIndex in 0 until assets.length()) {
                                    val asset = assets.getJSONObject(assetIndex)
                                    if (asset.optString("name").equals("SiteCheck.apk", true)) {
                                        downloadUrl = asset.optString("browser_download_url")
                                        break
                                    }
                                }
                            }
                        }
                    }
                    val current = packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
                    message = when {
                        latestTag.isBlank() -> "Не найден опубликованный релиз с номером версии."
                        downloadUrl.isNullOrBlank() -> "Последний релиз ($latestTag) найден, но APK не прикреплён."
                        compareVersions(current, latestVersion) >= 0 -> "У вас установлена актуальная версия SiteCheck ($current)."
                        else -> "Доступна новая версия: $latestTag\\nУстановлена версия: $current\\n\\nНажмите «Скачать», чтобы открыть APK."
                    }
                } else if (code == 404) {
                    message = "Опубликованных версий пока нет."
                } else {
                    message = "Не удалось проверить обновление (HTTP $code). Проверьте подключение и повторите попытку."
                }
                connection.disconnect()
            } catch (_: Exception) {
                message = "Не удалось связаться с сервером обновлений. Проверьте интернет и повторите попытку."
            }
            val finalMessage = message
            val finalUrl = downloadUrl
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                dialog.dismiss()
                val builder = AlertDialog.Builder(this)
                    .setTitle("SiteCheck")
                    .setMessage(finalMessage)
                    .setNegativeButton(AppText.t(this, "Отмена"), null)
                if (!finalUrl.isNullOrBlank() && finalMessage.startsWith("Доступна новая")) {
                    builder.setPositiveButton("Скачать") { _, _ ->
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)))
                    }
                }
                builder.show()
            }
        }.start()
    }

    private fun compareVersions(left: String, right: String): Int {
        fun parts(value: String): List<Int> {
            val match = Regex("(\\d+)\\.(\\d+)\\.(\\d+)").find(value)
                ?: return listOf(0, 0, 0)
            return match.groupValues.drop(1).map { it.toIntOrNull() ?: 0 }
        }
        return compareVersions(parts(left), parts(right))
    }

    private fun compareVersions(left: List<Int>, right: List<Int>): Int {
        for (index in 0..2) {
            val result = (left.getOrElse(index) { 0 }).compareTo(right.getOrElse(index) { 0 })
            if (result != 0) return result
        }
        return 0
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)
}
