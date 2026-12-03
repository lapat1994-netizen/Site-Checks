package com.sitecheck.app

import android.content.Context

object AppText {
    private val translations = mapOf(
        "English" to mapOf(
            "Настройки" to "Settings", "Язык интерфейса" to "Interface language",
            "Интервал обновления" to "Refresh interval", "Тема оформления" to "Appearance",
            "Выберите язык приложения" to "Choose the app language",
            "Как часто проверять сайты автоматически" to "How often to check sites automatically",
            "Цветовая схема приложения" to "App color scheme",
            "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ" to "CUSTOMIZE SITE CHECK",
            "ВЫБЕРИТЕ ОДИН ВАРИАНТ" to "CHOOSE ONE OPTION",
            "Изменения сохраняются автоматически" to "Changes are saved automatically",
            "Красная" to "Red", "Синяя" to "Blue", "Изумрудная" to "Emerald",
            "Фиолетовая" to "Purple", "Янтарная" to "Amber",
            "Русский" to "Russian", "English" to "English", "Deutsch" to "German",
            "Español" to "Spanish", "Français" to "French",
            "секунд" to "seconds", "Проверить" to "Check", "Проверить снова" to "Check again",
            "Проверка..." to "Checking...", "Нет связи" to "No connection",
            "Пинг до серверов стран мира" to "Ping worldwide servers",
            "VPN-диагностика" to "VPN diagnostics", "О приложении" to "About",
            "Прочтите перед использованием!" to "Read before use!",
            "Поддержать разработчика" to "Support the developer",
            "Время до первого HTTPS-ответа. Результат может зависеть от VPN и DNS." to "Time to first HTTPS response. Results may depend on VPN and DNS.",
            "● VPN активен (обнаружен в Android)" to "● VPN active (detected by Android)",
            "● VPN-маршрут не обнаружен для приложения" to "● VPN route not detected for this app",
            "Понятно" to "OK"
        ),
        "Deutsch" to mapOf(
            "Настройки" to "Einstellungen", "Язык интерфейса" to "Anzeigesprache",
            "Интервал обновления" to "Aktualisierungsintervall", "Тема оформления" to "Design",
            "Выберите язык приложения" to "App-Sprache auswählen",
            "Как часто проверять сайты автоматически" to "Wie oft Websites automatisch geprüft werden",
            "Цветовая схема приложения" to "Farbschema der App",
            "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ" to "SITE CHECK ANPASSEN",
            "ВЫБЕРИТЕ ОДИН ВАРИАНТ" to "OPTION AUSWÄHLEN",
            "Изменения сохраняются автоматически" to "Änderungen werden automatisch gespeichert",
            "Красная" to "Rot", "Синяя" to "Blau", "Изумрудная" to "Smaragd",
            "Фиолетовая" to "Violett", "Янтарная" to "Bernstein",
            "Русский" to "Russisch", "English" to "Englisch", "Deutsch" to "Deutsch",
            "Español" to "Spanisch", "Français" to "Französisch",
            "секунд" to "Sekunden", "Проверить" to "Prüfen", "Проверить снова" to "Erneut prüfen",
            "Проверка..." to "Prüfung...", "Нет связи" to "Keine Verbindung",
            "Пинг до серверов стран мира" to "Ping zu Servern weltweit",
            "VPN-диагностика" to "VPN-Diagnose", "О приложении" to "Über die App",
            "Прочтите перед использованием!" to "Vor der Nutzung lesen!",
            "Поддержать разработчика" to "Entwickler unterstützen",
            "Время до первого HTTPS-ответа. Результат может зависеть от VPN и DNS." to "Zeit bis zur ersten HTTPS-Antwort. Das Ergebnis kann von VPN und DNS abhängen.",
            "● VPN активен (обнаружен в Android)" to "● VPN aktiv (von Android erkannt)",
            "● VPN-маршрут не обнаружен для приложения" to "● Keine VPN-Route für die App erkannt",
            "Понятно" to "Verstanden"
        ),
        "Español" to mapOf(
            "Настройки" to "Ajustes", "Язык интерфейса" to "Idioma",
            "Интервал обновления" to "Intervalo de actualización", "Тема оформления" to "Tema",
            "Выберите язык приложения" to "Elige el idioma de la aplicación",
            "Как часто проверять сайты автоматически" to "Frecuencia de comprobación automática",
            "Цветовая схема приложения" to "Esquema de colores",
            "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ" to "PERSONALIZA SITE CHECK",
            "ВЫБЕРИТЕ ОДИН ВАРИАНТ" to "ELIGE UNA OPCIÓN",
            "Изменения сохраняются автоматически" to "Los cambios se guardan automáticamente",
            "Красная" to "Rojo", "Синяя" to "Azul", "Изумрудная" to "Esmeralda",
            "Фиолетовая" to "Violeta", "Янтарная" to "Ámbar",
            "Русский" to "Ruso", "English" to "Inglés", "Deutsch" to "Alemán",
            "Español" to "Español", "Français" to "Francés",
            "секунд" to "segundos", "Проверить" to "Comprobar", "Проверить снова" to "Comprobar de nuevo",
            "Проверка..." to "Comprobando...", "Нет связи" to "Sin conexión",
            "Пинг до серверов стран мира" to "Ping a servidores del mundo",
            "VPN-диагностика" to "Diagnóstico VPN", "О приложении" to "Acerca de",
            "Прочтите перед использованием!" to "¡Lee antes de usar!",
            "Поддержать разработчика" to "Apoyar al desarrollador",
            "Время до первого HTTPS-ответа. Результат может зависеть от VPN и DNS." to "Tiempo hasta la primera respuesta HTTPS. Puede depender de VPN y DNS.",
            "● VPN активен (обнаружен в Android)" to "● VPN activo (detectado por Android)",
            "● VPN-маршрут не обнаружен для приложения" to "● No se detectó una ruta VPN para la aplicación",
            "Понятно" to "Entendido"
        ),
        "Français" to mapOf(
            "Настройки" to "Paramètres", "Язык интерфейса" to "Langue",
            "Интервал обновления" to "Intervalle d’actualisation", "Тема оформления" to "Thème",
            "Выберите язык приложения" to "Choisissez la langue de l’application",
            "Как часто проверять сайты автоматически" to "Fréquence de vérification automatique",
            "Цветовая схема приложения" to "Palette de couleurs",
            "НАСТРОЙТЕ SITE CHECK ПОД СЕБЯ" to "PERSONNALISER SITE CHECK",
            "ВЫБЕРИТЕ ОДИН ВАРИАНТ" to "CHOISISSEZ UNE OPTION",
            "Изменения сохраняются автоматически" to "Les modifications sont enregistrées automatiquement",
            "Красная" to "Rouge", "Синяя" to "Bleu", "Изумрудная" to "Émeraude",
            "Фиолетовая" to "Violet", "Янтарная" to "Ambre",
            "Русский" to "Russe", "English" to "Anglais", "Deutsch" to "Allemand",
            "Español" to "Espagnol", "Français" to "Français",
            "секунд" to "secondes", "Проверить" to "Vérifier", "Проверить снова" to "Vérifier à nouveau",
            "Проверка..." to "Vérification...", "Нет связи" to "Aucune connexion",
            "Пинг до серверов стран мира" to "Ping des serveurs mondiaux",
            "VPN-диагностика" to "Diagnostic VPN", "О приложении" to "À propos",
            "Прочтите перед использованием!" to "À lire avant utilisation !",
            "Поддержать разработчика" to "Soutenir le développeur",
            "Время до первого HTTPS-ответа. Результат может зависеть от VPN и DNS." to "Délai avant la première réponse HTTPS. Le résultat peut dépendre du VPN et du DNS.",
            "● VPN активен (обнаружен в Android)" to "● VPN actif (détecté par Android)",
            "● VPN-маршрут не обнаружен для приложения" to "● Route VPN non détectée pour l’application",
            "Понятно" to "Compris"
        )
    )
    fun t(context: Context, source: String): String {
        val language = AppSettings.language(context)
        return translations[language]?.get(source) ?: source
    }
}