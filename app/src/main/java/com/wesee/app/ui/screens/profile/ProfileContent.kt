package com.wesee.app.ui.screens.profile

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wesee.app.R
import com.wesee.app.data.UserStore
import com.wesee.app.ui.components.WeSeeText
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.ThemedImage
import com.wesee.app.ui.theme.WeSeeSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import com.wesee.app.settings.AppSettings
import androidx.compose.runtime.saveable.rememberSaveable
import com.wesee.app.ui.theme.WeSeePage
import com.wesee.app.ui.theme.WeSeeInk
import com.wesee.app.ui.theme.glowScale
import com.wesee.app.data.ProfilePhotos
import com.wesee.app.data.PhotoFill
import com.wesee.app.data.rememberOwnPhoto
import com.wesee.app.network.ApiResult
import com.wesee.app.network.userMessage
import com.wesee.app.settings.tr
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.wesee.app.ui.a11y.asHeading
import com.wesee.app.ui.a11y.politeLiveRegion
import com.wesee.app.ui.theme.Appear
import com.wesee.app.ui.theme.enterEffect
import com.wesee.app.ui.theme.feedbackClickable

private val ButtonText = Color.White.copy(alpha = 0.6f)

@Composable
private fun OptionRow(icon: Int, label: String, trailing: String? = null, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().height(40.dp)
            .then(if (onClick != null) Modifier.feedbackClickable(pressedScale = 0.98f, onClick = onClick) else Modifier)
            .shadow(4.dp, shape).clip(shape).background(WeSeeBlue)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(icon), null, Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        WeSeeText(label, ButtonText, 11, FontWeight.Medium, Modifier.weight(1f), textAlign = TextAlign.Start)
        trailing?.let { WeSeeText(it, ButtonText, 8, modifier = Modifier.padding(end = 8.dp)) }
        Image(painterResource(R.drawable.ic_chevron), null, Modifier.height(14.dp))
    }
}

/** Opção extra do Perfil que abre o modal de vínculos ("Meus responsáveis" / "Pessoas vinculadas"). */
data class LinksOption(val label: String, val onClick: () -> Unit)

/**
 * Tela de Perfil compartilhada (PCD visual e Responsável): mesmo visual, textos e barra inferior vêm de quem chama.
 * Interativos: escolher foto (avatar / lápis), Logout, vínculos e as opções de configuração (Aparência, Histórico, Idioma, Notificações,
 * Termos, Privacidade, FAQ e Apagar conta), que abrem as páginas de [ProfilePageHost].
 */
@Composable
fun ProfileContent(
    userStore: UserStore,
    locationText: String,
    relationText: String,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    showName: Boolean = true,
    linksOption: LinksOption? = null,
    overlay: @Composable () -> Unit = {},
    /** true enquanto um diálogo (ex.: vínculos) está aberto: o conteúdo de trás sai da navegação do TalkBack. */
    backgroundHidden: Boolean = false,
    bottomBar: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // A foto vem da conta (servidor), com cache local: é a MESMA fonte usada pelas Homes do PCD e do Responsável.
    val avatar = rememberOwnPhoto(userStore)
    var uploading by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    // cancelar a seleção (uri == null) não altera a foto atual
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val token = userStore.token
            uploading = true
            photoError = null
            if (token == null) {
                photoError = tr(R.string.session_expired_spoken)
            } else {
                // só passa a exibir a nova foto se o servidor a aceitou; se falhar, a anterior continua
                val r = ProfilePhotos.uploadOwn(context, token, userStore.email, uri)
                if (r is ApiResult.Error) photoError = r.userMessage()
            }
            uploading = false
        }
    }
    val uploadingText = stringResource(R.string.photo_uploading)
    val pickPhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val displayName = userStore.name.trim()
    // página de configuração aberta por cima do Perfil (Aparência, Idioma, Notificações...). Sobrevive à troca de tema/idioma.
    var page by rememberSaveable { mutableStateOf<ProfilePage?>(null) }

    Box(Modifier.fillMaxSize().background(WeSeePage)) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(0f, size.height * 0.42f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6FA8E8).copy(alpha = 0.45f * glowScale()), Color.Transparent), c, size.width * 0.5f),
                radius = size.width * 0.5f, center = c)
        }
        // com uma página de configuração ou um diálogo aberto, o Perfil por baixo não entra na leitura do TalkBack
        Column(Modifier.fillMaxSize().then(if (page != null || backgroundHidden) Modifier.clearAndSetSemantics { } else Modifier)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Box(
                    Modifier.size(40.dp).feedbackClickable(onClick = onBack).shadow(6.dp, CircleShape).clip(CircleShape).background(WeSeeBlue),
                    contentAlignment = Alignment.Center,
                ) { Image(painterResource(R.drawable.ic_arrow_left), stringResource(R.string.action_back), Modifier.width(20.dp)) }
                Spacer(Modifier.height(10.dp))
                WeSeeText(stringResource(R.string.profile_title), WeSeeInk, 32, FontWeight.Bold, Modifier.asHeading(), textAlign = TextAlign.Start)
                Spacer(Modifier.height(14.dp))

                val cardShape = RoundedCornerShape(22.dp)
                Box(Modifier.fillMaxWidth().enterEffect(0).shadow(10.dp, cardShape).clip(cardShape).background(WeSeeBlue).padding(18.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(116.dp, 96.dp).feedbackClickable(onClickLabel = stringResource(R.string.profile_choose_photo), pressedScale = 0.97f) { pickPhoto() }
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(Color(0xFFDDE8F4), Color(0xFFA9BCD0))))
                                // o envio em andamento é um ESTADO do botão (anunciado), não um texto solto
                                .semantics { if (uploading) stateDescription = uploadingText },
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = avatar
                            val description = if (displayName.isBlank()) stringResource(R.string.profile_photo) else stringResource(R.string.profile_photo_of, displayName)
                            if (bmp != null) PhotoFill(bmp, description, Modifier.fillMaxSize())
                            else WeSeeText(userStore.initial, Color(0xFF004789), 36, FontWeight.Medium)
                            if (uploading) {
                                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                    WeSeeText(stringResource(R.string.photo_uploading), Color.White, 10, FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        // nome + localização + relação = UM item de leitura (em vez de três paradas seguidas)
                        Column(Modifier.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
                            if (showName) {
                                WeSeeText(displayName.ifBlank { stringResource(R.string.profile_default_name) }, Color.White, 16, FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                            }
                            if (locationText.isNotBlank()) WeSeeText(locationText, Color.White.copy(alpha = 0.85f), 11, FontWeight.Medium)
                            Spacer(Modifier.height(6.dp))
                            if (relationText.isNotBlank()) WeSeeText(relationText, Color.White.copy(alpha = 0.85f), 10)
                        }
                        // resultado do envio da foto: anunciado uma vez (educado)
                        Appear(photoError != null) {
                            WeSeeText(photoError.orEmpty(), Color(0xFFFFB4AB), 10, FontWeight.SemiBold, Modifier.fillMaxWidth().padding(top = 6.dp).politeLiveRegion())
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                    // atalho visual do lápis: mesma ação da foto, então fica fora da leitura do TalkBack (evita dois botões iguais)
                    Box(
                        Modifier.align(Alignment.BottomStart).size(34.dp).feedbackClickable { pickPhoto() }.clip(CircleShape).background(WeSeeSurface)
                            .clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) { ThemedImage(painterResource(R.drawable.ic_brush), null, Modifier.size(16.dp)) }
                }

                Spacer(Modifier.height(20.dp))
                Column(Modifier.enterEffect(1), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OptionRow(R.drawable.ic_opt_appearance, stringResource(R.string.opt_appearance), onClick = { page = ProfilePage.Appearance })
                    linksOption?.let { OptionRow(R.drawable.ic_family, it.label, onClick = it.onClick) }
                    OptionRow(R.drawable.ic_opt_history, stringResource(R.string.opt_history), onClick = { page = ProfilePage.History })
                    OptionRow(R.drawable.ic_opt_language, stringResource(R.string.opt_language), trailing = AppSettings.language.shortLabel, onClick = { page = ProfilePage.Language })
                }
                Spacer(Modifier.height(14.dp))
                Column(Modifier.enterEffect(2), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OptionRow(R.drawable.ic_opt_notifications, stringResource(R.string.opt_notifications),
                        trailing = stringResource(if (AppSettings.notificationsEnabled) R.string.opt_on else R.string.opt_off),
                        onClick = { page = ProfilePage.Notifications })
                    OptionRow(R.drawable.ic_opt_terms, stringResource(R.string.opt_terms), onClick = { page = ProfilePage.Terms })
                    OptionRow(R.drawable.ic_opt_privacy, stringResource(R.string.opt_privacy), onClick = { page = ProfilePage.Privacy })
                    OptionRow(R.drawable.ic_opt_faq, stringResource(R.string.opt_faq), onClick = { page = ProfilePage.Faq })
                }
                Spacer(Modifier.height(14.dp))
                Column(Modifier.enterEffect(3), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OptionRow(R.drawable.ic_opt_delete, stringResource(R.string.opt_delete), onClick = { page = ProfilePage.DeleteAccount })
                    OptionRow(R.drawable.ic_opt_logout, stringResource(R.string.opt_logout), onClick = onLogout)
                }
                Spacer(Modifier.height(8.dp))
            }
            bottomBar()
        }
        overlay()
        page?.let { ProfilePageHost(it, onBack = { page = null }) }
    }
}
