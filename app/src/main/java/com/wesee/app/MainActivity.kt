package com.wesee.app

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.animation.AccelerateInterpolator
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.wesee.app.navigation.WeSeeApp
import com.wesee.app.settings.AppSettings
import com.wesee.app.ui.theme.CurrentPalette
import com.wesee.app.ui.theme.WeSeeTheme

class MainActivity : FragmentActivity() {

    /** A splash só sai quando a 1ª tela já foi composta: sem atraso artificial e sem "piscar" de tela vazia. */
    @Volatile private var appReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash nativa (tema Theme.WeSee.Starting). Precisa ser instalada ANTES do super.onCreate.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        AppSettings.init(this)   // idioma, tema e notificações salvos: lidos ANTES de desenhar a 1ª tela
        window.setBackgroundDrawable(ColorDrawable(CurrentPalette.page.toArgb()))   // sem "flash" claro ao abrir no escuro
        enableEdgeToEdge()

        splash.setKeepOnScreenCondition { !appReady }
        splash.setOnExitAnimationListener { provider ->
            if (animationsRemoved()) {
                provider.remove()
            } else {
                // saída curta: o fundo da splash some em fade enquanto o logo cresce um pouco (220 ms)
                provider.iconView.animate().scaleX(1.06f).scaleY(1.06f).setDuration(220L).start()
                provider.view.animate().alpha(0f).setDuration(220L).setInterpolator(AccelerateInterpolator())
                    .withEndAction { provider.remove() }.start()
            }
        }
        // rede de segurança: se algo impedir a 1ª composição, a splash não fica presa
        window.decorView.postDelayed({ appReady = true }, 2000L)

        setContent {
            WeSeeTheme {
                WeSeeApp()
                LaunchedEffect(Unit) { appReady = true }
            }
        }
    }

    /** "Remover animações" do aparelho (escala de animação = 0). */
    private fun animationsRemoved(): Boolean =
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
