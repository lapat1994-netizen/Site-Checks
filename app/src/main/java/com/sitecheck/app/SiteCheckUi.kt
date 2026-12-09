package com.sitecheck.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object SiteCheckUi {
    val ink = Color.rgb(246, 245, 255)
    val muted = Color.rgb(188, 190, 211)
    val green = Color.rgb(52, 235, 153)
    val purple = Color.rgb(188, 108, 255)

    fun dp(context: Context, value: Int): Int = UiScale.dp(context.resources, value)
    fun sp(context: Context, value: Float): Float = UiScale.sp(context.resources, value)

    fun panel(context: Context, radius: Int = 20): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(216, 8, 14, 31), Color.argb(222, 11, 13, 30))
        ).apply {
            cornerRadius = dp(context, radius).toFloat()
            setStroke(dp(context, 1), Color.argb(175, 130, 91, 196))
        }

    fun softPanel(context: Context, radius: Int = 18): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(198, 37, 20, 59), Color.argb(218, 8, 12, 30))
        ).apply {
            cornerRadius = dp(context, radius).toFloat()
            setStroke(dp(context, 1), Color.argb(150, 151, 105, 211))
        }

    fun pill(context: Context, selected: Boolean): GradientDrawable =
        if (selected) GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(AppSettings.accent(context)[0], AppSettings.accent(context)[1])
        ).apply {
            cornerRadius = dp(context, 24).toFloat()
            setStroke(dp(context, 1), Color.argb(230, 224, 185, 255))
        } else GradientDrawable().apply {
            setColor(Color.argb(160, 12, 16, 34))
            cornerRadius = dp(context, 24).toFloat()
            setStroke(dp(context, 1), Color.argb(130, 123, 108, 156))
        }

    fun label(
        context: Context,
        value: CharSequence,
        size: Float,
        color: Int = ink,
        bold: Boolean = false,
        gravity: Int = Gravity.START
    ): TextView = TextView(context).apply {
        text = AppText.t(context, value.toString())
        textSize = sp(context, size)
        setTextColor(color)
        this.gravity = gravity
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        includeFontPadding = true
    }

    fun addTopTabs(
        context: Context,
        parent: LinearLayout,
        selected: String,
        onSelect: (String) -> Unit
    ) {
        val tabs = listOf(
            Triple("Сайты", R.drawable.ic_wifi_ref, "Сайты"),
            Triple("Страны", R.drawable.ic_globe_ref, "Страны"),
            Triple("Диагностика", R.drawable.ic_shield_ref, "Диагностика")
        )
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        tabs.forEach { (title, iconRes, labelText) ->
            val selectedTab = title == selected
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = pill(context, selectedTab)
                isClickable = true
                isFocusable = true
                setPadding(dp(context, 5), 0, dp(context, 5), 0)
                minimumHeight = dp(context, 40)
                contentDescription = "tab:$title"
                setOnClickListener { onSelect(title) }
            }
            val icon = android.widget.ImageView(context).apply {
                setImageResource(iconRes)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                alpha = if (selectedTab) 1f else 0.88f
            }
            item.addView(icon, LinearLayout.LayoutParams(dp(context, 18), dp(context, 18)))
            item.addView(label(
                context,
                AppText.t(context, labelText),
                12f,
                if (selectedTab) Color.WHITE else Color.rgb(225, 222, 240),
                selectedTab
            ), LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(context, 5) })
            row.addView(item, LinearLayout.LayoutParams(0, dp(context, 40), 1f).apply {
                if (title != tabs.first().first) leftMargin = dp(context, 5)
                if (title != tabs.last().first) rightMargin = dp(context, 5)
            })
        }
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(context, 44)).apply {
            topMargin = dp(context, 5)
            bottomMargin = dp(context, 9)
        })
    }

    fun divider(context: Context): View = View(context).apply {
        setBackgroundColor(Color.argb(90, 158, 133, 198))
    }
}
