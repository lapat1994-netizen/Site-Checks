package com.sitecheck.app

import android.content.res.Resources
import kotlin.math.min

object UiScale {
    private fun factor(resources: Resources): Float {
        val widthDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        return (widthDp / 393f).coerceIn(0.84f, 1.0f)
    }

    fun dp(resources: Resources, value: Int): Int =
        (value * resources.displayMetrics.density * factor(resources)).toInt()

    fun sp(resources: Resources, value: Float): Float {
        val fontScale = resources.configuration.fontScale.coerceAtMost(1.10f)
        return value * factor(resources) * fontScale
    }
}