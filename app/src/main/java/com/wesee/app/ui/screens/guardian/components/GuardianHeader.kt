package com.wesee.app.ui.screens.guardian.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wesee.app.R
import com.wesee.app.ui.components.WeSeeText
import com.wesee.app.ui.theme.ThemedImage
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.WeSeeChip
import com.wesee.app.ui.theme.WeSeeMuted
import androidx.compose.ui.res.stringResource
import com.wesee.app.ui.theme.WeSeeInk
import androidx.compose.ui.graphics.ImageBitmap
import com.wesee.app.data.PhotoFill

val AlertRed = Color(0xFFF44343)
val StatusGreen = Color(0xFF00C853)

/** Cabeçalho do Responsável: avatar, saudação, sino com indicador de não lidas. Usado na Home e na tela de Localização. */
@Composable
fun GuardianHeader(
    greetingName: String, pessoaNome: String, hasUnread: Boolean, onBellClick: () -> Unit, modifier: Modifier = Modifier,
    /** Foto de perfil do PRÓPRIO responsável (não a da pessoa acompanhada). null = avatar padrão. */
    avatar: ImageBitmap? = null,
) {
    val avatarDesc = if (avatar != null) stringResource(R.string.profile_photo_of, greetingName) else stringResource(R.string.guardian_avatar_desc)
    Row(modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(WeSeeBlue).semantics { contentDescription = avatarDesc }) {
            if (avatar != null) PhotoFill(avatar, null, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            WeSeeText(stringResource(R.string.guardian_hello, greetingName), WeSeeInk, 22, FontWeight.Bold, textAlign = TextAlign.Start)
            WeSeeText(stringResource(R.string.guardian_of_person, pessoaNome), WeSeeMuted, 9, textAlign = TextAlign.Start)
        }
        Box(
            Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = stringResource(R.string.open_notifications), onClick = onBellClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(WeSeeChip), contentAlignment = Alignment.Center) {
                ThemedImage(painterResource(R.drawable.ic_bell), stringResource(if (hasUnread) R.string.notifications_new_desc else R.string.notifications_desc), Modifier.size(15.dp))
            }
            if (hasUnread) Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(8.dp).clip(CircleShape).background(AlertRed))
        }
    }
}

/**
 * Indicador REAL de conexão do aparelho: verde = o app do PCD enviou dados há pouco; vermelho = sem sinal recente;
 * cinza = o aparelho ainda não enviou status (ou a pessoa não compartilhou). O texto também diz o estado.
 */
@Composable
fun DeviceConnectedIndicator(connected: Boolean?, modifier: Modifier = Modifier) {
    val color = when (connected) { true -> StatusGreen; false -> Color(0xFFE53935); null -> Color(0xFF8A99A8) }
    val label = when (connected) {
        true -> stringResource(R.string.device_connected)
        false -> stringResource(R.string.device_no_signal)
        null -> stringResource(R.string.device_status_unavailable)
    }
    Row(modifier.padding(start = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        WeSeeText(label, WeSeeInk, 8, FontWeight.Bold)
    }
}
