package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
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
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class Site(val name: String, val host: String)
data class Result(val ping: Long?, val reachable: Boolean)

class MainActivity : Activity() {
    private val sites = listOf(
        Site("YouTube", "www.youtube.com"),
        Site("Google", "www.google.com"),
        Site("Telegram", "telegram.org"),
        Site("Discord", "discord.com"),
        Site("Twitch", "www.twitch.tv"),
        Site("WhatsApp", "www.whatsapp.com"),
        Site("Instagram", "www.instagram.com"),
        Site("ChatGPT", "chatgpt.com"),
        Site("Claude", "claude.ai")
    )
    private val executor = Executors.newFixedThreadPool(9)
    private val timeoutExecutor = Executors.newSingleThreadScheduledExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val rows = mutableMapOf<String, TextView>()
    private val serviceStates = mutableMapOf<String, TextView>()
    private val statusMarks = mutableMapOf<String, TextView>()
    private val dots = mutableMapOf<String, View>()
    private var running = false
    private var vpnCallbackRegistered = false

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var refreshAction: View
    private lateinit var connectionTitle: TextView
    private lateinit var connectionSubtitle: TextView
    private lateinit var vpnStatus: TextView

    private val green = SiteCheckUi.green
    private val yellow = Color.rgb(255, 197, 87)
    private val red = Color.rgb(255, 105, 125)
    private val muted = SiteCheckUi.muted

    private val vpnNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { main.post { updateNetworkSummary() } }
        override fun onLost(network: Network) { main.post { updateNetworkSummary() } }
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            main.post { updateNetworkSummary() }
        }
    }

    private val autoRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (AppSettings.autoRefreshEnabled(this@MainActivity) && !running) runChecks()
                main.postDelayed(this, AppSettings.intervalSeconds(this@MainActivity) * 1000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(5, 8, 24)
        window.navigationBarColor = Color.rgb(5, 8, 24)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(8))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(22), dp(8) + bars.top, dp(22), dp(8) + bars.bottom)
            insets
        }

        root.addView(buildHeader(), LinearLayout.LayoutParams(-1, dp(54)))
        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(8))
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(18))
        }
        scroll.addView(content)
        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(SiteCheckUi.purple, green)
            setOnRefreshListener {
                if (running) isRefreshing = false else runChecks()
            }
            addView(scroll, -1, -1)
        }
        root.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buildBottomNavigation(), LinearLayout.LayoutParams(-1, dp(68)))

        content.addView(buildConnectionCard(), LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(20)
        })
        content.addView(buildFeatureGrid(), LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(22)
        })
        val servicesHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        servicesHeader.addView(SiteCheckUi.label(this, "Популярные сервисы", 18f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        servicesHeader.addView(SiteCheckUi.label(this, "↻ Обновить", 12f, SiteCheckUi.purple, true, Gravity.CENTER).apply {
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = SiteCheckUi.pill(this@MainActivity, true)
            isClickable = true
            setOnClickListener { runChecks() }
        })
        content.addView(servicesHeader)
        sites.forEach { site -> addServiceRow(site, content) }

        setContentView(AppSettings.withWallpaper(this, root))
        updateNetworkSummary()
        runChecks()
    }

    private fun buildFeatureGrid(): View {
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun tile(icon: String, title: String, action: () -> Unit): View =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(10), dp(12))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.argb(225, 86, 24, 150), Color.argb(220, 27, 13, 58))
                ).apply {
                    cornerRadius = dp(19).toFloat()
                    setStroke(dp(1), Color.argb(210, 190, 91, 255))
                }
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                addView(SiteCheckUi.label(this@MainActivity, icon, 27f, Color.rgb(239, 196, 255), true, Gravity.CENTER),
                    LinearLayout.LayoutParams(dp(42), dp(42)))
                addView(SiteCheckUi.label(this@MainActivity, title, 13f, Color.WHITE, true),
                    LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
            }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(tile("∿", "Проверка сервисов") { runChecks() },
            LinearLayout.LayoutParams(0, dp(68), 1f).apply { rightMargin = dp(6) })
        row1.addView(tile("◎", "Страны и серверы") { openCountries() },
            LinearLayout.LayoutParams(0, dp(68), 1f).apply { leftMargin = dp(6) })
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(tile("⬡", "VPN\nДиагностика") { openDiagnostics() },
            LinearLayout.LayoutParams(0, dp(68), 1f).apply { rightMargin = dp(6) })
        row2.addView(tile("▦", "Доп. сервисы") {
            AlertDialog.Builder(this).setTitle("Дополнительные сервисы")
                .setMessage("Полный список доступен ниже на главном экране. Прокрутите список сервисов.")
                .setPositiveButton("Понятно", null).show()
        }, LinearLayout.LayoutParams(0, dp(68), 1f).apply { leftMargin = dp(6) })
        grid.addView(row1)
        grid.addView(row2, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        return grid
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
                if (selected) background = SiteCheckUi.pill(this@MainActivity, true)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                addView(SiteCheckUi.label(this@MainActivity, icon, 23f,
                    if (selected) Color.WHITE else SiteCheckUi.muted, true, Gravity.CENTER))
                addView(SiteCheckUi.label(this@MainActivity, title, 10f,
                    if (selected) Color.WHITE else SiteCheckUi.muted, selected, Gravity.CENTER))
            }
        bar.addView(item("⌂", "Главная", true) { }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("◎", "Страны", false) { openCountries() }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item("⚙", "Настройки", false) { openSettings() }, LinearLayout.LayoutParams(0, -1, 1f))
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
            contentDescription = "SiteCheck"
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(SiteCheckUi.label(this@MainActivity, "SiteCheck 2.0.0", 21f, Color.WHITE, true))
            addView(SiteCheckUi.label(this@MainActivity, "Диагностика сети и сервисов", 10f, muted).apply {
                setPadding(0, dp(1), 0, 0)
            })
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(headerAction(R.drawable.ic_info_ref, "О приложении") { showAboutDialog() })
        refreshAction = headerAction(R.drawable.ic_refresh_ref, "Обновить проверки") { runChecks() }
        header.addView(refreshAction)
        val menu = headerAction(R.drawable.ic_more_ref, "Дополнительное меню") { }
        menu.setOnClickListener { showOverflow(menu) }
        header.addView(menu)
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

    private fun showOverflow(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add("Настройки").setOnMenuItemClickListener { openSettings(); true }
            menu.add("VPN-диагностика").setOnMenuItemClickListener { openDiagnostics(); true }
            menu.add("О приложении").setOnMenuItemClickListener { showAboutDialog(); true }
            menu.add("Проверить обновления").setOnMenuItemClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java).putExtra("open_updates", true))
                true
            }
            show()
        }
    }

    private fun buildConnectionCard(): View {
        // The reference hero floats directly over the scenic wallpaper: no outer card.
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(24), 0, dp(8))
        }
        val wifi = ImageView(this).apply {
            setImageResource(R.drawable.ic_wifi_status_ref)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Состояние Wi-Fi"
        }
        card.addView(wifi, LinearLayout.LayoutParams(dp(104), dp(104)))
        connectionTitle = SiteCheckUi.label(this, "Интернет работает", 21f, green, true, Gravity.CENTER)
        card.addView(connectionTitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = -dp(6) })
        connectionSubtitle = SiteCheckUi.label(this, "Подключение определяется", 13f, muted, false, Gravity.CENTER)
        card.addView(connectionSubtitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        vpnStatus = SiteCheckUi.label(this, "◈ VPN: проверяется", 13f, green, true, Gravity.CENTER)
        card.addView(vpnStatus, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        return card
    }

    private fun addServiceRow(site: Site, parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = SiteCheckUi.softPanel(this@MainActivity, 17)
        }
        val iconResource = siteIconResource(site)
        if (iconResource != 0) {
            val icon = ImageView(this).apply {
                setImageResource(iconResource)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = site.name
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(9) })
        } else {
            val icon = SiteCheckUi.label(this, "T", 20f, Color.WHITE, true, Gravity.CENTER).apply {
                background = GradientDrawable().apply {
                    setColor(Color.rgb(100, 54, 199))
                    cornerRadius = dp(12).toFloat()
                }
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)).apply { rightMargin = dp(9) })
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        labels.addView(SiteCheckUi.label(this, site.name, 14f, Color.WHITE, true))
        val status = SiteCheckUi.label(this, "Проверка…", 11f, muted)
        labels.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val mark = SiteCheckUi.label(this, "✓", 14f, Color.WHITE, true, Gravity.CENTER).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(180, 17, 119, 72))
                setStroke(dp(1), Color.argb(180, 57, 242, 165))
            }
        }
        row.addView(mark, LinearLayout.LayoutParams(dp(25), dp(25)).apply { rightMargin = dp(7) })
        val ping = SiteCheckUi.label(this, "— мс", 14f, green, true, Gravity.END or Gravity.CENTER_VERTICAL)
        row.addView(ping)
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(6) })
        rows[site.host] = ping
        serviceStates[site.host] = status
        statusMarks[site.host] = mark
    }

    private fun siteIconResource(site: Site): Int = when (site.host) {
        "www.youtube.com" -> R.drawable.ic_youtube_ref
        "www.google.com" -> R.drawable.ic_google_ref
        "telegram.org" -> R.drawable.ic_telegram_ref
        "discord.com" -> R.drawable.ic_discord_ref
        "www.twitch.tv" -> R.drawable.ic_twitch_ref
        "www.whatsapp.com" -> R.drawable.ic_whatsapp_ref
        "www.instagram.com" -> R.drawable.ic_instagram_ref
        "chatgpt.com" -> R.drawable.ic_chatgpt_ref
        "claude.ai" -> R.drawable.ic_claude_ref
        else -> 0
    }

    private fun updateNetworkSummary() {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val validated = hasInternet && (caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true || rows.values.any { Regex("^\\\\d+ мс$").matches(it.text.toString()) })
        connectionTitle.text = AppText.t(this, if (validated) "Интернет работает" else "Нет подтверждённого доступа")
        connectionTitle.setTextColor(if (validated) green else yellow)
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Мобильная сеть"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "VPN"
            else -> "Сеть не определена"
        }
        connectionSubtitle.text = AppText.t(this, "Подключение: $transport")
        val vpn = cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true } ||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        vpnStatus.text = "◈ " + AppText.t(this, if (vpn) "VPN: Активен" else "VPN: Не активен")
        vpnStatus.setTextColor(if (vpn) green else muted)
    }

    private fun openCountries() = startActivity(Intent(this, CountryPingActivity::class.java))
    private fun openDiagnostics() = startActivity(Intent(this, VpnDiagnosticsActivity::class.java))
    private fun openSettings() = startActivityForResult(Intent(this, SettingsActivity::class.java), 41)

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) recreate()
    }

    override fun onStart() {
        super.onStart()
        registerVpnNetworkListener()
    }

    override fun onStop() {
        main.removeCallbacks(autoRefresh)
        unregisterVpnNetworkListener()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        updateNetworkSummary()
        main.removeCallbacks(autoRefresh)
        main.postDelayed(autoRefresh, AppSettings.intervalSeconds(this) * 1000L)
    }

    private fun registerVpnNetworkListener() {
        if (vpnCallbackRegistered) return
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        try {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            cm.registerNetworkCallback(request, vpnNetworkCallback)
            vpnCallbackRegistered = true
        } catch (_: Exception) { }
    }

    private fun unregisterVpnNetworkListener() {
        if (!vpnCallbackRegistered) return
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        try { cm.unregisterNetworkCallback(vpnNetworkCallback) } catch (_: Exception) { }
        vpnCallbackRegistered = false
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(this)
            .setTitle("О приложении SiteCheck")
            .setMessage(
                "SiteCheck проверяет доступность популярных сайтов, измеряет время до первого HTTPS-ответа и показывает состояние VPN-маршрута Android.\n\n" +
                    "Измерения в миллисекундах являются временем сетевого ответа, а не классическим ICMP ping. На них влияют DNS, VPN, CDN и маршрут провайдера.\n\nBY LAPAT"
            )
            .setPositiveButton("Понятно", null)
            .setNeutralButton("Настройки") { _, _ -> openSettings() }
            .show()
    }

    private fun runChecks() {
        if (running) return
        running = true
        refreshAction.isEnabled = false
        refreshAction.alpha = 0.45f
        rows.keys.forEach { host ->
            rows[host]?.apply { text = "— мс"; setTextColor(yellow) }
            serviceStates[host]?.apply { text = "Проверка…"; setTextColor(yellow) }
            statusMarks[host]?.apply { text = "…"; background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.argb(180, 130, 100, 40)) } }
        }
        val pending = AtomicInteger(sites.size)
        sites.forEach { site ->
            val completed = AtomicBoolean(false)
            lateinit var worker: Future<*>
            val timeout = timeoutExecutor.schedule({
                main.post {
                    if (completed.compareAndSet(false, true)) {
                        worker.cancel(true)
                        showResult(site.host, Result(null, false))
                        finishOneCheck(pending)
                    }
                }
            }, 15, TimeUnit.SECONDS)
            worker = executor.submit {
                val result = check(site.host)
                main.post {
                    if (isFinishing || isDestroyed) return@post
                    if (completed.compareAndSet(false, true)) {
                        timeout.cancel(false)
                        showResult(site.host, result)
                        finishOneCheck(pending)
                    }
                }
            }
        }
    }

    private fun finishOneCheck(pending: AtomicInteger) {
        if (pending.decrementAndGet() == 0) {
            running = false
            refreshAction.isEnabled = true
            refreshAction.alpha = 1f
            swipeRefresh.isRefreshing = false
            updateNetworkSummary()
        }
    }

    private fun check(host: String): Result {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://$host/").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 11000
                readTimeout = 11000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("User-Agent", "SiteCheck-Android/2.0")
                setRequestProperty("Accept", "text/html,*/*")
            }
            val start = System.nanoTime()
            connection.connect()
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            stream?.use { it.read(ByteArray(256)) }
            val elapsed = (System.nanoTime() - start) / 1_000_000
            Result(elapsed, code in 200..499)
        } catch (_: Exception) {
            Result(null, false)
        } finally {
            connection?.disconnect()
        }
    }

    private fun showResult(host: String, result: Result) {
        val reachable = result.reachable && result.ping != null
        val color = if (reachable) green else red
        rows[host]?.apply {
            text = if (reachable) "${result.ping} мс" else AppText.t(this@MainActivity, "Нет связи")
            setTextColor(color)
        }
        serviceStates[host]?.apply {
            text = AppText.t(this@MainActivity, if (reachable) "Доступен" else "Недоступен")
            setTextColor(color)
        }
        statusMarks[host]?.apply {
            text = if (reachable) "✓" else "×"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(185, if (reachable) 13 else 153, if (reachable) 125 else 37, if (reachable) 77 else 55))
                setStroke(dp(1), color)
            }
        }
    }

    private fun dp(value: Int): Int = UiScale.dp(resources, value)

    override fun onDestroy() {
        main.removeCallbacks(autoRefresh)
        executor.shutdownNow()
        timeoutExecutor.shutdownNow()
        super.onDestroy()
    }
}
