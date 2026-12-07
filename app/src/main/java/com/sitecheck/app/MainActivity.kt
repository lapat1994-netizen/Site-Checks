package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Network
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import java.io.File
import java.io.FileOutputStream
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.os.Handler
import android.os.Looper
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
        Site("Telegram", "telegram.org"),
        Site("Google", "www.google.com"),
        Site("WhatsApp", "www.whatsapp.com"),
        Site("Discord", "discord.com"),
        Site("Instagram", "www.instagram.com"),
        Site("ChatGPT", "chatgpt.com"),
        Site("Claude Code", "claude.ai")
    )

    private val executor = Executors.newFixedThreadPool(8)
    private val timeoutExecutor = Executors.newSingleThreadScheduledExecutor()
    private val iconExecutor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var content: LinearLayout
    private lateinit var checkButton: Button
    private lateinit var vpnStatus: TextView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private val rows = mutableMapOf<String, TextView>()
    private val dots = mutableMapOf<String, View>()
    private val iconViews = mutableMapOf<String, ImageView>()
    private var running = false
    private var vpnCallbackRegistered = false

    private val vpnNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { main.post { if (::vpnStatus.isInitialized) updateVpnStatus() } }
        override fun onLost(network: Network) { main.post { if (::vpnStatus.isInitialized) updateVpnStatus() } }
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            main.post { if (::vpnStatus.isInitialized) updateVpnStatus() }
        }
    }

    private val green = Color.rgb(53, 213, 138)
    private val yellow = Color.rgb(235, 187, 80)
    private val red = Color.rgb(241, 109, 131)
    private val muted = Color.rgb(166, 179, 202)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(20, 10, 34)
        window.navigationBarColor = Color.rgb(20, 10, 34)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(12))
            background = android.graphics.drawable.LayerDrawable(arrayOf(
                BitmapDrawable(resources, BitmapFactory.decodeResource(resources, R.drawable.sitecheck_background)),
                android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    AppSettings.background(this@MainActivity)
                ).apply { alpha = 118 }
            ))
        }

        ViewCompat.setOnApplyWindowInsetsListener(outer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(16), dp(14) + systemBars.top, dp(16), dp(12) + systemBars.bottom)
            insets
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandMark = ImageView(this).apply {
            setImageResource(R.drawable.ic_logo_png)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        brandRow.addView(brandMark, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(10) })
        val brandText = TextView(this).apply {
            val label = SpannableString("SiteCheck")
            label.setSpan(ForegroundColorSpan(Color.rgb(239, 230, 255)), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            label.setSpan(ForegroundColorSpan(Color.rgb(190, 125, 255)), 4, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text = label
            textSize = UiScale.sp(resources, 28f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.015f
        }
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, -2, 1f))
        val settingsIcon = TextView(this).apply {
            text = "⚙"
            textSize = UiScale.sp(resources, 25f)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = outlinedRoundedBackground(Color.rgb(48, 25, 76), Color.rgb(139, 76, 204), 14)
            setOnClickListener { startActivityForResult(android.content.Intent(this@MainActivity, SettingsActivity::class.java), 41) }
        }
        brandRow.addView(settingsIcon, LinearLayout.LayoutParams(dp(46), dp(42)))
        outer.addView(brandRow)

        val subtitle = TextView(this).apply {
            text = "МОНИТОРИНГ СОЕДИНЕНИЯ"
            textSize = UiScale.sp(resources, 10f)
            letterSpacing = 0.14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(151, 164, 190))
            setPadding(dp(52), dp(1), 0, dp(10))
        }
        outer.addView(subtitle)

        vpnStatus = TextView(this).apply {
            textSize = UiScale.sp(resources, 12f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(2), 0, 0, dp(4))
        }
        updateVpnStatus()

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(10))
        }
        scroll.addView(content)

        val servicesTitle = TextView(this).apply {
            text = "Связь с сервисами"
            textSize = UiScale.sp(resources, 20f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(2), dp(2), 0, dp(3))
        }
        content.addView(servicesTitle)
        val servicesHint = TextView(this).apply {
            text = "Проверка доступности популярных сервисов"
            textSize = UiScale.sp(resources, 11f)
            setTextColor(Color.rgb(164, 174, 195))
            setPadding(dp(2), 0, 0, dp(10))
        }
        content.addView(servicesHint)

        val servicesPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(8))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(58, 31, 88), Color.rgb(39, 22, 63), Color.rgb(25, 14, 43))
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.rgb(139, 76, 204))
            }
            elevation = dp(3).toFloat()
        }
        content.addView(servicesPanel, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val serviceRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        servicesPanel.addView(serviceRows)
        sites.forEach { addSiteRow(it, serviceRows) }

        checkButton = Button(this).apply {
            text = "⟳  Проверить снова"
            isAllCaps = false
            textSize = UiScale.sp(resources, 14f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(intArrayOf(Color.rgb(155, 76, 230), Color.rgb(91, 42, 150)), Color.rgb(198, 139, 255), 15)
            setPadding(dp(14), dp(3), dp(14), dp(3))
            minHeight = dp(44)
            minimumHeight = dp(44)
            elevation = dp(2).toFloat()
            stateListAnimator = null
            setOnClickListener { runChecks() }
        }
        servicesPanel.addView(checkButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        val featureRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        content.addView(featureRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        addFeatureCard(featureRow, "🌍", "Страны мира", "Пинг и доступность", true) {
            startActivity(android.content.Intent(this@MainActivity, CountryPingActivity::class.java))
        }
        addFeatureCard(featureRow, "🛡", "VPN-диагностика", "Проверка подключения", false) {
            startActivity(android.content.Intent(this@MainActivity, VpnDiagnosticsActivity::class.java))
        }

        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(Color.rgb(190, 125, 255), green)
            setOnRefreshListener { if (running) isRefreshing = false else runChecks() }
            addView(scroll, -1, -1)
        }
        outer.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))

        val footerBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val footer = TextView(this).apply {
            text = "Потяните вниз для обновления"
            textSize = UiScale.sp(resources, 10f)
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(164, 174, 195))
            setPadding(dp(8), dp(5), dp(8), dp(4))
        }
        footerBlock.addView(footer)
        val supportButton = Button(this).apply {
            text = "♥  Поддержать разработчика"
            isAllCaps = false
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(intArrayOf(Color.rgb(67, 37, 99), Color.rgb(39, 22, 61)), Color.rgb(126, 72, 184), 14)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            minHeight = dp(40)
            stateListAnimator = null
            setOnClickListener { startActivity(android.content.Intent(this@MainActivity, SupportActivity::class.java)) }
        }
        footerBlock.addView(supportButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(4) })
        outer.addView(footerBlock)
        setContentView(outer)

        loadCachedAndRefreshIcons()
        addAboutSection(footerBlock)
        runChecks()
        main.removeCallbacks(autoRefresh)
        main.postDelayed(autoRefresh, AppSettings.intervalSeconds(this) * 1000L)
    }

    override fun onStart() { super.onStart(); registerVpnNetworkListener() }
    override fun onStop() { main.removeCallbacks(autoRefresh); unregisterVpnNetworkListener(); super.onStop() }

    private fun registerVpnNetworkListener() {
        if (vpnCallbackRegistered) return
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        try {
            val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build()
            cm.registerNetworkCallback(request, vpnNetworkCallback)
            vpnCallbackRegistered = true
            updateVpnStatus()
        } catch (_: Exception) { }
    }

    private fun unregisterVpnNetworkListener() {
        if (!vpnCallbackRegistered) return
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        try { cm.unregisterNetworkCallback(vpnNetworkCallback) } catch (_: Exception) { }
        finally { vpnCallbackRegistered = false }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) recreate()
    }

    override fun onResume() {
        super.onResume()
        if (::vpnStatus.isInitialized) updateVpnStatus()
        main.removeCallbacks(autoRefresh)
        main.postDelayed(autoRefresh, AppSettings.intervalSeconds(this) * 1000L)
    }

    private fun updateVpnStatus() {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val vpnAvailable = cm.allNetworks.any { network ->
            cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } || cm.activeNetwork?.let { network ->
            cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } == true
        if (vpnAvailable) {
            vpnStatus.text = AppText.t(this, "● VPN активен (обнаружен в Android)")
            vpnStatus.setTextColor(green)
        } else {
            vpnStatus.text = AppText.t(this, "● VPN-маршрут не обнаружен для приложения")
            vpnStatus.setTextColor(yellow)
        }
    }

    private fun showAboutDialog() {
        val message = """
            SiteCheck проверяет доступность популярных интернет-сервисов.

            • YouTube, Telegram, Google, WhatsApp, Discord, Instagram, ChatGPT и Claude Code.
            • Показывает время до первого ответа сайта по защищённому HTTPS-соединению.
            • Цветной индикатор помогает быстро оценить результат:
              зелёный — быстро, жёлтый — медленнее, красный — очень медленно или нет соединения.
            • Проверку можно запустить кнопкой или потянуть список вниз.

            Важно: это не классический ICMP ping. На результат влияют VPN, DNS, сеть и скорость ответа самого сайта. Если в вашем VPN включена маршрутизация только выбранных приложений (split tunneling), добавьте SiteCheck в список приложений, трафик которых проходит через VPN. Статус показывает, обнаружил ли Android VPN-сеть, но не подтверждает, что запросы SiteCheck действительно идут через туннель.

            BY LAPAT
        """.trimIndent()
        AlertDialog.Builder(this).setTitle("О приложении SiteCheck").setMessage(message)
            .setNeutralButton("Поддержать разработчика") { _, _ ->
                startActivity(android.content.Intent(this@MainActivity, SupportActivity::class.java))
            }.setPositiveButton("Понятно", null).show()
    }

    private fun addFeatureCard(parent: LinearLayout, icon: String, title: String, subtitle: String, redTone: Boolean, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(15), dp(8), dp(15))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                if (redTone) intArrayOf(Color.rgb(37, 75, 94), Color.rgb(25, 46, 63))
                else intArrayOf(Color.rgb(34, 61, 79), Color.rgb(24, 43, 59))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), if (redTone) Color.rgb(57, 133, 155) else Color.rgb(48, 104, 128))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val iconRes = when (icon) {
            "🌍" -> R.drawable.ic_planet_png
            "🛡" -> R.drawable.ic_vpn_shield_png
            else -> 0
        }
        if (iconRes != 0) {
            val symbol = ImageView(this).apply {
                setImageResource(iconRes)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            card.addView(symbol, LinearLayout.LayoutParams(dp(42), dp(42)))
        } else {
            val symbol = TextView(this).apply {
                text = icon
                textSize = UiScale.sp(resources, 25f)
                gravity = Gravity.CENTER
            }
            card.addView(symbol)
        }
        val heading = TextView(this).apply {
            text = title
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.create("sans-serif-bold", Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(3))
        }
        card.addView(heading)
        val detail = TextView(this).apply {
            text = subtitle
            textSize = UiScale.sp(resources, 10f)
            setTextColor(Color.rgb(190, 174, 184))
            gravity = Gravity.CENTER
        }
        card.addView(detail)
        parent.addView(card, LinearLayout.LayoutParams(0, dp(126), 1f).apply {
            if (redTone) rightMargin = dp(6) else leftMargin = dp(6)
        })
    }

    private fun addSiteRow(site: Site, parent: LinearLayout = content) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(2), dp(7), dp(2))
            background = siteCardBackground()
            elevation = dp(1).toFloat()
        }
        val siteIcon = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            imageTintList = null
            clearColorFilter()
            setImageResource(siteIconResource(site))
            contentDescription = site.name + " icon"
        }
        card.addView(siteIcon, LinearLayout.LayoutParams(dp(19), dp(19)).apply { rightMargin = dp(6) })
        val dot = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(muted)
            }
        }
        card.addView(dot, LinearLayout.LayoutParams(dp(6), dp(6)).apply { rightMargin = dp(6) })
        val name = TextView(this).apply {
            text = site.name
            textSize = UiScale.sp(resources, 12f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        card.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        val status = TextView(this).apply {
            text = AppText.t(this@MainActivity, "Проверка...")
            textSize = UiScale.sp(resources, 12f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(yellow)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        card.addView(status)
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        rows[site.host] = status
        dots[site.host] = dot
        iconViews[site.host] = siteIcon
    }

    private fun addWorldPingButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "🌍  " + AppText.t(this@MainActivity, "Пинг стран мира")
            isAllCaps = false
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(intArrayOf(Color.rgb(118, 34, 79), Color.rgb(67, 37, 91)), Color.rgb(210, 77, 128), 16)
            setPadding(dp(10), dp(2), dp(10), dp(2))
            minHeight = dp(42)
            minimumHeight = dp(42)
            elevation = dp(3).toFloat()
            stateListAnimator = null
            setOnClickListener { startActivity(android.content.Intent(this@MainActivity, CountryPingActivity::class.java)) }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }

    private fun addVpnDiagnosticsButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "🛡  " + AppText.t(this@MainActivity, "VPN-диагностика")
            isAllCaps = false
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(intArrayOf(Color.rgb(37, 87, 112), Color.rgb(35, 53, 91)), Color.rgb(73, 142, 177), 16)
            setPadding(dp(10), dp(2), dp(10), dp(2))
            minHeight = dp(42)
            minimumHeight = dp(42)
            elevation = dp(3).toFloat()
            stateListAnimator = null
            setOnClickListener { startActivity(android.content.Intent(this@MainActivity, VpnDiagnosticsActivity::class.java)) }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }

    private fun addSettingsButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "⚙  " + AppText.t(this@MainActivity, "Настройки")
            isAllCaps = false
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = outlinedRoundedBackground(Color.rgb(13, 18, 31), Color.rgb(94, 105, 145), 14)
            setPadding(dp(10), dp(1), dp(10), dp(1))
            minHeight = dp(32)
            minimumHeight = dp(32)
            stateListAnimator = null
            setOnClickListener { startActivityForResult(android.content.Intent(this@MainActivity, SettingsActivity::class.java), 41) }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }

    private val autoRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (!running) runChecks()
                main.postDelayed(this, AppSettings.intervalSeconds(this@MainActivity) * 1000L)
            }
        }
    }

    private fun addAboutSection(parent: LinearLayout) {
        val infoButton = Button(this).apply {
            text = "ⓘ  " + AppText.t(this@MainActivity, "О приложении")
            isAllCaps = false
            textSize = UiScale.sp(resources, 13f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(239, 230, 255))
            backgroundTintList = null
            background = outlinedRoundedBackground(Color.rgb(13, 18, 31), Color.rgb(94, 105, 145), 16)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            minHeight = dp(40)
            elevation = dp(1).toFloat()
            stateListAnimator = null
            setOnClickListener { showAboutDialog() }
        }
        parent.addView(infoButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7); bottomMargin = dp(1) })
        val hint = TextView(this).apply {
            text = AppText.t(this@MainActivity, "Прочтите перед использованием!")
            textSize = UiScale.sp(resources, 9f)
            letterSpacing = 0.02f
            setTextColor(Color.rgb(142, 155, 178))
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(1), dp(4), dp(5))
        }
        parent.addView(hint)
    }

    private fun loadCachedAndRefreshIcons() {
        val prefs = getSharedPreferences("site_icon_updates", MODE_PRIVATE)
        val cacheDir = File(filesDir, "site-icons").apply { mkdirs() }
        sites.forEach { site ->
            val cached = File(cacheDir, "${site.host.replace('.', '_')}.png")
            if (cached.isFile) {
                val bitmap = BitmapFactory.decodeFile(cached.absolutePath)
                if (bitmap != null) iconViews[site.host]?.setImageDrawable(BitmapDrawable(resources, bitmap))
            }
            val lastAttempt = prefs.getLong("attempt_${site.host}", 0L)
            val retryDelay = if (cached.exists()) TimeUnit.DAYS.toMillis(7) else TimeUnit.HOURS.toMillis(1)
            if (System.currentTimeMillis() - lastAttempt >= retryDelay) {
                iconExecutor.execute {
                    val bitmap = downloadServiceIcon(site.host)
                    if (bitmap != null) {
                        val target = File(cacheDir, "${site.host.replace('.', '_')}.png")
                        val temp = File(cacheDir, target.name + ".tmp")
                        try {
                            FileOutputStream(temp).use { output ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                                output.flush()
                            }
                            if (temp.renameTo(target)) main.post {
                                if (!isFinishing && !isDestroyed) iconViews[site.host]?.setImageDrawable(BitmapDrawable(resources, bitmap))
                            } else temp.delete()
                        } catch (_: Exception) { temp.delete() }
                    }
                    prefs.edit().putLong("attempt_${site.host}", System.currentTimeMillis()).apply()
                }
            }
        }
    }

    private fun downloadServiceIcon(host: String): Bitmap? {
        val urls = listOf("https://$host/favicon.ico", "https://www.google.com/s2/favicons?domain_url=https%3A%2F%2F$host&sz=128")
        for (address in urls) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(address).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000; readTimeout = 7000; instanceFollowRedirects = true; useCaches = false
                    setRequestProperty("User-Agent", "SiteCheck-Android/1.0")
                    setRequestProperty("Accept", "image/avif,image/webp,image/png,image/*,*/*;q=0.8")
                }
                if (connection.responseCode !in 200..299) continue
                val bytes = connection.inputStream.use { input -> val data = input.readBytes(); if (data.size > 512 * 1024) null else data } ?: continue
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) return bitmap
            } catch (_: Exception) {
            } finally { connection?.disconnect() }
        }
        return null
    }

    private fun siteIconResource(site: Site): Int = when (site.host) {
        "www.youtube.com" -> R.drawable.ic_youtube_png
        "telegram.org" -> R.drawable.ic_telegram_png
        "www.google.com" -> R.drawable.ic_google_png
        "www.whatsapp.com" -> R.drawable.ic_whatsapp_png
        "discord.com" -> R.drawable.ic_discord_png
        "www.instagram.com" -> R.drawable.ic_instagram_png
        "chatgpt.com" -> R.drawable.ic_chatgpt_png
        "claude.ai" -> R.drawable.ic_claude_png
        else -> R.drawable.ic_google_png
    }

    private fun runChecks() {
        if (running) return
        running = true
        checkButton.isEnabled = false
        checkButton.text = AppText.t(this@MainActivity, "Проверка...")
        sites.forEach { site ->
            rows[site.host]?.apply { text = AppText.t(this@MainActivity, "Проверка..."); setTextColor(yellow) }
            setDotColor(site.host, yellow)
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
                        timeout.cancel(false); showResult(site.host, result); finishOneCheck(pending)
                    }
                }
            }
        }
    }

    private fun finishOneCheck(pending: AtomicInteger) {
        if (pending.decrementAndGet() == 0) {
            running = false
            checkButton.isEnabled = true
            checkButton.text = AppText.t(this@MainActivity, "Проверить снова")
            swipeRefresh.isRefreshing = false
        }
    }

    private fun check(host: String): Result {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://$host/").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 14000; readTimeout = 14000; instanceFollowRedirects = true; useCaches = false
                setRequestProperty("User-Agent", "SiteCheck-Android/1.0"); setRequestProperty("Accept", "text/html,*/*")
            }
            val start = System.nanoTime()
            connection.connect()
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            stream?.use { input -> input.read(ByteArray(256)) }
            val elapsed = (System.nanoTime() - start) / 1_000_000
            Result(elapsed, code in 200..499)
        } catch (_: Exception) { Result(null, false) }
        finally { connection?.disconnect() }
    }

    private fun showResult(host: String, result: Result) {
        val view = rows[host] ?: return
        val color = when {
            !result.reachable || result.ping == null -> red
            result.ping < 100 -> green
            result.ping < 250 -> yellow
            else -> red
        }
        view.text = if (result.reachable && result.ping != null) "${result.ping} мс" else AppText.t(this@MainActivity, "Нет связи")
        view.setTextColor(color)
        setDotColor(host, color)
    }

    private fun setDotColor(host: String, color: Int) {
        dots[host]?.background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(color) }
    }

    private fun siteCardBackground(): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, AppSettings.cards(this)).apply {
            cornerRadius = dp(11).toFloat(); setStroke(dp(1), Color.rgb(102, 65, 145))
        }
    }

    private fun gradientRoundedBackground(colors: IntArray, strokeColor: Int, radiusDp: Int): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, colors).apply {
            cornerRadius = dp(radiusDp).toFloat(); setStroke(dp(1), strokeColor)
        }
    }

    private fun roundedBackground(color: Int, radiusDp: Int): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.RECTANGLE; setColor(color); cornerRadius = dp(radiusDp).toFloat() }
    }

    private fun outlinedRoundedBackground(fillColor: Int, strokeColor: Int, radiusDp: Int): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE; setColor(fillColor); cornerRadius = dp(radiusDp).toFloat(); setStroke(dp(1), strokeColor)
        }
    }

    private fun dp(v: Int): Int = UiScale.dp(resources, v)

    override fun onDestroy() {
        executor.shutdownNow(); timeoutExecutor.shutdownNow(); iconExecutor.shutdownNow()
        super.onDestroy()
    }
}