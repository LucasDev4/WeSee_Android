package com.wesee.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wesee.app.R
import com.wesee.app.ui.theme.WeSeeBlue
import com.wesee.app.ui.theme.WeSeeAccent
import com.wesee.app.ui.theme.WeSeeInactive
import com.wesee.app.ui.theme.WeSeeBarBg
import com.wesee.app.ui.theme.accentTint
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.wesee.app.ui.theme.pressFeedback

enum class PcdTab { Home, Chat, Maps, Account }

/** Navegação das 4 abas do modo PCD; fornecida pela navegação do app (Home e Chat não precisam conhecê-la). */
data class PcdNav(
    val onHome: () -> Unit = {}, val onChat: () -> Unit = {},
    val onMaps: () -> Unit = {}, val onAccount: () -> Unit = {},
)
val LocalPcdNav = staticCompositionLocalOf { PcdNav() }

@Composable
/**
 * Uma aba. O texto visível é o rótulo de sempre; para o TalkBack o nome é [accessibleName] (no idioma do app) e o estado
 * "selecionado" vem de selectable(Role.Tab): o nome é lido UMA vez ("Início, aba, selecionada") e o ícone é decorativo.
 */
@Composable
internal fun NavItem(label: String, icon: Int, selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier, accessibleName: String = label) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier.fillMaxHeight().pressFeedback(source, 0.92f)
            .then(if (onClick != null) Modifier.selectable(selected = selected, interactionSource = source, indication = null, role = Role.Tab, onClick = onClick)
                  else Modifier.semantics { this.selected = selected }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (selected) Box(Modifier.width(28.dp).height(4.dp).background(WeSeeAccent, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)))
        else Spacer(Modifier.height(4.dp))
        Spacer(Modifier.height(9.dp))
        Image(painterResource(icon), null, Modifier.size(22.dp), colorFilter = if (selected) accentTint() else null)
        Spacer(Modifier.height(3.dp))
        WeSeeText(label, if (selected) WeSeeAccent else WeSeeInactive, 10, if (selected) FontWeight.Bold else FontWeight.SemiBold,
            Modifier.clearAndSetSemantics { contentDescription = accessibleName })
    }
}

/** Barra inferior do PCD (Home, Chat, Maps, Account). */
@Composable
fun PcdBottomBar(current: PcdTab, onHome: () -> Unit, onChat: () -> Unit) {
    val nav = LocalPcdNav.current
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Row(
        Modifier.fillMaxWidth().shadow(10.dp, shape).background(WeSeeBarBg, shape).navigationBarsPadding().height(62.dp).selectableGroup(),
    ) {
        NavItem("Home", if (current == PcdTab.Home) R.drawable.nav_home_selected else R.drawable.nav_home,
            current == PcdTab.Home, onHome, Modifier.weight(1f), stringResource(R.string.tab_home))
        NavItem("Chat", if (current == PcdTab.Chat) R.drawable.nav_chat_selected else R.drawable.nav_chat,
            current == PcdTab.Chat, onChat, Modifier.weight(1f), stringResource(R.string.tab_chat))
        NavItem("Maps", if (current == PcdTab.Maps) R.drawable.ic_pin_add else R.drawable.nav_maps,
            current == PcdTab.Maps, nav.onMaps, Modifier.weight(1f), stringResource(R.string.tab_maps))
        NavItem("Account", if (current == PcdTab.Account) R.drawable.ic_account else R.drawable.nav_account,
            current == PcdTab.Account, nav.onAccount, Modifier.weight(1f), stringResource(R.string.tab_account))
    }
}
