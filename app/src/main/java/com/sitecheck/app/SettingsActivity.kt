package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.content.Intent
import android.net.Uri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SettingsActivity : Activity() {
    private lateinit var root: LinearLayout
    private var page = "menu"
    private val ink = Color.rgb(232, 238, 248)
    private val muted = Color.rgb(158, 173, 198)
    private val accent: Int get() = AppSettings.accent(this)[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        renderMenu()
    }

    private fun renderBase(title: String, subtitle: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                AppSettings.background(this@SettingsActivity)
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(20), dp(12) + bars.top, dp(20), dp(20) + bars.bottom)
            insets
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = UiScale.sp(resources, 34f)
            setTextColor(ink)
            gravity = Gravity.CENTER
            setOnClickListener { if (page == "menu") finish() else renderMenu() }
        }
        header.addView(back, LinearLayout.LayoutParams(dp(42), dp(48)))
        val titleBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBlock.addView(TextView(this).apply {
            text = title
            textSize = UiScale.sp(resources, 25f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(ink)
        })
        titleBlock.addView(TextView(this).apply {
            text = subtitle
            textSize = UiScale.sp(resources, 11f)
            letterSpacing = 0.08f
            setTextColor(muted)
        })
        header.addView(titleBlock)
        root.addView(header)
        val divider = View(this).apply { setBackgroundColor(Color.rgb(82, 91, 120)) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(18); bottomMargin = dp(18)
        })
        setContentView(root)
    }

    private fun renderMenu() {
        page = "menu"
        renderBase(AppText.t(this, "Настройки"), AppText.t(this, "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ"))
        addCategory("🌐", AppText.t(this, "Язык интерфейса"), AppText.t(this, AppSettings.language(this)), AppText.t(this, "Выберите язык приложения")) {
            renderChoices(AppText.t(this, "Язык интерфейса"), AppSettings.languages.map { AppText.t(this, it) }.toTypedArray(), AppText.t(this, AppSettings.language(this))) { shown ->
                val value = AppSettings.languages.firstOrNull { AppText.t(this, it) == shown } ?: shown
                AppSettings.setLanguage(this, value)
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        addCategory("⏱", AppText.t(this, "Интервал обновления"), "${AppSettings.intervalSeconds(this)} " + AppText.t(this, "секунд"), AppText.t(this, "Как часто проверять сайты автоматически")) {
            val labels = arrayOf("5 секунд", "10 секунд", "15 секунд", "20 секунд", "30 секунд", "60 секунд")
            val values = intArrayOf(5, 10, 15, 20, 30, 60)
            val selected = values.indexOf(AppSettings.intervalSeconds(this)).coerceAtLeast(0)
            renderChoices(AppText.t(this, "Интервал обновления"), labels.map { it.replace(" секунд", " " + AppText.t(this, "секунд")) }.toTypedArray(), labels[selected].replace(" секунд", " " + AppText.t(this, "секунд"))) { value ->
                val index = labels.indexOf(value.replace(" " + AppText.t(this, "секунд"), " секунд"))
                if (index >= 0) AppSettings.setIntervalSeconds(this, values[index])
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        addCategory("🎨", AppText.t(this, "Тема оформления"), AppText.t(this, AppSettings.theme(this)), AppText.t(this, "Цветовая схема приложения")) {
            renderChoices(AppText.t(this, "Тема оформления"), AppSettings.themes.map { AppText.t(this, it) }.toTypedArray(), AppText.t(this, AppSettings.theme(this))) { shown ->
                val value = AppSettings.themes.firstOrNull { AppText.t(this, it) == shown } ?: shown
                AppSettings.setTheme(this, value)
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        addCategory("⬇", "Проверить обновление", "Текущая версия: ${packageManager.getPackageInfo(packageName, 0).versionName}", "Проверить и скачать последнюю версию SiteCheck") {
            checkForUpdate()
        }
        val note = TextView(this).apply {
            text = AppText.t(this@SettingsActivity, "Изменения сохраняются автоматически")
            textSize = UiScale.sp(resources, 12f)
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(24), 0, 0)
        }
        root.addView(note)
    }

    private fun checkForUpdate() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Проверка обновления")
            .setMessage("Проверяю последнюю версию SiteCheck…")
            .setNegativeButton("Закрыть", null)
            .create()
        dialog.show()
        Thread {
            var message: String
            var downloadUrl: String? = null
            try {
                val connection = (URL("https://api.github.com/repos/lapat1994-netizen/Site-Checks/releases/latest").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12000
                    readTimeout = 12000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "SiteCheck-Android")
                }
                val code = connection.responseCode
                if (code == 200) {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val latestTag = json.optString("tag_name")
                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            if (asset.optString("name").equals("SiteCheck.apk", true)) {
                                downloadUrl = asset.optString("browser_download_url")
                                break
                            }
                        }
                    }
                    val current = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
                    message = when {
                        downloadUrl.isNullOrBlank() -> "Релиз найден ($latestTag), но APK пока не прикреплён. Попробуйте позже."
                        latestTag.removePrefix("v") == current -> "У вас установлена последняя версия SiteCheck ($current)."
                        else -> "Доступна новая версия: $latestTag\nУстановлена версия: $current\n\nНажмите «Скачать», чтобы загрузить обновление."
                    }
                } else if (code == 404) {
                    message = "Опубликованных версий пока нет. Новая версия появится здесь после следующей успешной сборки."
                } else {
                    message = "Не удалось проверить обновление (HTTP $code). Проверьте подключение и попробуйте ещё раз."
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
                    .setNegativeButton("Закрыть", null)
                if (!finalUrl.isNullOrBlank() && !finalMessage.startsWith("У вас установлена")) {
                    builder.setPositiveButton("Скачать") { _, _ ->
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)))
                    }
                }
                builder.show()
            }
        }.start()
    }

    private fun addCategory(icon: String, title: String, value: String, hint: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = panel()
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val symbol = TextView(this).apply {
            text = icon
            textSize = UiScale.sp(resources, 23f)
            gravity = Gravity.CENTER
        }
        card.addView(symbol, LinearLayout.LayoutParams(dp(42), dp(46)))
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply {
            text = title; textSize = UiScale.sp(resources, 15f)
            typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
        })
        labels.addView(TextView(this).apply {
            text = value; textSize = UiScale.sp(resources, 13f); setTextColor(accent)
            setPadding(0, dp(3), 0, 0)
        })
        labels.addView(TextView(this).apply {
            text = hint; textSize = UiScale.sp(resources, 11f); setTextColor(muted)
            setPadding(0, dp(3), 0, 0)
        })
        card.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(TextView(this).apply {
            text = "›"; textSize = UiScale.sp(resources, 28f); setTextColor(muted)
        })
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        })
    }

    private fun renderChoices(title: String, options: Array<String>, selected: String, onSelect: (String) -> Unit) {
        page = title
        renderBase(title, AppText.t(this, "ВЫБЕРИТЕ ОДИН ВАРИАНТ"))
        options.forEach { option ->
            val isSelected = option == selected
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = panel()
                isClickable = true
                isFocusable = true
                setOnClickListener { onSelect(option) }
            }
            row.addView(TextView(this).apply {
                text = option; textSize = UiScale.sp(resources, 15f)
                setTextColor(ink); typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(this).apply {
                text = if (isSelected) "●" else "○"
                textSize = UiScale.sp(resources, 20f)
                setTextColor(if (isSelected) accent else muted)
            })
            root.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
        }
    }

    private fun panel() = GradientDrawable().apply {
        setColor(Color.argb(75, 130, 145, 180))
        cornerRadius = dp(15).toFloat()
        setStroke(dp(1), Color.rgb(75, 87, 119))
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)
}
