package com.sitecheck.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class SettingsActivity : Activity() {
    private lateinit var root: LinearLayout
    private var page = "menu"
    private val ink = Color.rgb(232, 238, 248)
    private val muted = Color.rgb(158, 173, 198)
    private val accent = Color.rgb(255, 75, 91)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderMenu()
    }

    private fun renderBase(title: String, subtitle: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                AppSettings.background(this@SettingsActivity)
            )
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = TextView(this).apply {
            text = if (page == "menu") "‹" else "‹"
            textSize = 34f
            setTextColor(ink)
            gravity = Gravity.CENTER
            setOnClickListener { if (page == "menu") finish() else renderMenu() }
        }
        header.addView(back, LinearLayout.LayoutParams(dp(42), dp(48)))
        val titleBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBlock.addView(TextView(this).apply {
            text = title
            textSize = 25f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(ink)
        })
        titleBlock.addView(TextView(this).apply {
            text = subtitle
            textSize = 11f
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
        renderBase("Настройки", "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ")
        addCategory("🌐", "Язык интерфейса", AppSettings.language(this), "Выберите язык приложения") {
            renderChoices("Язык интерфейса", AppSettings.languages, AppSettings.language(this)) { value ->
                AppSettings.setLanguage(this, value)
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        addCategory("⏱", "Интервал обновления", "${AppSettings.intervalSeconds(this)} секунд", "Как часто проверять сайты автоматически") {
            val labels = arrayOf("5 секунд", "10 секунд", "15 секунд", "20 секунд", "30 секунд", "60 секунд")
            val values = intArrayOf(5, 10, 15, 20, 30, 60)
            val selected = values.indexOf(AppSettings.intervalSeconds(this)).coerceAtLeast(0)
            renderChoices("Интервал обновления", labels, labels[selected]) { value ->
                val index = labels.indexOf(value)
                if (index >= 0) AppSettings.setIntervalSeconds(this, values[index])
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        addCategory("🎨", "Тема оформления", AppSettings.theme(this), "Цветовая схема приложения") {
            renderChoices("Тема оформления", AppSettings.themes, AppSettings.theme(this)) { value ->
                AppSettings.setTheme(this, value)
                setResult(RESULT_OK)
                renderMenu()
            }
        }
        val note = TextView(this).apply {
            text = "Изменения сохраняются автоматически"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(24), 0, 0)
        }
        root.addView(note)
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
            textSize = 23f
            gravity = Gravity.CENTER
        }
        card.addView(symbol, LinearLayout.LayoutParams(dp(42), dp(46)))
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply {
            text = title; textSize = 15f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
        })
        labels.addView(TextView(this).apply {
            text = value; textSize = 13f; setTextColor(accent)
            setPadding(0, dp(3), 0, 0)
        })
        labels.addView(TextView(this).apply {
            text = hint; textSize = 11f; setTextColor(muted)
            setPadding(0, dp(3), 0, 0)
        })
        card.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(TextView(this).apply {
            text = "›"; textSize = 28f; setTextColor(muted)
        })
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        })
    }

    private fun renderChoices(title: String, options: Array<String>, selected: String, onSelect: (String) -> Unit) {
        page = title
        renderBase(title, "ВЫБЕРИТЕ ОДИН ВАРИАНТ")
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
                text = option; textSize = 15f
                setTextColor(ink); typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(this).apply {
                text = if (isSelected) "●" else "○"
                textSize = 20f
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
