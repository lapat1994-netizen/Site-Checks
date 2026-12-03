package com.sitecheck.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SupportActivity : Activity() {
    private val paymentUrl = "https://t.tb.ru/pm_short/z3bQdekACo"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val bg = Color.rgb(9, 13, 24)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 11, 21), Color.rgb(18, 22, 39), bg)
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(22), dp(20) + bars.top, dp(22), dp(20) + bars.bottom)
            insets
        }

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(18), 0, dp(18))
        }
        scroll.addView(body)

        body.addView(TextView(this).apply {
            text = "❤️"
            textSize = UiScale.sp(resources, 48f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, -2))

        body.addView(TextView(this).apply {
            text = "Поддержать SiteCheck"
            textSize = UiScale.sp(resources, 27f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.rgb(226, 233, 245))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(10))
        })

        body.addView(TextView(this).apply {
            text = "SiteCheck развивается благодаря интересу пользователей. Если приложение оказалось полезным, вы можете добровольно поддержать его дальнейшую разработку.\n\nВаша поддержка помогает исправлять ошибки, улучшать приложение и добавлять новые возможности."
            textSize = UiScale.sp(resources, 16f)
            setTextColor(Color.rgb(164, 174, 195))
            gravity = Gravity.CENTER
            setLineSpacing(dp(5).toFloat(), 1f)
            setPadding(dp(4), dp(8), dp(4), dp(24))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(28, 27, 43))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.rgb(105, 48, 70))
            }
        }
        card.addView(TextView(this).apply {
            text = "ПЕРЕВОД ЧЕРЕЗ Т-БАНК"
            textSize = UiScale.sp(resources, 13f)
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-bold", Typeface.BOLD)
            setTextColor(Color.rgb(255, 143, 157))
            gravity = Gravity.CENTER
        })

        card.addView(Button(this).apply {
            text = "❤️  ПОДДЕРЖАТЬ ПРОЕКТ"
            isAllCaps = false
            textSize = UiScale.sp(resources, 17f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(255, 67, 91), Color.rgb(178, 0, 48))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(255, 130, 145))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
            minHeight = dp(62)
            elevation = dp(6).toFloat()
            stateListAnimator = null
            setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paymentUrl)))
                } catch (_: Exception) {
                    Toast.makeText(this@SupportActivity, "Не удалось открыть ссылку", Toast.LENGTH_LONG).show()
                }
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })

        card.addView(TextView(this).apply {
            text = "Откроется платёжная ссылка Т-Банка."
            textSize = UiScale.sp(resources, 12f)
            setTextColor(Color.rgb(164, 174, 195))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        body.addView(card, LinearLayout.LayoutParams(-1, -2))

        body.addView(TextView(this).apply {
            text = "Спасибо, что помогаете SiteCheck развиваться!"
            textSize = UiScale.sp(resources, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(226, 233, 245))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(24), dp(12), dp(12))
        })

        body.addView(Button(this).apply {
            text = "←  Назад"
            isAllCaps = false
            textSize = UiScale.sp(resources, 15f)
            setTextColor(Color.rgb(226, 233, 245))
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(24, 31, 49))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(70, 82, 112))
            }
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(24) })

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)
}
