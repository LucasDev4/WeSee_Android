package com.wesee.app.ui.screens.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wesee.app.R
import com.wesee.app.ui.components.*
import com.wesee.app.ui.theme.ThemedImage
import com.wesee.app.ui.theme.WeSeeCard
import com.wesee.app.ui.theme.WeSeeSurface
import androidx.compose.ui.res.stringResource
import com.wesee.app.ui.theme.feedbackClickable
import com.wesee.app.ui.a11y.asHeading

@Composable
private fun Choice(icon: Int, label: String, onClick: () -> Unit) {
    // o cartão inteiro (ícone + nome) é UM botão: o TalkBack lê o nome uma vez ("PCD visual, botão"); o ícone é decorativo
    Column(Modifier.feedbackClickable(pressedScale = 0.95f, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(108.dp).clip(RoundedCornerShape(14.dp)).background(WeSeeSurface),
            contentAlignment = Alignment.Center,
        ) { ThemedImage(painterResource(icon), null, Modifier.size(58.dp)) }
        Spacer(Modifier.height(12.dp))
        WeSeeText(label, Color.White, 12)
    }
}

/** Tela 2 — Quem é você? */
@Composable
fun WhoAreYouScreen(onSelectPcd: () -> Unit = {}, onSelectGuardian: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(WeSeeCard)) {
        Column(Modifier.weight(0.6f).fillMaxWidth().statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            WeSeeHeader(1)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { WeSeeEyes() }
        }
        Column(
            Modifier.weight(0.4f).fillMaxWidth().clip(SheetShape).background(SheetBrush).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(22.dp))
            WeSeeText(stringResource(R.string.who_title), Color.White, 34, FontWeight.SemiBold, Modifier.asHeading())
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.Top) {
                Choice(R.drawable.ic_pcd_cane, stringResource(R.string.who_pcd), onSelectPcd)
                Choice(R.drawable.ic_binoculars, stringResource(R.string.who_guardian), onSelectGuardian)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun WhoAreYouPreview() = WhoAreYouScreen()
