package com.sitecheck.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

private data class VpnSnapshot(
    val vpn: Boolean, val ip: String?, val country: String?,
    val times: List<Long>, val failures: Int
) {
    val average: Long? get() = if (times.isEmpty()) null else times.average().toLong()
}

class VpnDiagnosticsActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val green = Color.rgb(53, 213, 138)
    private val yellow = Color.rgb(235, 187, 80)
    private val red = Color.rgb(241, 109, 131)
    private val muted = Color.rgb(166, 179, 202)
    private lateinit var route: TextView
    private lateinit var ip: TextView
    private lateinit var country: TextView
    private lateinit var latency: TextView
    private lateinit var stability: TextView
    private lateinit var note: TextView
    private lateinit var check: Button
    private lateinit var comparison: TextView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private val refreshIntervalMs: Long get() = AppSettings.intervalSeconds(this) * 1000L
    private val periodicRefresh = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (AppSettings.autoRefreshEnabled(this@VpnDiagnosticsActivity) && !busy) runCheck()
                main.postDelayed(this, refreshIntervalMs)
            }
        }
    }
    private var latest: VpnSnapshot? = null
    private var direct: VpnSnapshot? = null
    private var throughVpn: VpnSnapshot? = null
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(16, 21, 34)
        window.navigationBarColor = Color.rgb(16, 21, 34)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            background = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(18), dp(18) + systemBars.top, dp(18), dp(14) + systemBars.bottom)
            insets
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "‹"; textSize = UiScale.sp(resources, 36f); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(48)))
        top.addView(TextView(this).apply {
            text = AppText.t(this@VpnDiagnosticsActivity, "VPN-диагностика"); textSize = UiScale.sp(resources, 23f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD); setTextColor(Color.WHITE)
        })
        root.addView(top)

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(12)) }
        scroll.addView(body)
        body.addView(infoCard("Проверка VPN-подключения",
            "SiteCheck проверит маршрут приложения, публичный IP и примерную страну выхода, а затем выполнит 5 HTTPS-проверок для оценки задержки и стабильности."))
        route = metric(body, "Маршрут приложения")
        ip = metric(body, "Внешний IP")
        country = metric(body, "Страна выхода по IP")
        latency = metric(body, "Время HTTPS-ответа")
        stability = metric(body, "Стабильность")
        note = TextView(this).apply { text = "Результаты появятся после проверки."; textSize = UiScale.sp(resources, 12f); setTextColor(muted); setPadding(dp(4), dp(8), dp(4), dp(12)) }
        body.addView(note)
        check = button("Проверить VPN", true) { runCheck() }
        body.addView(check, fullWidth())
        body.addView(TextView(this).apply {
            text = "Сравнение соединений"; textSize = UiScale.sp(resources, 18f)
            typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(dp(3), dp(20), dp(3), dp(8))
        })
        body.addView(TextView(this).apply {
            text = "Сначала проверьте соединение без VPN и сохраните результат. Затем включите VPN, повторите проверку и сохраните второй результат. Не меняйте Wi-Fi или мобильную сеть."
            textSize = UiScale.sp(resources, 12f); setTextColor(muted); setPadding(dp(3), 0, dp(3), dp(10))
        })
        body.addView(button("Сохранить как «Без VPN»", false) { save(false) }, fullWidth())
        body.addView(button("Сохранить как «С VPN»", false) { save(true) }, fullWidth().apply { topMargin = dp(8) })
        comparison = TextView(this).apply { text = "Пока нет сохранённых результатов."; textSize = UiScale.sp(resources, 13f); setTextColor(muted); setPadding(dp(4), dp(12), dp(4), dp(16)) }
        body.addView(comparison)
        body.addView(button("ⓘ  Как это работает и что означают цифры", false) { showHelp() }, fullWidth())
        swipeRefresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(green, yellow, red)
            setOnRefreshListener {
                if (busy) isRefreshing = false else runCheck()
            }
            addView(scroll, -1, -1)
        }
        root.addView(swipeRefresh, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(AppSettings.withWallpaper(this, root))
    }

    override fun onResume() {
        super.onResume()
        runCheck()
        main.removeCallbacks(periodicRefresh)
        main.postDelayed(periodicRefresh, refreshIntervalMs)
    }

    override fun onPause() {
        main.removeCallbacks(periodicRefresh)
        super.onPause()
    }

    private fun runCheck() {
        if (busy) return
        busy = true
        check.isEnabled = false
        check.text = "Идёт проверка…"
        route.text = "Определяется…"; ip.text = "Определяется…"
        country.text = "Определяется…"; latency.text = "Измеряется…"; stability.text = "Измеряется…"
        executor.execute {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            val active = cm.activeNetwork
            val vpn = active?.let { cm.getNetworkCapabilities(it) }
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            val ipInfo = lookupPublicIp()
            val publicIp = ipInfo.first
            val location = ipInfo.second
            val ipDiagnostic = ipInfo.third
            val times = mutableListOf<Long>()
            var failures = 0
            repeat(5) {
                val value = measure()
                if (value == null) failures++ else times.add(value)
            }
            val result = VpnSnapshot(vpn, publicIp, location, times, failures)
            main.post {
                if (isFinishing || isDestroyed) return@post
                latest = result
                route.text = if (vpn) "VPN-маршрут обнаружен" else "VPN-маршрут не обнаружен"
                route.setTextColor(if (vpn) green else yellow)
                ip.text = publicIp ?: "Не удалось определить"
                country.text = location ?: "Не удалось определить"
                latency.text = if (times.isEmpty()) "Нет успешных ответов" else
                    "Среднее " + result.average + " мс (мин. " + times.minOrNull() + ", макс. " + times.maxOrNull() + ")"
                stability.text = times.size.toString() + " из 5 успешно · ошибок: " + failures
                stability.setTextColor(if (failures == 0) green else if (failures <= 2) yellow else red)
                val routeNote = if (vpn)
                    "Android показывает VPN-транспорт для активного маршрута приложения. При раздельном туннелировании проверьте, что SiteCheck не исключён."
                else
                    "VPN-маршрут не обнаружен. Если VPN включён, возможно, SiteCheck исключён из туннеля или режим VPN не распознаётся Android."
                note.text = routeNote + "\n" + ipDiagnostic
                busy = false
                check.isEnabled = true
                check.text = "Проверить снова"
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun lookupPublicIp(): Triple<String?, String?, String> {
        var foundIp: String? = null
        var foundCountry: String? = null
        fun field(json: JSONObject, vararg names: String): String? {
            for (name in names) {
                val value = json.optString(name).trim()
                if (value.isNotEmpty() && value != "null" && value != "false") return value
            }
            return null
        }
        val providers = listOf(
            Triple("ipapi.co", "https://ipapi.co/json/", false),
            Triple("ipwho.is", "https://ipwho.is/", false),
            Triple("ipinfo.io", "https://ipinfo.io/json", false),
            Triple("ipify", "https://api.ipify.org", true)
        )
        for ((name, address, plainText) in providers) {
            if (foundIp != null && foundCountry != null) break
            var connection: HttpURLConnection? = null
            try {
                connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = 4500
                connection.readTimeout = 4500
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "SiteCheck-Android")
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                val body = connection.inputStream.bufferedReader().use { it.readText() }.trim()
                if (plainText) {
                    if (foundIp == null && body.isNotEmpty()) foundIp = body
                } else {
                    val json = JSONObject(body)
                    val candidateIp = field(json, "ip")
                    val candidateCountry = when (name) {
                        "ipapi.co" -> field(json, "country_name", "country")
                        "ipwho.is" -> if (json.optBoolean("success", true)) field(json, "country") else null
                        else -> field(json, "country")
                    }
                    if (foundIp == null) foundIp = candidateIp
                    if (foundCountry == null) foundCountry = candidateCountry
                    if (candidateIp == null && candidateCountry == null) throw IllegalStateException("пустой ответ")
                }
            } catch (_: Exception) {
                // Try the next provider.
            } finally {
                connection?.disconnect()
            }
        }
        val status = when {
            foundIp != null && foundCountry != null -> "IP и страна получены; использованы резервные источники."
            foundIp != null -> "IP получен, но страна не определена."
            else -> "IP не получен: все резервные сервисы недоступны. Проверьте сеть или настройки VPN."
        }
        return Triple(foundIp, foundCountry, status)
    }

    private fun measure(): Long? {
        var c: HttpURLConnection? = null
        return try {
            c = URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection
            c.connectTimeout = 5000; c.readTimeout = 5000; c.requestMethod = "GET"; c.useCaches = false
            val start = System.nanoTime()
            val code = c.responseCode
            val ms = (System.nanoTime() - start) / 1_000_000
            if (code in 200..499) ms else null
        } catch (_: Exception) { null } finally { c?.disconnect() }
    }

    private fun save(asVpn: Boolean) {
        val value = latest
        if (value == null) { note.text = "Сначала выполните проверку."; return }
        if (asVpn) throughVpn = value else direct = value
        val a = direct; val b = throughVpn
        if (a == null || b == null) {
            comparison.text = "Сохранено: " + (if (a != null) "без VPN ✓" else "без VPN —") +
                " · " + (if (b != null) "с VPN ✓" else "с VPN —") + "\nНужны оба результата."
            return
        }
        val delta = if (a.average != null && b.average != null) b.average!! - a.average!! else null
        comparison.text = "Без VPN: " + (a.average?.toString() ?: "—") + " мс; ошибок " + a.failures + "/5\n" +
            "С VPN: " + (b.average?.toString() ?: "—") + " мс; ошибок " + b.failures + "/5\n" +
            (if (delta == null) "Недостаточно данных для сравнения." else if (delta > 0) "С VPN медленнее на " + delta + " мс." else if (delta < 0) "С VPN быстрее на " + (-delta) + " мс." else "Среднее время одинаковое.") +
            "\nIP без VPN: " + (a.ip ?: "—") + " · IP с VPN: " + (b.ip ?: "—") +
            (if (a.ip != null && b.ip != null && a.ip != b.ip) "\nПубличный IP изменился." else "")
    }

    private fun showHelp() {
        val message = """
            ЧТО ПРОВЕРЯЕТ SITECheck

            1. VPN-маршрут
            Проверяется, сообщает ли Android, что активная сеть приложения использует VPN-транспорт. Это системный признак, а не гарантия отсутствия всех утечек.

            2. Внешний IP и страна
            Для определения страны SiteCheck обращается к ipapi.co по HTTPS. Сервис получает ваш публичный IP и возвращает его географическую оценку. Базы IP-адресов могут ошибаться; страна выхода не обязательно совпадает с физическим расположением VPN-сервера.

            3. Задержка и стабильность
            Выполняются 5 HTTPS-запросов к Google. Измеряется время до HTTP-ответа. Это не классический ICMP ping и не скорость скачивания. На результат влияют сеть, DNS, маршрут и сервер.

            4. Сравнение
            Отключите VPN, проверьте и сохраните «Без VPN». Включите VPN, повторите проверку и сохраните «С VPN». Старайтесь не менять тип подключения между тестами.

            ВАЖНО
            При раздельном туннелировании добавьте SiteCheck в список приложений, которым разрешён VPN. Если SiteCheck исключён, трафик может идти напрямую. Некоторые VPN- и прокси-режимы Android может распознавать иначе.

            КОНФИДЕНЦИАЛЬНОСТЬ
            Для определения IP SiteCheck обращается к ipapi.co, ipwho.is, ipinfo.io и при необходимости ipify. Эти сервисы видят ваш публичный IP. Не делитесь результатами, если не хотите раскрывать свой IP.

            Эта диагностика не проверяет DNS-, WebRTC- и другие утечки, не измеряет скорость скачивания и не определяет физическое местоположение VPN-сервера.
        """.trimIndent()
        AlertDialog.Builder(this).setTitle("Справка VPN-диагностики").setMessage(message)
            .setPositiveButton("Понятно", null).show()
    }

    private fun metric(parent: LinearLayout, label: String): TextView {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(11), dp(8), dp(11), dp(8)); background = cardBg()
        }
        box.addView(TextView(this).apply { text = label; textSize = UiScale.sp(resources, 12f); setTextColor(muted) })
        val value = TextView(this).apply {
            text = "—"; textSize = UiScale.sp(resources, 16f); typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setPadding(0, dp(4), 0, 0)
        }
        box.addView(value)
        parent.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        return value
    }

    private fun infoCard(title: String, text: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(11), dp(9), dp(11), dp(9)); background = cardBg()
        addView(TextView(this@VpnDiagnosticsActivity).apply { this.text = title; textSize = UiScale.sp(resources, 16f); typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        addView(TextView(this@VpnDiagnosticsActivity).apply { this.text = text; textSize = UiScale.sp(resources, 12f); setTextColor(muted); setPadding(0, dp(6), 0, 0) })
    }.also { it.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) } }

    private fun button(label: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = UiScale.sp(resources, 14f); typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE); backgroundTintList = null
        background = if (primary) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            AppSettings.accent(this@VpnDiagnosticsActivity)).apply {
            cornerRadius = dp(18).toFloat(); setStroke(dp(1), AppSettings.accent(this@VpnDiagnosticsActivity)[0])
        } else GradientDrawable().apply {
            setColor(Color.rgb(13, 18, 31)); cornerRadius = dp(16).toFloat()
            setStroke(dp(1), Color.rgb(94, 105, 145))
        }
        setPadding(dp(12), dp(11), dp(12), dp(11)); minHeight = dp(50); stateListAnimator = null
        setOnClickListener { action() }
    }
    private fun fullWidth() = LinearLayout.LayoutParams(-1, -2)
    private fun cardBg() = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
        AppSettings.cards(this)).apply {
        cornerRadius = dp(17).toFloat(); setStroke(dp(1), Color.rgb(54, 57, 82))
    }
    private fun dp(v: Int) = UiScale.dp(resources, v)
    override fun onDestroy() { main.removeCallbacks(periodicRefresh); executor.shutdownNow(); super.onDestroy() }
}
