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

    // Listen for VPN network appearing/disappearing while the app is open.
    private val vpnNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            main.post { if (::vpnStatus.isInitialized) updateVpnStatus() }
        }

        override fun onLost(network: Network) {
            main.post { if (::vpnStatus.isInitialized) updateVpnStatus() }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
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
        window.statusBarColor = Color.rgb(16, 21, 34)
        window.navigationBarColor = Color.rgb(16, 21, 34)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(18))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                if (AppSettings.theme(this) == "Синяя") intArrayOf(Color.rgb(5, 14, 28), Color.rgb(12, 31, 52), Color.rgb(7, 17, 32)) else intArrayOf(Color.rgb(7, 11, 21), Color.rgb(16, 22, 38), Color.rgb(9, 13, 24))
            )
        }

        ViewCompat.setOnApplyWindowInsetsListener(outer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(20), dp(22) + systemBars.top, dp(20), dp(18) + systemBars.bottom)
            insets
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brandMark = ImageView(this).apply {
            setImageResource(R.drawable.logo_header)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        brandRow.addView(brandMark, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            rightMargin = dp(12)
        })

        val brandText = TextView(this).apply {
            val label = SpannableString("SiteCheck")
            label.setSpan(ForegroundColorSpan(Color.rgb(226, 233, 245)), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            label.setSpan(ForegroundColorSpan(Color.rgb(255, 75, 91)), 4, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text = label
            textSize = 32f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.015f
        }
        brandRow.addView(brandText)
        outer.addView(brandRow)

        val subtitle = TextView(this).apply {
            text = "МОНИТОРИНГ СОЕДИНЕНИЯ"
            textSize = 11f
            letterSpacing = 0.16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(151, 164, 190))
            setPadding(dp(60), dp(1), 0, dp(18))
        }
        outer.addView(subtitle)

        vpnStatus = TextView(this).apply {
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, 0, 0, dp(14))
        }
        outer.addView(vpnStatus)
        updateVpnStatus()

        checkButton = Button(this).apply {
            text = "Проверить"
            isAllCaps = false
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(
                intArrayOf(Color.rgb(255, 43, 76), Color.rgb(190, 0, 43)),
                Color.rgb(255, 73, 102), 20
            )
            setPadding(dp(18), dp(13), dp(18), dp(13))
            minHeight = dp(58)
            elevation = dp(5).toFloat()
            stateListAnimator = null
            setOnClickListener { runChecks() }
        }
        outer.addView(checkButton)
        addWorldPingButton(outer)
        addVpnDiagnosticsButton(outer)
        addSettingsButton(outer)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(18), 0, dp(14))
        }
        scroll.addView(content)

        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(green, yellow)
            setOnRefreshListener {
                if (running) {
                    isRefreshing = false
                } else {
                    runChecks()
                }
            }
            addView(scroll, -1, -1)
        }
        outer.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))

        val footerBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val footer = TextView(this).apply {
            text = "Время до первого HTTPS-ответа. Результат может зависеть от VPN и DNS."
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(164, 174, 195))
            setPadding(dp(8), dp(12), dp(8), dp(10))
        }
        footerBlock.addView(footer)

        val supportButton = Button(this).apply {
            text = "❤️  Поддержать разработчика"
            isAllCaps = false
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(
                intArrayOf(Color.rgb(255, 67, 91), Color.rgb(178, 0, 48)),
                Color.rgb(255, 112, 130), 20
            )
            setPadding(dp(18), dp(12), dp(18), dp(12))
            minHeight = dp(56)
            elevation = dp(5).toFloat()
            stateListAnimator = null
            setOnClickListener {
                startActivity(android.content.Intent(this@MainActivity, SupportActivity::class.java))
            }
        }
        footerBlock.addView(supportButton, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(4)
            bottomMargin = dp(8)
        })

        val authorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val footerLineLeft = View(this).apply { setBackgroundColor(Color.rgb(112, 31, 51)) }
        val author = TextView(this).apply {
            text = "BY LAPAT"
            textSize = 12f
            letterSpacing = 0.28f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(255, 75, 91))
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(4), dp(16), 0)
        }
        val footerLineRight = View(this).apply { setBackgroundColor(Color.rgb(112, 31, 51)) }
        authorRow.addView(footerLineLeft, LinearLayout.LayoutParams(0, dp(1), 1f))
        authorRow.addView(author)
        authorRow.addView(footerLineRight, LinearLayout.LayoutParams(0, dp(1), 1f))
        footerBlock.addView(authorRow, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })
        outer.addView(footerBlock)
        setContentView(outer)

        sites.forEach { addSiteRow(it) }
        loadCachedAndRefreshIcons()
        addAboutSection()
        runChecks()
        main.removeCallbacks(autoRefresh)
        main.postDelayed(autoRefresh, AppSettings.intervalSeconds(this) * 1000L)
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
            updateVpnStatus()
        } catch (_: Exception) {
            // Keep the last known status; onResume will retry the snapshot check.
        }
    }

    private fun unregisterVpnNetworkListener() {
        if (!vpnCallbackRegistered) return
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        try {
            cm.unregisterNetworkCallback(vpnNetworkCallback)
        } catch (_: Exception) {
            // The callback may already have been removed by the system.
        } finally {
            vpnCallbackRegistered = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (::vpnStatus.isInitialized) updateVpnStatus()
        main.removeCallbacks(autoRefresh)
        main.postDelayed(autoRefresh, AppSettings.intervalSeconds(this) * 1000L)
    }

    private fun updateVpnStatus() {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager

        // activeNetwork не всегда указывает на VPN-сеть при split tunneling.
        // Проверяем все сети, известные Android, а затем дополнительно default network.
        val vpnAvailable = cm.allNetworks.any { network ->
            cm.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } || cm.activeNetwork?.let { network ->
            cm.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } == true

        if (vpnAvailable) {
            vpnStatus.text = "● VPN активен (обнаружен в Android)"
            vpnStatus.setTextColor(green)
        } else {
            vpnStatus.text = "● VPN-маршрут не обнаружен для приложения"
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

        AlertDialog.Builder(this)
            .setTitle("О приложении SiteCheck")
            .setMessage(message)
            .setNeutralButton("Поддержать разработчика") { _, _ ->
                startActivity(android.content.Intent(this, SupportActivity::class.java))
            }
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun addSiteRow(site: Site) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = siteCardBackground()
            elevation = dp(2).toFloat()
        }

        val siteIcon = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            // Clear any inherited tint so brand vector drawables keep their original colors.
            imageTintList = null
            clearColorFilter()
            setImageResource(siteIconResource(site))
            contentDescription = site.name + " icon"
        }
        card.addView(siteIcon, LinearLayout.LayoutParams(dp(28), dp(28)).apply {
            rightMargin = dp(10)
        })

        val dot = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(muted)
            }
        }
        card.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply {
            rightMargin = dp(10)
        })

        val name = TextView(this).apply {
            text = site.name
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        card.addView(name, LinearLayout.LayoutParams(0, -2, 1f))

        val status = TextView(this).apply {
            text = "Проверка..."
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(yellow)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        card.addView(status)
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(6)
        })

        rows[site.host] = status
        dots[site.host] = dot
        iconViews[site.host] = siteIcon
    }

    private fun addWorldPingButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "🌍  Пинг до серверов стран мира"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(
                intArrayOf(Color.rgb(118, 34, 79), Color.rgb(67, 37, 91)),
                Color.rgb(210, 77, 128), 20
            )
            setPadding(dp(16), dp(14), dp(16), dp(14))
            minHeight = dp(58)
            elevation = dp(4).toFloat()
            stateListAnimator = null
            setOnClickListener {
                startActivity(android.content.Intent(this@MainActivity, CountryPingActivity::class.java))
            }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
        })
    }


    private fun addVpnDiagnosticsButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "🛡  VPN-диагностика"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = gradientRoundedBackground(
                intArrayOf(Color.rgb(37, 87, 112), Color.rgb(35, 53, 91)),
                Color.rgb(73, 142, 177), 20
            )
            setPadding(dp(16), dp(14), dp(16), dp(14))
            minHeight = dp(58)
            elevation = dp(4).toFloat()
            stateListAnimator = null
            setOnClickListener {
                startActivity(android.content.Intent(this@MainActivity, VpnDiagnosticsActivity::class.java))
            }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
        })
    }

    private fun addSettingsButton(parent: LinearLayout) {
        val button = Button(this).apply {
            text = "⚙  Настройки"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = outlinedRoundedBackground(Color.rgb(13, 18, 31), Color.rgb(94, 105, 145), 16)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minHeight = dp(42)
            stateListAnimator = null
            setOnClickListener { showSettingsDialog() }
        }
        parent.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun showSettingsDialog() {
        val items = arrayOf(
            "Интервал автообновления: " + AppSettings.intervalSeconds(this) + " сек.",
            "Тема оформления: " + AppSettings.theme(this),
            "Язык интерфейса: " + AppSettings.language(this)
        )
        AlertDialog.Builder(this).setTitle("Настройки SiteCheck")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        val labels = arrayOf("5 секунд", "10 секунд", "15 секунд", "20 секунд")
                        val values = intArrayOf(5, 10, 15, 20)
                        val selected = values.indexOf(AppSettings.intervalSeconds(this)).coerceAtLeast(0)
                        AlertDialog.Builder(this).setTitle("Автообновление")
                            .setSingleChoiceItems(labels, selected) { dialog, index ->
                                AppSettings.setIntervalSeconds(this, values[index])
                                dialog.dismiss()
                                main.removeCallbacks(autoRefresh)
                                main.postDelayed(autoRefresh, values[index] * 1000L)
                            }.setNegativeButton("Отмена", null).show()
                    }
                    1 -> {
                        val values = arrayOf("Красная", "Синяя")
                        val selected = values.indexOf(AppSettings.theme(this)).coerceAtLeast(0)
                        AlertDialog.Builder(this).setTitle("Тема оформления")
                            .setSingleChoiceItems(values, selected) { dialog, index ->
                                AppSettings.setTheme(this, values[index])
                                dialog.dismiss()
                                recreate()
                            }.setNegativeButton("Отмена", null).show()
                    }
                    2 -> {
                        val values = arrayOf("Русский", "English", "Deutsch")
                        val selected = values.indexOf(AppSettings.language(this)).coerceAtLeast(0)
                        AlertDialog.Builder(this).setTitle("Язык интерфейса")
                            .setSingleChoiceItems(values, selected) { dialog, index ->
                                AppSettings.setLanguage(this, values[index])
                                dialog.dismiss()
                                AlertDialog.Builder(this).setMessage("Выбор сохранён. Полный перевод экранов будет добавлен отдельно.")
                                    .setPositiveButton("Понятно", null).show()
                            }.setNegativeButton("Отмена", null).show()
                    }
                }
            }.setNegativeButton("Закрыть", null).show()
    }

    private val autoRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (!running) runChecks()
                main.postDelayed(this, AppSettings.intervalSeconds(this@MainActivity) * 1000L)
            }
        }
    }
    private fun addAboutSection() {
        val infoButton = Button(this).apply {
            text = "ⓘ  О приложении"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(226, 233, 245))
            backgroundTintList = null
            background = outlinedRoundedBackground(Color.rgb(13, 18, 31), Color.rgb(94, 105, 145), 18)
            setPadding(dp(16), dp(9), dp(16), dp(9))
            minHeight = dp(48)
            elevation = dp(2).toFloat()
            stateListAnimator = null
            setOnClickListener { showAboutDialog() }
        }
        content.addView(infoButton, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
            bottomMargin = dp(2)
        })
        val hint = TextView(this).apply {
            text = "Прочтите перед использованием!"
            textSize = 10f
            letterSpacing = 0.02f
            setTextColor(Color.rgb(142, 155, 178))
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(2), dp(4), dp(8))
        }
        content.addView(hint)
    }

    // Icons are always bundled in the APK. Cached online versions are applied when available.
    // Refresh successful icons every 7 days; retry failed updates after 1 hour.
    private fun loadCachedAndRefreshIcons() {
        val prefs = getSharedPreferences("site_icon_updates", MODE_PRIVATE)
        val cacheDir = File(filesDir, "site-icons").apply { mkdirs() }

        sites.forEach { site ->
            val cached = File(cacheDir, "${site.host.replace('.', '_')}.png")
            if (cached.isFile) {
                val bitmap = BitmapFactory.decodeFile(cached.absolutePath)
                if (bitmap != null) {
                    iconViews[site.host]?.setImageDrawable(BitmapDrawable(resources, bitmap))
                }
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
                            if (temp.renameTo(target)) {
                                main.post {
                                    if (!isFinishing && !isDestroyed) {
                                        iconViews[site.host]?.setImageDrawable(BitmapDrawable(resources, bitmap))
                                    }
                                }
                            } else {
                                temp.delete()
                            }
                        } catch (_: Exception) {
                            temp.delete()
                        }
                    }
                    prefs.edit().putLong("attempt_${site.host}", System.currentTimeMillis()).apply()
                }
            }
        }
    }

    private fun downloadServiceIcon(host: String): Bitmap? {
        val urls = listOf(
            "https://$host/favicon.ico",
            "https://www.google.com/s2/favicons?domain_url=https%3A%2F%2F$host&sz=128"
        )
        for (address in urls) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(address).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                    instanceFollowRedirects = true
                    useCaches = false
                    setRequestProperty("User-Agent", "SiteCheck-Android/1.0")
                    setRequestProperty("Accept", "image/avif,image/webp,image/png,image/*,*/*;q=0.8")
                }
                if (connection.responseCode !in 200..299) continue
                val bytes = connection.inputStream.use { input ->
                    val data = input.readBytes()
                    if (data.size > 512 * 1024) null else data
                } ?: continue
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) return bitmap
            } catch (_: Exception) {
                // Keep the APK-bundled icon if the service or network is unavailable.
            } finally {
                connection?.disconnect()
            }
        }
        return null
    }

    private fun siteIconResource(site: Site): Int = when (site.host) {
        "www.youtube.com" -> R.drawable.ic_youtube
        "telegram.org" -> R.drawable.ic_telegram
        "www.google.com" -> R.drawable.ic_google
        "www.whatsapp.com" -> R.drawable.ic_whatsapp
        "discord.com" -> R.drawable.ic_discord
        "www.instagram.com" -> R.drawable.ic_instagram
        "chatgpt.com" -> R.drawable.ic_chatgpt
        "claude.ai" -> R.drawable.ic_anthropic
        else -> R.drawable.ic_google
    }
    private fun runChecks() {
        if (running) return
        running = true
        checkButton.isEnabled = false
        checkButton.text = "Проверка..."

        sites.forEach { site ->
            rows[site.host]?.apply {
                text = "Проверка..."
                setTextColor(yellow)
            }
            setDotColor(site.host, yellow)
        }

        val pending = AtomicInteger(sites.size)
        sites.forEach { site ->
            val completed = AtomicBoolean(false)
            lateinit var worker: Future<*>

            val timeout = timeoutExecutor.schedule({
                main.post {
                    if (completed.compareAndSet(false, true)) {
                        // Stop this site's request after the 15-second limit.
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
            checkButton.isEnabled = true
            checkButton.text = "Проверить снова"
            swipeRefresh.isRefreshing = false
        }
    }

    /*
     * Uses HTTPS GET instead of HEAD because some sites/CDNs do not handle
     * HEAD consistently. Timing is connect + time to first response/body byte,
     * not an ICMP ping.
     */
    private fun check(host: String): Result {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://$host/").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 14000
                readTimeout = 14000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("User-Agent", "SiteCheck-Android/1.0")
                setRequestProperty("Accept", "text/html,*/*")
            }

            val start = System.nanoTime()
            connection.connect()
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            stream?.use { input ->
                val buffer = ByteArray(256)
                input.read(buffer)
            }
            val elapsed = (System.nanoTime() - start) / 1_000_000
            Result(elapsed, code in 200..499)
        } catch (_: Exception) {
            Result(null, false)
        } finally {
            connection?.disconnect()
        }
    }

    private fun showResult(host: String, result: Result) {
        val view = rows[host] ?: return
        val color = when {
            !result.reachable || result.ping == null -> red
            result.ping < 100 -> green
            result.ping < 250 -> yellow
            else -> red
        }

        view.text = if (result.reachable && result.ping != null) {
            "${result.ping} мс"
        } else {
            "Нет связи"
        }
        view.setTextColor(color)
        setDotColor(host, color)
    }

    private fun setDotColor(host: String, color: Int) {
        dots[host]?.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(color)
        }
    }

    private fun siteCardBackground(): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(32, 29, 45), Color.rgb(24, 31, 49), Color.rgb(18, 24, 39))
        ).apply {
            cornerRadius = dp(19).toFloat()
            setStroke(dp(1), Color.rgb(54, 57, 82))
        }
    }

    private fun gradientRoundedBackground(
        colors: IntArray,
        strokeColor: Int,
        radiusDp: Int
    ): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            colors
        ).apply {
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), strokeColor)
        }
    }

    private fun roundedBackground(color: Int, radiusDp: Int): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun outlinedRoundedBackground(
        fillColor: Int,
        strokeColor: Int,
        radiusDp: Int
    ): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setColor(fillColor)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), strokeColor)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdownNow()
        timeoutExecutor.shutdownNow()
        iconExecutor.shutdownNow()
        super.onDestroy()
    }
}
