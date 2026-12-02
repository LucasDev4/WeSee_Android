package com.wesee.app.ui.screens.guardian.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wesee.app.ui.screens.links.LinksController
import com.wesee.app.ui.screens.links.LinksModal
import com.wesee.app.ui.screens.profile.LinksOption
import com.wesee.app.data.UserStore
import com.wesee.app.network.ApiResult
import com.wesee.app.network.AtlasApi
import com.wesee.app.network.UserType
import com.wesee.app.network.VinculoItem
import com.wesee.app.ui.screens.guardian.components.GuardianBottomBar
import com.wesee.app.ui.screens.guardian.components.GuardianTab
import com.wesee.app.ui.screens.profile.ProfileContent
import androidx.compose.ui.res.stringResource
import com.wesee.app.R
import com.wesee.app.ui.screens.links.LinksStep

/**
 * Perfil do Responsável. Nome e inicial vêm da sessão; "Responsável por" lista as pessoas REALMENTE vinculadas (GET /api/vinculos).
 * Não há localização do próprio responsável (o app não a coleta), então essa linha não é exibida. Foto, vínculos, configurações e Logout têm ação.
 */
@Composable
fun GuardianProfileScreen(
    userStore: UserStore,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onMaps: () -> Unit,
    onLogout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val links = remember { LinksController(scope, userStore, isGuardian = true) }
    // pessoas vinculadas de verdade (null = carregando/erro; vazio = ninguém vinculado)
    var linked by remember { mutableStateOf<List<VinculoItem>?>(null) }
    LaunchedEffect(userStore.token, links.items) {
        val token = userStore.token ?: return@LaunchedEffect
        val r = AtlasApi.listarVinculos(token)
        if (r is ApiResult.Success) linked = r.value.filter { it.status == "ATIVO" && it.tipo == UserType.PCD_VISUAL }
    }
    val names = linked
    val relation = when {
        names == null -> ""
        names.isEmpty() -> stringResource(R.string.profile_guardian_none)
        else -> stringResource(R.string.profile_guardian_of, names.joinToString(", ") { it.nome })
    }
    ProfileContent(
        userStore = userStore,
        locationText = "",
        relationText = relation,
        onBack = onBack, onLogout = onLogout, showName = false,
        linksOption = LinksOption(stringResource(R.string.opt_linked_people)) { links.open() },
        overlay = { LinksModal(links) },
        backgroundHidden = links.step != LinksStep.Closed,
    ) { GuardianBottomBar(GuardianTab.Account, onHome = onHome, onMaps = onMaps, onAccount = {}) }
}
