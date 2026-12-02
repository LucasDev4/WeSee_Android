package com.wesee.app.ui.screens.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wesee.app.ui.components.*
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.WeSeeCard
import androidx.compose.ui.res.stringResource
import com.wesee.app.R
import com.wesee.app.ui.theme.themed
import com.wesee.app.ui.theme.WeSeeMid
import com.wesee.app.ui.theme.WeSeeInk
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.wesee.app.ui.a11y.asHeading

/** Frase de destaque; as aspas são elementos separados, acima e nas extremidades. */
@Composable
private fun Tagline() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        WeSeeText("“", WeSeeInk, 60, FontWeight.ExtraBold, Modifier.align(Alignment.TopStart).clearAndSetSemantics { }, 60)   // aspas decorativas: não são lidas
        WeSeeText("”", WeSeeInk, 60, FontWeight.ExtraBold, Modifier.align(Alignment.TopEnd).clearAndSetSemantics { }, 60)
        WeSeeText(stringResource(R.string.welcome_quote), WeSeeInk, 32, FontWeight.ExtraBold,
            Modifier.align(Alignment.Center).padding(top = 26.dp).asHeading())
    }
}

/** Tela 1 — Login / Cadastro. */
@Composable
fun WelcomeScreen(onLogin: () -> Unit = {}, onRegister: () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().background(WeSeeCard).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WeSeeHeader(0)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { WeSeeEyes() }
        Tagline()
        Spacer(Modifier.height(10.dp))
        WeSeeText(stringResource(R.string.welcome_desc),
            themed(Color(0xFF2B3A4A), WeSeeMid), 10, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(40.dp))
        AppButton(stringResource(R.string.action_login), primary = false, onClick = onLogin)
        Spacer(Modifier.height(10.dp))
        AppButton(stringResource(R.string.action_register), primary = true, onClick = onRegister)
        Spacer(Modifier.height(28.dp))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun WelcomePreview() = WelcomeScreen()
