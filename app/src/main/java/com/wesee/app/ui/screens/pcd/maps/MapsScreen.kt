package com.wesee.app.ui.screens.pcd.maps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.wesee.app.R
import com.wesee.app.data.UserStore
import com.wesee.app.location.rememberLocationAccess
import com.wesee.app.location.rememberUserFix
import com.wesee.app.maps.MapsApi
import com.wesee.app.maps.formatDistance
import com.wesee.app.maps.formatDuration
import com.wesee.app.network.GeoPlace
import com.wesee.app.network.RouteStepInfo
import com.wesee.app.ui.components.LocalPcdNav
import com.wesee.app.ui.components.PcdBottomBar
import com.wesee.app.ui.components.PcdTab
import com.wesee.app.ui.components.WeSeeText
import com.wesee.app.ui.components.softCard
import com.wesee.app.ui.theme.HostGrotesk
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.WeSeeCard
import com.wesee.app.ui.theme.WeSeeMid
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.wesee.app.network.localizedInstruction
import com.wesee.app.ui.theme.ThemedImage
import com.wesee.app.ui.theme.WeSeeInk
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import com.wesee.app.location.rememberAddress
import com.wesee.app.ui.a11y.politeLiveRegion
import com.wesee.app.ui.a11y.rememberTouchExploration
import com.wesee.app.ui.theme.Appear
import com.wesee.app.ui.theme.Motion
import com.wesee.app.ui.theme.feedbackClickable
import kotlin.math.roundToInt

private val ButtonText = Color.White.copy(alpha = 0.6f)
private val RouteColor = Color(0xFF7FB4F9)
/** Rota que NÃO é de pedestre (servidor sem perfil de caminhada confirmado): cor de alerta, nunca a cor da rota a pé. */
private val NonWalkingColor = Color(0xFFE53935)
/** Rota APROXIMADA em linha reta (servidor de rotas indisponível): tracejada e em laranja, nunca parecida com a rota a pé. */
private val ApproxColor = Color(0xFFFFA726)

@Composable
private fun PillButton(label: String, icon: Int, iconWidth: Int, enabled: Boolean = true, stateText: String? = null, onClick: () -> Unit = {}) {
    Row(
        Modifier.alpha(if (enabled) 1f else 0.6f).feedbackClickable(enabled = enabled, onClick = onClick)
            .semantics { if (stateText != null) stateDescription = stateText }
            .clip(RoundedCornerShape(50)).background(WeSeeBlue)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(icon), null, Modifier.width(iconWidth.dp))
        Spacer(Modifier.width(8.dp))
        WeSeeText(label, ButtonText, 12, FontWeight.SemiBold)
    }
}

/** Ação principal depois de escolher o destino: largura total (alvo de toque grande) e estado falado para o TalkBack. */
@Composable
private fun CalculateRouteButton(label: String, enabled: Boolean, stateText: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.6f)
            .feedbackClickable(enabled = enabled, onClick = onClick)
            .semantics { if (stateText != null) stateDescription = stateText }
            .clip(RoundedCornerShape(50)).background(WeSeeBlue)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_turn_right), null, Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        WeSeeText(label, Color.White, 15, FontWeight.Bold)
    }
}

@Composable
private fun SearchCard(
    query: String, searching: Boolean, onQuery: (String) -> Unit, onClear: () -> Unit, onSearch: () -> Unit,
) {
    val clearDesc = stringResource(R.string.maps_clear_search)
    val fieldDesc = stringResource(R.string.maps_search_field_desc)
    val originDesc = stringResource(R.string.maps_origin_desc)
    val textStyle = TextStyle(color = WeSeeInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = HostGrotesk)
    Row(Modifier.fillMaxWidth().softCard(24.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ThemedImage(painterResource(R.drawable.ic_pin_add), null, Modifier.height(15.dp))
            Box(Modifier.width(1.dp).height(18.dp).background(WeSeeMid))
            ThemedImage(painterResource(R.drawable.ic_pin_add), null, Modifier.height(15.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.CenterStart) {
                WeSeeText(stringResource(R.string.maps_your_location), WeSeeMid, 12, FontWeight.SemiBold,
                    Modifier.clearAndSetSemantics { contentDescription = originDesc }, textAlign = TextAlign.Start)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(WeSeeMid.copy(alpha = 0.5f)))
            Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = query, onValueChange = onQuery, singleLine = true,
                    textStyle = textStyle, cursorBrush = SolidColor(WeSeeInk),
                    // a pesquisa só acontece quando o usuário CONFIRMA (tecla buscar ou botão): nunca a cada tecla
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    // rótulo do campo para o TalkBack: "Buscar endereço ou destino"; o placeholder visual não é lido de novo
                    modifier = Modifier.weight(1f).semantics { contentDescription = fieldDesc },
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) BasicText(stringResource(R.string.maps_destination_hint), Modifier.clearAndSetSemantics { }, style = textStyle.copy(color = WeSeeInk.copy(alpha = 0.7f)))
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    Box(Modifier.size(34.dp).feedbackClickable(onClick = onClear).semantics { contentDescription = clearDesc }, contentAlignment = Alignment.Center) {
                        WeSeeText("✕", WeSeeMid, 14, FontWeight.Bold, Modifier.clearAndSetSemantics { })
                    }
                }
                Box(
                    Modifier.feedbackClickable(enabled = !searching, onClick = onSearch)
                        .clip(RoundedCornerShape(50)).background(WeSeeBlue)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) { WeSeeText(stringResource(if (searching) R.string.maps_searching else R.string.maps_search), ButtonText, 11, FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun PlaceList(items: List<GeoPlace>, onPick: (GeoPlace) -> Unit) {
    val shown = items.take(8)
    val countDesc = stringResource(R.string.maps_results_count, shown.size)
    val selectLabel = stringResource(R.string.maps_result_select)
    // o "Resultados: N" é anunciado UMA vez quando a lista aparece/muda (educado); cada item é lido como nome + endereço
    Column(Modifier.fillMaxWidth().softCard(18.dp).semantics { contentDescription = countDesc; liveRegion = LiveRegionMode.Polite }) {
        shown.forEach { p ->
            Column(Modifier.fillMaxWidth().feedbackClickable(onClickLabel = selectLabel, pressedScale = 0.98f) { onPick(p) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                WeSeeText(p.title, WeSeeInk, 13, FontWeight.Bold, textAlign = TextAlign.Start)
                if (p.subtitle.isNotBlank()) WeSeeText(p.subtitle, WeSeeMid, 10, textAlign = TextAlign.Start)
            }
        }
    }
}

/** Aviso em card (permissão, GPS, "nenhum resultado"...), com ação opcional. */
@Composable
private fun NoticeCard(text: String, actionLabel: String? = null, onAction: () -> Unit = {}, live: Boolean = false) {
    // live = resultado de uma ação do usuário (busca sem resultado, erro): anunciado de forma educada, uma vez
    Row(Modifier.fillMaxWidth().softCard(18.dp).then(if (live) Modifier.politeLiveRegion() else Modifier).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        WeSeeText(text, WeSeeInk, 11, FontWeight.SemiBold, Modifier.weight(1f), textAlign = TextAlign.Start)
        if (actionLabel != null) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.feedbackClickable(onClick = onAction).clip(RoundedCornerShape(50)).background(WeSeeBlue)
                .padding(horizontal = 14.dp, vertical = 8.dp)) { WeSeeText(actionLabel, ButtonText, 11, FontWeight.SemiBold) }
        }
    }
}

/** Etapas da rota. Só entram trechos com instrução OU nome de via: nada é inventado quando o OSRM não deu informação. */
@Composable
private fun StepsPanel(steps: List<RouteStepInfo>) {
    val shown = steps.filter { localizedInstruction(it) != null || !it.streetName.isNullOrBlank() }
    if (shown.isEmpty()) return
    val title = stringResource(R.string.maps_steps_title)
    Column(
        Modifier.fillMaxWidth().heightIn(max = 170.dp).softCard(18.dp).semantics { contentDescription = title }.verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        shown.forEach { s ->
            val text = (localizedInstruction(s) ?: s.streetName.orEmpty()) + if (s.distanceMeters > 0) " · ${formatDistance(s.distanceMeters)}" else ""
            WeSeeText(text, WeSeeInk, 11, FontWeight.SemiBold, Modifier.fillMaxWidth().padding(vertical = 4.dp), textAlign = TextAlign.Start)
        }
    }
}

/** Duração falada ("cerca de 15 min"): sem o "~" do texto visual, que o TalkBack leria como símbolo. */
@Composable
private fun spokenDuration(seconds: Int): String {
    val min = maxOf(1, (seconds / 60.0).roundToInt())
    return if (min < 60) stringResource(R.string.maps_duration_min, min) else stringResource(R.string.maps_duration_hours, min / 60, min % 60)
}

/** Só aparece com o TalkBack ligado: diz onde você está (o mapa visual não é navegável por toque de forma confiável). */
@Composable
private fun MapSummaryCard(text: String) {
    Row(Modifier.fillMaxWidth().softCard(18.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        WeSeeText(text, WeSeeInk, 11, FontWeight.SemiBold, Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
    }
}

/**
 * Mapas do PCD: Google Maps SDK só desenha (mapa, marcador do destino, linha da rota). A pesquisa de destino
 * (Nominatim) e a rota (OSRM) vêm do backend; a posição vem do Fused Location Provider.
 */
@Composable
fun PcdMapsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val nav = LocalPcdNav.current
    val userStore = remember { UserStore(context) }
    val state = remember { MapsState { userStore.token } }

    val access = rememberLocationAccess()
    val user = rememberUserFix(access.hasPermission).value?.point

    var showSteps by rememberSaveable { mutableStateOf(false) }
    val touchExploration = rememberTouchExploration()
    val here = rememberAddress(user, userStore.token).value.address?.label
    val camera = rememberCameraPositionState()
    var mapLoaded by remember { mutableStateOf(false) }
    var centered by remember { mutableStateOf(false) }
    val padPx = with(LocalDensity.current) { 90.dp.roundToPx() }
    val mapStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark) }

    val doSearch: () -> Unit = {
        focus.clearFocus()
        scope.launch { state.search(user) }
    }

    // rota: origem = posição atual, destino = lugar escolhido. Só é calculada quando a pessoa toca em "Calcular rota"
    // (botão no card inferior), assim cada consulta ao servidor é uma ação confirmada.
    // centraliza na posição atual (uma vez)
    LaunchedEffect(user, mapLoaded) {
        if (user != null && mapLoaded && !centered && state.destination == null) {
            camera.animate(CameraUpdateFactory.newLatLngZoom(user, 16f)); centered = true
        }
    }
    // ao escolher o destino (antes de calcular a rota), mostra o destino no mapa junto com a posição atual
    LaunchedEffect(state.destination, mapLoaded) {
        val d = state.destination ?: return@LaunchedEffect
        if (!mapLoaded) return@LaunchedEffect
        val u = user
        if (u == null) {
            camera.animate(CameraUpdateFactory.newLatLngZoom(d.latLng, 15f))
        } else {
            val b = LatLngBounds.builder().include(u).include(d.latLng).build()
            try { camera.animate(CameraUpdateFactory.newLatLngBounds(b, padPx)) } catch (e: IllegalStateException) { }
        }
    }
    // ajusta o zoom para mostrar a rota inteira
    LaunchedEffect(state.route, mapLoaded) {
        val r = state.route
        if (r != null && mapLoaded && r.points.size > 1) {
            val b = LatLngBounds.builder()
            r.points.forEach { b.include(it) }
            user?.let { b.include(it) }
            try { camera.animate(CameraUpdateFactory.newLatLngBounds(b.build(), padPx)) } catch (e: IllegalStateException) { }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0B1622))) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // o mapa entra com fade quando carrega (antes aparecia de uma vez, claro e depois escuro) e tem nome, estado e ações acessíveis
            val mapAlpha by animateFloatAsState(if (mapLoaded) 1f else 0f, tween(Motion.Long), label = "mapFade")
            val mapDesc = stringResource(R.string.maps_map_desc)
            val locationState = stringResource(if (access.hasPermission && access.gpsEnabled) R.string.maps_state_location_on else R.string.maps_state_location_off)
            val centerLabel = stringResource(R.string.maps_action_center)
            val zoomInLabel = stringResource(R.string.maps_action_zoom_in)
            val zoomOutLabel = stringResource(R.string.maps_action_zoom_out)
            GoogleMap(
                modifier = Modifier.fillMaxSize().semantics {
                    contentDescription = mapDesc
                    stateDescription = locationState
                    customActions = listOf(
                        CustomAccessibilityAction(centerLabel) {
                            val u = user
                            if (u != null) scope.launch { camera.animate(CameraUpdateFactory.newLatLngZoom(u, 16f)) }
                            u != null
                        },
                        CustomAccessibilityAction(zoomInLabel) { scope.launch { camera.animate(CameraUpdateFactory.zoomIn()) }; true },
                        CustomAccessibilityAction(zoomOutLabel) { scope.launch { camera.animate(CameraUpdateFactory.zoomOut()) }; true },
                    )
                },
                cameraPositionState = camera,
                properties = MapProperties(isMyLocationEnabled = access.hasPermission, mapStyleOptions = mapStyle),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false, compassEnabled = false, mapToolbarEnabled = false),
                contentPadding = PaddingValues(bottom = 230.dp),
                onMapLoaded = { mapLoaded = true },
            ) {
                state.destination?.let { d -> Marker(state = remember(d) { MarkerState(d.latLng) }, title = d.title) }
                state.route?.let {
                    Polyline(
                        points = it.points,
                        color = when { it.approximate -> ApproxColor; it.walking -> RouteColor; else -> NonWalkingColor },
                        width = 14f,
                        pattern = if (it.approximate) listOf(Dash(36f), Gap(24f)) else null,
                    )
                }
            }
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - mapAlpha }.background(Color(0xFF0B1622)))

            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchCard(
                    query = state.query, searching = state.searching,
                    onQuery = { state.query = it }, onClear = { state.clear() }, onSearch = doSearch,
                )
                Appear(state.results.isNotEmpty()) {
                    PlaceList(state.results) { p -> state.select(p); focus.clearFocus() }
                }
                Appear(state.searchMessage != null) { NoticeCard(state.searchMessage.orEmpty(), live = true) }
                if (touchExploration && user != null) {
                    MapSummaryCard(if (here != null) stringResource(R.string.maps_summary_you_are, here) else stringResource(R.string.maps_summary_no_address))
                }
                when {
                    !access.hasPermission -> NoticeCard(stringResource(R.string.maps_enable_location), stringResource(R.string.maps_allow), access.requestPermission)
                    !access.gpsEnabled -> NoticeCard(stringResource(R.string.maps_gps_off), stringResource(R.string.maps_settings), access.openGpsSettings)
                    user == null -> NoticeCard(stringResource(R.string.maps_getting_location))
                }
                if (!MapsApi.isConfigured) {
                    NoticeCard(stringResource(R.string.maps_no_key))
                }
            }

            // card inferior: destino + distância/tempo + avisos
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(0f to Color.Transparent, 0.3f to WeSeeCard, 1f to WeSeeCard))
                    .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 14.dp),
            ) {
                val r = state.route
                Appear(showSteps && r != null) {
                    Column {
                        StepsPanel(r?.steps.orEmpty())
                        Spacer(Modifier.height(8.dp))
                    }
                }
                // Resumo falado: destino escolhido -> "calculando" -> "Rota para X: 1,2 km, cerca de 15 min". Educado (não interrompe) e só
                // muda quando o usuário faz algo; a posição e as atualizações automáticas não são anunciadas.
                val dest = state.destination
                val summary = when {
                    dest == null -> stringResource(R.string.maps_select_destination)
                    r != null && r.approximate -> stringResource(R.string.maps_route_summary_approx, dest.title, formatDistance(r.distanceMeters), spokenDuration(r.durationSeconds))
                    r != null -> stringResource(R.string.maps_route_summary, dest.title, formatDistance(r.distanceMeters), spokenDuration(r.durationSeconds))
                    state.routing -> stringResource(R.string.maps_selected_calculating, dest.title)
                    else -> stringResource(R.string.maps_selected_tap_calculate, dest.title)
                }
                Row(Modifier.clearAndSetSemantics { contentDescription = summary; liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.Top) {
                    WeSeeText(state.destination?.title ?: stringResource(R.string.maps_select_destination), WeSeeInk, 24, FontWeight.Bold, Modifier.weight(1f),
                        lineHeight = 28, textAlign = TextAlign.Start)
                    // distância/tempo e "Calculando..." trocam com um fade curto
                    Crossfade(targetState = r?.distanceMeters, animationSpec = tween(Motion.Medium), label = "routeInfo") { meters ->
                        if (meters != null && r != null) {
                            Row {
                                Spacer(Modifier.width(10.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    WeSeeText(formatDistance(r.distanceMeters), WeSeeInk, 22, FontWeight.Bold)
                                    WeSeeText(formatDuration(r.durationSeconds), WeSeeMid, 12, FontWeight.SemiBold)
                                }
                            }
                        } else if (state.routing) {
                            WeSeeText(stringResource(R.string.maps_calculating), WeSeeMid, 12, FontWeight.SemiBold)
                        }
                    }
                }
                if (r != null && r.approximate) {
                    WeSeeText(stringResource(R.string.route_approx_warning), ApproxColor, 10, FontWeight.Bold, Modifier.padding(top = 4.dp), textAlign = TextAlign.Start)
                    r.fallbackReason?.takeIf { it.isNotBlank() }?.let { why ->
                        WeSeeText(why, WeSeeMid, 9, textAlign = TextAlign.Start, modifier = Modifier.padding(top = 2.dp))
                    }
                } else if (r?.warning != null) {
                    WeSeeText(stringResource(R.string.route_non_walking_warning), NonWalkingColor, 10, FontWeight.Bold, Modifier.padding(top = 4.dp), textAlign = TextAlign.Start)
                }
                state.routeError?.let { err ->
                    // erro de rota: anunciado uma vez, com a opção "Tentar de novo" logo em seguida
                    Row(Modifier.padding(top = 4.dp).politeLiveRegion(), verticalAlignment = Alignment.CenterVertically) {
                        WeSeeText(err, WeSeeMid, 10, FontWeight.SemiBold, Modifier.weight(1f), textAlign = TextAlign.Start)
                        if (user != null) {
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.feedbackClickable { scope.launch { state.calculateRoute(user) } }.clip(RoundedCornerShape(50)).background(WeSeeBlue)
                                .padding(horizontal = 12.dp, vertical = 6.dp)) { WeSeeText(stringResource(R.string.maps_try_again), ButtonText, 10, FontWeight.SemiBold) }
                        }
                    }
                }
                if (state.destination != null && user == null && r == null && state.routeError == null) {
                    WeSeeText(stringResource(R.string.maps_waiting_location), WeSeeMid, 10, textAlign = TextAlign.Start,
                        modifier = Modifier.padding(top = 4.dp))
                }
                if (r?.safetyNotice != null) {
                    WeSeeText(stringResource(R.string.route_safety_notice), WeSeeMid, 9, textAlign = TextAlign.Start, modifier = Modifier.padding(top = 4.dp))
                }
                WeSeeText(stringResource(R.string.maps_attribution), WeSeeMid, 8, textAlign = TextAlign.Start,
                    modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(10.dp))
                // "Calcular rota": aparece quando há destino. Desabilitado enquanto calcula ou sem a posição atual (origem).
                Appear(state.destination != null) {
                    Column {
                        val calcStateText = when {
                            state.routing -> stringResource(R.string.maps_calculating)
                            user == null -> stringResource(R.string.maps_waiting_location)
                            else -> null
                        }
                        CalculateRouteButton(
                            label = stringResource(when { state.routing -> R.string.maps_calculating; r != null -> R.string.maps_recalculate_route; else -> R.string.maps_calculate_route }),
                            enabled = user != null && !state.routing,
                            stateText = calcStateText,
                        ) { user?.let { origin -> scope.launch { state.calculateRoute(origin) } } }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val stepsAvailable = r != null && r.steps.isNotEmpty()
                    PillButton(
                        stringResource(R.string.maps_directions), R.drawable.ic_direction, 15, enabled = stepsAvailable,
                        stateText = stringResource(when { !stepsAvailable -> R.string.maps_steps_none; showSteps -> R.string.maps_steps_shown; else -> R.string.maps_steps_hidden }),
                    ) { if (stepsAvailable) showSteps = !showSteps }
                    Spacer(Modifier.width(10.dp))
                    // "Rotas" e "Iniciar navegação" ainda não existem: ficam esmaecidos e o TalkBack diz "Em breve" (não prometem uma ação)
                    PillButton(stringResource(R.string.maps_routes), R.drawable.ic_arrow_left, 16, enabled = false, stateText = stringResource(R.string.coming_soon))
                    Spacer(Modifier.weight(1f))
                    val comingSoon = stringResource(R.string.coming_soon)
                    Box(
                        Modifier.size(78.dp).alpha(0.75f).feedbackClickable(enabled = false) { /* FUTURO: iniciar navegação */ }
                            .shadow(8.dp, CircleShape).clip(CircleShape).background(WeSeeBlue)
                            .semantics { stateDescription = comingSoon },
                        contentAlignment = Alignment.Center,
                    ) { Image(painterResource(R.drawable.ic_turn_right), stringResource(R.string.maps_start_navigation), Modifier.size(40.dp)) }
                }
            }
        }
        PcdBottomBar(PcdTab.Maps, onHome = nav.onHome, onChat = nav.onChat)
    }
}
