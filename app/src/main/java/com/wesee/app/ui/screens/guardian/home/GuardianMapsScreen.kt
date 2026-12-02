package com.wesee.app.ui.screens.guardian.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wesee.app.data.GuardianUiData
import com.wesee.app.data.UserStore
import com.wesee.app.data.firstNameOf
import com.wesee.app.ui.screens.guardian.GuardianTracking
import com.wesee.app.ui.screens.guardian.TrackingEffects
import com.wesee.app.ui.components.WeSeeText
import com.wesee.app.ui.screens.guardian.components.*
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.WeSeeCard
import com.wesee.app.ui.theme.WeSeeInk
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.wesee.app.R
import com.wesee.app.data.rememberOwnPhoto

@Composable
private fun LocationTitle() {
    val chip = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.shadow(6.dp, chip).clip(chip).background(Color(0xFF8FC9FF)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                WeSeeText(stringResource(R.string.guardian_title_1), Color(0xFF004789), 28, FontWeight.SemiBold)
            }
            Spacer(Modifier.width(8.dp))
            WeSeeText(stringResource(R.string.guardian_title_2), WeSeeInk, 28, FontWeight.SemiBold)
        }
        WeSeeText(stringResource(R.string.guardian_title_3), WeSeeInk, 28, FontWeight.SemiBold)
    }
}

/** Tela de Localização do Responsável: mesmo cabeçalho/card da Home + mapa amplo com a ÚLTIMA localização REAL da pessoa vinculada. */
@Composable
fun GuardianMapsScreen(responsavelName: String, onOpenHome: () -> Unit = {}, onAccount: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userStore = remember { UserStore(context) }
    val tracking = remember { GuardianTracking(userStore) }
    TrackingEffects(tracking)
    val pessoa = tracking.pessoa()
    val dispositivo = tracking.dispositivo()
    val ownPhoto = rememberOwnPhoto(userStore)
    val data = remember(responsavelName, pessoa, dispositivo) { GuardianUiData.build(responsavelName, pessoa, dispositivo) }
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = panelOpen) { panelOpen = false }

    Box(Modifier.fillMaxSize().background(WeSeeCard)) {
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val mapHeight = (maxHeight - 380.dp).coerceAtLeast(260.dp)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(top = 14.dp, bottom = 16.dp)) {
                    GuardianHeader(greetingName = firstNameOf(responsavelName), pessoaNome = data.pessoa.nome, hasUnread = data.notificacoes.any { !it.lida }, avatar = ownPhoto, onBellClick = { panelOpen = !panelOpen })
                    Spacer(Modifier.height(6.dp))
                    DeviceConnectedIndicator(data.dispositivo?.conectado)
                    if (tracking.pessoas.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        PessoaSelector(tracking.pessoas, tracking.selectedId, onSelect = { tracking.select(it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    LocationSummaryCard(data.pessoa, photo = tracking.photo)
                    tracking.notice?.let { Spacer(Modifier.height(8.dp)); GuardianNotice(it) }
                    Spacer(Modifier.height(22.dp))
                    LocationTitle()
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.End) {
                        RefreshPill(tracking.refreshing, onClick = { scope.launch { tracking.refreshLocation() } })
                    }
                    Spacer(Modifier.height(8.dp))
                    val lat = data.pessoa.latitude
                    val lon = data.pessoa.longitude
                    val mapModifier = Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(mapHeight)
                    if (lat != null && lon != null) {
                        GuardianMap(lat, lon, mapModifier, markerTitle = stringResource(R.string.guardian_marker_of, data.pessoa.nome))
                    } else {
                        GuardianMapPlaceholder(stringResource(if (tracking.loading) R.string.loading else R.string.guardian_no_location_map), mapModifier)
                    }
                }
            }
            GuardianBottomBar(GuardianTab.Maps, onHome = onOpenHome, onMaps = {}, onAccount = onAccount)
        }
        NotificationsPanelOverlay(panelOpen, data.notificacoes) { panelOpen = false }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable private fun GuardianMapsPreview() = GuardianMapsScreen("Lucas")
