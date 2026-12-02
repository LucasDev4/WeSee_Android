package com.wesee.app.settings

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Idiomas do app. [tag] é o valor salvo; [locale] é usado em textos, fala (TTS) e reconhecimento de voz. */
enum class AppLanguage(val tag: String, val locale: Locale, val shortLabel: String) {
    PT("pt-BR", Locale("pt", "BR"), "PT - BR"),
    EN("en", Locale.US, "EN");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            values().firstOrNull { it.tag == tag } ?: PT
    }
}

/**
 * Preferências do app: idioma, tema e notificações.
 * Ficam em um arquivo próprio ("wesee_settings"), que NÃO é apagado no logout.
 * Os valores são estados do Compose: ao mudar, todas as telas que os leem recompõem na hora.
 *
 * Padrões: Português (Brasil), tema claro, notificações ativadas.
 */
object AppSettings {
    private const val FILE = "wesee_settings"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_DARK = "dark_theme"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"

    // Estado mutável privado; as propriedades públicas abaixo são somente para leitura.
    private var languageState by mutableStateOf(AppLanguage.PT)
    private var darkThemeState by mutableStateOf(false)
    private var notificationsEnabledState by mutableStateOf(true)

    val language: AppLanguage
        get() = languageState

    val darkTheme: Boolean
        get() = darkThemeState

    val notificationsEnabled: Boolean
        get() = notificationsEnabledState

    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null
    private val resourcesCache = HashMap<AppLanguage, Resources>()

    /** Carrega as preferências salvas. Chamar uma vez, antes de desenhar a tela (MainActivity.onCreate). */
    fun init(context: Context) {
        if (prefs != null) return

        val app = context.applicationContext
        appContext = app
        val p = app.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p

        languageState = AppLanguage.fromTag(p.getString(KEY_LANGUAGE, null))
        darkThemeState = p.getBoolean(KEY_DARK, false)
        notificationsEnabledState = p.getBoolean(KEY_NOTIFICATIONS, true)
    }

    fun setLanguage(value: AppLanguage) {
        languageState = value
        prefs?.edit()?.putString(KEY_LANGUAGE, value.tag)?.apply()
    }

    fun setDarkTheme(value: Boolean) {
        darkThemeState = value
        prefs?.edit()?.putBoolean(KEY_DARK, value)?.apply()
    }

    /** Só guarda a preferência: o app ainda NÃO envia notificações reais. */
    fun setNotificationsEnabled(value: Boolean) {
        notificationsEnabledState = value
        prefs?.edit()?.putBoolean(KEY_NOTIFICATIONS, value)?.apply()
    }

    /**
     * Texto no idioma escolhido para código FORA de composables
     * (voz, mensagens de estado, erros de rede...).
     */
    fun string(@StringRes id: Int, vararg args: Any): String {
        val res = resourcesFor(language)
        return if (args.isEmpty()) res.getString(id) else res.getString(id, *args)
    }

    private fun resourcesFor(lang: AppLanguage): Resources {
        resourcesCache[lang]?.let { return it }

        val app = appContext ?: error("AppSettings.init(context) não foi chamado")
        val cfg = Configuration(app.resources.configuration).apply {
            setLocale(lang.locale)
        }

        return app.createConfigurationContext(cfg).resources
            .also { resourcesCache[lang] = it }
    }

    /**
     * Contexto cujos recursos (strings.xml / values-en) seguem o idioma do app,
     * sem alterar o idioma do aparelho.
     */
    fun localizedContext(base: Context, lang: AppLanguage): Context {
        val cfg = Configuration(base.resources.configuration).apply {
            setLocale(lang.locale)
        }
        val localizedResources = base.createConfigurationContext(cfg).resources

        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
        }
    }
}

/** Atalho: texto no idioma do app para código que não é composable. */
fun tr(@StringRes id: Int, vararg args: Any): String =
    AppSettings.string(id, *args)
