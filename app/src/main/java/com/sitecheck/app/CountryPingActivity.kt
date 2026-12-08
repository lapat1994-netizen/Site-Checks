package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private data class RegionServer(
    val flag: String,
    val country: String,
    val region: String,
    val host: String
)

class CountryPingActivity : Activity() {
    private val servers = listOf(
        RegionServer("🇩🇪", "Германия", "Франкфурт", "ec2.eu-central-1.amazonaws.com"),
        RegionServer("🇳🇱", "Нидерланды", "Амстердам", "www.amsterdam.nl"),
        RegionServer("🇺🇸", "США", "Нью-Йорк", "www.nyc.gov"),
        RegionServer("🇬🇧", "Великобритания", "Лондон", "ec2.eu-west-2.amazonaws.com"),
        RegionServer("🇹🇷", "Турция", "Стамбул", "www.turkiye.gov.tr"),
        RegionServer("🇸🇬", "Сингапур", "Сингапур", "ec2.ap-southeast-1.amazonaws.com")
    )
    private val executor = Executors.newFixedThreadPool(6)
    private val main = Handler(Looper.getMainLooper())
    private val values = mutableMapOf<String, TextView>()
    private val dots = mutableMapOf<String, SignalBars>()
    private val cards = mutableMapOf<String, View>()
    private lateinit var serverList: LinearLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var refreshAction: View
    private var running = false
    private val green = SiteCheckUi.green
    private val yellow = Color.rgb(255, 197, 87)
    private val red = Color.rgb(255, 105, 125)
    private val muted = SiteCheckUi.muted

    private val periodicRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (AppSettings.autoRefreshEnabled(this@CountryPingActivity) && !running) runChecks()
                main.postDelayed(this, AppSettings.intervalSeconds(this@CountryPingActivity) * 1000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(5, 8, 24)
        window.navigationBarColor = Color.rgb(5, 8, 24)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(8))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(22), dp(8) + bars.top, dp(22), dp(8) + bars.bottom)
            insets
        }
        root.addView(buildHeader(), LinearLayout.LayoutParams(-1, dp(58)))
        // The reference uses a dedicated page title, not a second tab strip.
        val intro = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        intro.addView(SiteCheckUi.label(this, "Страны и серверы", 22f, Color.WHITE, true))
        intro.addView(SiteCheckUi.label(this, "Пинг, доступность и выбор серверов", 12f, muted).apply {
            setPadding(0, dp(3), 0, dp(14))
        })
        root.addView(intro)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
        }
        serverList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(3), 0, dp(8))
        }
        scroll.addView(serverList)
        servers.forEach { server ->
            val card = buildServerCard(server)
            cards[server.host] = card
            serverList.addView(card, LinearLayout.LayoutParams(-1, dp(64)).apply {
                bottomMargin = dp(7)
            })
        }

        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(SiteCheckUi.purple, green)
            setOnRefreshListener {
                if (running) isRefreshing = false else runChecks()
            }
            addView(scroll, -1, -1)
        }
        root.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buildBottomNavigation(), LinearLayout.LayoutParams(-1, dp(68)))
        setContentView(AppSettings.withWallpaper(this, root))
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
                if (selected) background = SiteCheckUi.pill(this@CountryPingActivity, true)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                addView(SiteCheckUi.label(this@CountryPingActivity, icon, 23f,
                    if (selected) Color.WHITE else muted, true, Gravity.CENTER))
                addView(SiteCheckUi.label(this@CountryPingActivity, title, 10f,
                    if (selected) Color.WHITE else muted, selected, Gravity.CENTER))
            }
        bar.addView(item("⌂", "Главная", false) { finish() }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("◎", "Страны", true) { }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("⚙", "Настройки", false) {
            startActivityForResult(Intent(this, SettingsActivity::class.java), 41)
        }, LinearLayout.LayoutParams(0, -1, 1f))
        return bar
    }

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = ImageView(this).apply {
            setImageResource(R.drawable.ic_header_globe_ref)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        header.addView(SiteCheckUi.label(this, "SiteCheck", 20f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(headerAction(R.drawable.ic_info_ref, "О проверке стран") { showAbout() })
        refreshAction = headerAction(R.drawable.ic_refresh_ref, "Обновить проверки стран") { runChecks() }
        header.addView(refreshAction)
        val more = headerAction(R.drawable.ic_more_ref, "Дополнительное меню") { }
        more.setOnClickListener {
            PopupMenu(this, more).apply {
                menu.add("Настройки").setOnMenuItemClickListener {
                    startActivityForResult(Intent(this@CountryPingActivity, SettingsActivity::class.java), 41)
                    true
                }
                menu.add("VPN-диагностика").setOnMenuItemClickListener {
                    startActivity(Intent(this@CountryPingActivity, VpnDiagnosticsActivity::class.java)); true
                }
                show()
            }
        }
        header.addView(more)
        return header
    }

    private fun headerAction(iconRes: Int, description: String, action: () -> Unit): View =
        ImageView(this).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = description
            isClickable = true
            isFocusable = true
            setPadding(dp(7), dp(7), dp(7), dp(7))
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { leftMargin = dp(5) }
        }

    private fun buildServerCard(server: RegionServer): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = SiteCheckUi.softPanel(this@CountryPingActivity, 18)
            isClickable = true
            isFocusable = true
            setOnClickListener { showServerDetails(server) }
        }
        card.addView(SiteCheckUi.label(this, server.flag, 26f, Color.WHITE, false, Gravity.CENTER),
            LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(9) })
        val names = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        names.addView(SiteCheckUi.label(this, server.country, 15f, Color.WHITE, true))
        names.addView(SiteCheckUi.label(this, server.region, 11f, muted).apply {
            setPadding(0, dp(2), 0, 0)
        })
        card.addView(names, LinearLayout.LayoutParams(0, -2, 1f))
        val signal = SignalBars(this)
        card.addView(signal, LinearLayout.LayoutParams(dp(42), dp(24)).apply { rightMargin = dp(5) })
        val value = SiteCheckUi.label(this, "— мс", 14f, muted, true, Gravity.END or Gravity.CENTER_VERTICAL)
        card.addView(value, LinearLayout.LayoutParams(dp(64), -2))
        values[server.host] = value
        dots[server.host] = signal
        return card
    }

    private fun showServerDetails(server: RegionServer) {
        val latency = values[server.host]?.text?.toString() ?: "—"
        AlertDialog.Builder(this)
            .setTitle("${server.flag}  ${server.country}")
            .setMessage(
                "Регион: ${server.region}\nУзел проверки: ${server.host}\nТекущий результат: $latency\n\nИзмеряется TCP-подключение к HTTPS-порту 443. Это не гарантирует, что сам узел физически расположен в указанном городе."
            )
            .setPositiveButton("Проверить ещё раз") { _, _ -> runSingleCheck(server) }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showAbout() {
        AlertDialog.Builder(this)
            .setTitle("О проверке стран")
            .setMessage("SiteCheck измеряет время установки TCP-соединения с HTTPS-узлом. Это полезная оценка задержки, но не ICMP ping и не подтверждение географического расположения сервера.")
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun runChecks() {
        if (running) return
        running = true
        refreshAction.isEnabled = false
        refreshAction.alpha = 0.45f
        servers.forEach { server ->
            values[server.host]?.apply { text = AppText.t(this@CountryPingActivity, "Проверка"); setTextColor(yellow) }
            setSignal(server.host, yellow, false)
        }
        val pending = AtomicInteger(servers.size)
        servers.forEach { server ->
            executor.execute {
                val result = measure(server.host)
                main.post {
                    if (isFinishing || isDestroyed) return@post
                    applyResult(server.host, result)
                    if (pending.decrementAndGet() == 0) {
                        running = false
                        refreshAction.isEnabled = true
                        refreshAction.alpha = 1f
                        swipeRefresh.isRefreshing = false
                    }
                }
            }
        }
    }

    private fun runSingleCheck(server: RegionServer) {
        values[server.host]?.apply { text = "Проверка"; setTextColor(yellow) }
        setSignal(server.host, yellow, false)
        executor.execute {
            val result = measure(server.host)
            main.post {
                if (!isFinishing && !isDestroyed) applyResult(server.host, result)
            }
        }
    }

    private fun applyResult(host: String, result: Long?) {
        // Reachable regional nodes use the reference green state; failures are red.
        val color = if (result == null) red else green
        values[host]?.apply {
            text = result?.let { "$it мс" } ?: AppText.t(this@CountryPingActivity, "Нет связи")
            setTextColor(color)
        }
        setSignal(host, color, result != null)
    }

    private fun setSignal(host: String, color: Int, available: Boolean) {
        dots[host]?.setState(color, available)
    }

    private inner class SignalBars(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var barColor = green
        private var available = false

        fun setState(color: Int, isAvailable: Boolean) {
            barColor = color
            available = isAvailable
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            paint.color = barColor
            val barWidth = dp(4).toFloat()
            val gap = dp(4).toFloat()
            val heights = intArrayOf(7, 11, 16, 21)
            val total = barWidth * 4 + gap * 3
            val start = (width - total) / 2f
            val bottom = height - dp(2).toFloat()
            for (i in heights.indices) {
                val h = dp(heights[i]).toFloat()
                val left = start + i * (barWidth + gap)
                val top = bottom - h
                paint.alpha = if (available || i < 3) 255 else 90
                canvas.drawRoundRect(left, top, left + barWidth, bottom, dp(1).toFloat(), dp(1).toFloat(), paint)
            }
        }
    }

    private fun measure(host: String): Long? {
        val start = System.nanoTime()
        return try {
            Socket().use { socket -> socket.connect(InetSocketAddress(host, 443), 4500) }
            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        } catch (_: Exception) {
            null
        }
    }

    override fun onResume() {
        super.onResume()
        if (!running) runChecks()
        main.removeCallbacks(periodicRefresh)
        main.postDelayed(periodicRefresh, AppSettings.intervalSeconds(this) * 1000L)
    }

    override fun onPause() {
        main.removeCallbacks(periodicRefresh)
        super.onPause()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) recreate()
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)

    override fun onDestroy() {
        main.removeCallbacks(periodicRefresh)
        executor.shutdownNow()
        super.onDestroy()
    }
}
