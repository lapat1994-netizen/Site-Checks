package com.sitecheck.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private data class RegionServer(val flag: String, val country: String, val region: String, val host: String)

class CountryPingActivity : Activity() {
    private val servers = listOf(
        RegionServer("🇸🇪", "Швеция", "Стокгольм / Северная Европа", "ec2.eu-north-1.amazonaws.com"),
        RegionServer("🇩🇪", "Германия", "Франкфурт", "ec2.eu-central-1.amazonaws.com"),
        RegionServer("🇫🇷", "Франция", "Париж", "ec2.eu-west-3.amazonaws.com"),
        RegionServer("🇬🇧", "Великобритания", "Лондон", "ec2.eu-west-2.amazonaws.com"),
        RegionServer("🇮🇪", "Ирландия", "Дублин", "ec2.eu-west-1.amazonaws.com"),
        RegionServer("🇺🇸", "США", "Северная Вирджиния", "ec2.us-east-1.amazonaws.com"),
        RegionServer("🇨🇦", "Канада", "Центральный регион", "ec2.ca-central-1.amazonaws.com"),
        RegionServer("🇧🇷", "Бразилия", "Сан-Паулу", "ec2.sa-east-1.amazonaws.com"),
        RegionServer("🇸🇬", "Сингапур", "Сингапур", "ec2.ap-southeast-1.amazonaws.com"),
        RegionServer("🇯🇵", "Япония", "Токио", "ec2.ap-northeast-1.amazonaws.com"),
        RegionServer("🇰🇷", "Южная Корея", "Сеул", "ec2.ap-northeast-2.amazonaws.com"),
        RegionServer("🇮🇳", "Индия", "Мумбаи", "ec2.ap-south-1.amazonaws.com"),
        RegionServer("🇦🇺", "Австралия", "Сидней", "ec2.ap-southeast-2.amazonaws.com")
    )

    private val executor = Executors.newFixedThreadPool(6)
    private val main = Handler(Looper.getMainLooper())
    private val green = Color.rgb(53, 213, 138)
    private val yellow = Color.rgb(235, 187, 80)
    private val red = Color.rgb(241, 109, 131)
    private val muted = Color.rgb(166, 179, 202)
    private val values = mutableMapOf<String, TextView>()
    private val cards = mutableMapOf<String, android.view.View>()
    private lateinit var serverList: LinearLayout
    private val dots = mutableMapOf<String, android.view.View>()
    private lateinit var checkButton: Button
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private var running = false
    private val refreshIntervalMs: Long get() = AppSettings.intervalSeconds(this) * 1000L
    private val periodicRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (!running) runChecks()
                main.postDelayed(this, refreshIntervalMs)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(16, 21, 34)
        window.navigationBarColor = Color.rgb(16, 21, 34)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                AppSettings.background(this@CountryPingActivity)
            )
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(18), dp(18) + systemBars.top, dp(18), dp(14) + systemBars.bottom)
            insets
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = UiScale.sp(resources, 36f)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, dp(12), 0)
            setOnClickListener { finish() }
        }
        top.addView(back, LinearLayout.LayoutParams(dp(42), dp(48)))
        val title = TextView(this).apply {
            text = "Серверы стран мира"
            textSize = UiScale.sp(resources, 23f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        top.addView(title)
        root.addView(top)

        val subtitle = TextView(this).apply {
            text = "Задержка до региональных серверов"
            textSize = UiScale.sp(resources, 13f)
            setTextColor(muted)
            setPadding(dp(42), 0, 0, dp(14))
        }
        root.addView(subtitle)

        checkButton = Button(this).apply {
            text = "Проверить все серверы"
            isAllCaps = false
            textSize = UiScale.sp(resources, 15f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                AppSettings.accent(this@CountryPingActivity)
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), AppSettings.accent(this@CountryPingActivity)[0])
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(54)
            stateListAnimator = null
            setOnClickListener { runChecks() }
        }
        root.addView(checkButton)

        val legend = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(12), dp(4), dp(8))
        }
        fun addLegendItem(label: String, color: Int) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val marker = android.view.View(this@CountryPingActivity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                }
            }
            item.addView(marker, LinearLayout.LayoutParams(dp(9), dp(9)).apply { rightMargin = dp(5) })
            item.addView(TextView(this@CountryPingActivity).apply {
                text = label
                textSize = UiScale.sp(resources, 10f)
                setTextColor(muted)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            })
            legend.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addLegendItem("Быстро", green)
        addLegendItem("Средне", yellow)
        addLegendItem("Медленно", red)
        root.addView(legend)

        val scroll = ScrollView(this)
        serverList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(serverList)
        servers.forEach { server ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(9), dp(7), dp(9), dp(7))
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    AppSettings.cards(this@CountryPingActivity)
                ).apply {
                    cornerRadius = dp(17).toFloat()
                    setStroke(dp(1), Color.rgb(54, 57, 82))
                }
            }
            val flag = TextView(this).apply {
                text = server.flag
                textSize = UiScale.sp(resources, 24f)
                gravity = Gravity.CENTER
            }
            card.addView(flag, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(8) })

            val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val country = TextView(this).apply {
                text = server.country
                textSize = UiScale.sp(resources, 14f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(Color.WHITE)
            }
            val region = TextView(this).apply {
                text = server.region
                textSize = UiScale.sp(resources, 11f)
                setTextColor(muted)
            }
            names.addView(country)
            names.addView(region)
            card.addView(names, LinearLayout.LayoutParams(0, -2, 1f))

            val dot = android.view.View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(muted)
                }
            }
            card.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(7) })

            val value = TextView(this).apply {
                text = "— мс"
                textSize = UiScale.sp(resources, 14f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(muted)
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            card.addView(value)
            values[server.host] = value
            dots[server.host] = dot
            cards[server.host] = card
            serverList.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(4) })
        }

        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(green, yellow, red)
            setOnRefreshListener {
                if (running) isRefreshing = false else runChecks()
            }
            addView(scroll, -1, -1)
        }
        root.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))
        val note = TextView(this).apply {
            text = "Измеряется время TCP-подключения к HTTPS-порту регионального узла AWS. Это ориентировочная задержка, не ICMP ping; фактическое размещение и маршрут зависят от провайдера и VPN."
            textSize = UiScale.sp(resources, 10f)
            setTextColor(muted)
            setPadding(dp(4), dp(8), dp(4), 0)
        }
        root.addView(note)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        runChecks()
        main.removeCallbacks(periodicRefresh)
        main.postDelayed(periodicRefresh, refreshIntervalMs)
    }

    override fun onPause() {
        main.removeCallbacks(periodicRefresh)
        super.onPause()
    }

    private fun runChecks() {
        if (running) return
        running = true
        checkButton.isEnabled = false
        checkButton.text = "Проверка..."
        servers.forEach { server ->
            values[server.host]?.apply {
                text = "Проверка"
                setTextColor(yellow)
            }
            setDot(server.host, yellow)
            executor.execute {
                val result = measure(server.host)
                main.post {
                    if (isFinishing || isDestroyed) return@post
                    val (label, color) = if (result == null) {
                        "Нет связи" to red
                    } else {
                        "$result мс" to when {
                            result < 100 -> green
                            result < 250 -> yellow
                            else -> red
                        }
                    }
                    values[server.host]?.apply {
                        text = label
                        setTextColor(color)
                    }
                    setDot(server.host, color)
                    if (servers.all { values[it.host]?.text != "Проверка" }) {
                        running = false
                        checkButton.isEnabled = true
                        checkButton.text = "Проверить снова"
                        swipeRefresh.isRefreshing = false
                        sortServersByPing()
                    }
                }
            }
        }
    }

    private fun sortServersByPing() {
        val sorted = servers.sortedWith(
            compareBy<RegionServer> { server ->
                values[server.host]?.text?.toString()?.removeSuffix(" мс")?.toLongOrNull() ?: Long.MAX_VALUE
            }.thenBy { it.country }
        )
        serverList.removeAllViews()
        sorted.forEach { server ->
            cards[server.host]?.let { card ->
                serverList.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(6)
                })
            }
        }
    }
    private fun measure(host: String): Long? {
        val start = System.nanoTime()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, 443), 4000)
            }
            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        } catch (_: Exception) {
            null
        }
    }

    private fun setDot(host: String, color: Int) {
        dots[host]?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)

    override fun onDestroy() {
        main.removeCallbacks(periodicRefresh)
        executor.shutdownNow()
        super.onDestroy()
    }
}
