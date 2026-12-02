package com.wesee.app.data

import android.content.Context
import com.wesee.app.network.AuthSession
import com.wesee.app.R
import com.wesee.app.settings.tr

/** Sessão + perfil local do usuário. Os dados de login vêm do backend (/auth/login). */
class UserStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("wesee_user", Context.MODE_PRIVATE)

    val token: String? get() = prefs.getString("token", null)
    val tipo: String? get() = prefs.getString("tipo", null)
    val email: String get() = prefs.getString("email", "") ?: ""
    val name: String get() = prefs.getString("name", "") ?: ""
    val firstName: String get() = name.trim().split(" ").firstOrNull().orEmpty().ifBlank { tr(R.string.default_user_name) }
    /** Inicial usada no avatar quando não há foto. */
    val initial: String get() = name.trim().firstOrNull()?.uppercase() ?: "U"
    val isLoggedIn: Boolean get() = token != null

    fun saveSession(s: AuthSession) {
        prefs.edit().putString("token", s.token).putString("name", s.nome).putString("email", s.email).putString("tipo", s.tipo).apply()
    }

    /** Responsável: id (do PCD) da pessoa acompanhada escolhida; -1 = nenhuma. Apagado no logout (prefs.clear). */
    var selectedPcdId: Long
        get() = prefs.getLong("selected_pcd", -1L)
        set(value) { prefs.edit().putLong("selected_pcd", value).apply() }

    fun updateName(name: String) { prefs.edit().putString("name", name).apply() }

    /** Encerra a sessão: apaga token, dados do usuário e o cache local de fotos (a foto continua na conta, no servidor). */
    fun logout() {
        ProfilePhotos.clearAll(appContext)
        prefs.edit().clear().apply()
    }
}
