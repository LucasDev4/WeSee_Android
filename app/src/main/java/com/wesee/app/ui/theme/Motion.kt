package com.wesee.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable

/**
 * Movimento do WeSee: poucas durações, curtas e naturais (nada passa de ~300 ms) e sem animações contínuas.
 * As animações de decoração respeitam "remover animações" do aparelho ([LocalReduceMotion]).
 */
object Motion {
    const val Quick = 90      // feedback ao tocar
    const val Short = 140     // saída / troca de texto
    const val Medium = 220    // entrada de telas, diálogos e blocos
    const val Long = 300      // entrada de cards
}

/** true quando o usuário pediu para remover animações (Configurações > Acessibilidade). Fornecido por [WeSeeTheme]. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Encolhe levemente e escurece ao tocar. Sem movimento (só leve transparência) quando as animações estão reduzidas. */
fun Modifier.pressFeedback(source: InteractionSource, pressedScale: Float = 0.96f): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !reduce) pressedScale else 1f, tween(Motion.Quick), label = "pressScale")
    val fade by animateFloatAsState(if (pressed) 0.88f else 1f, tween(Motion.Quick), label = "pressFade")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = fade
    }
}

/**
 * clickable com feedback ao toque (o app não usa Material, então não existia nenhum feedback visual). Mantém o papel e o
 * rótulo de ação para o TalkBack; a área de toque não muda.
 */
fun Modifier.feedbackClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .pressFeedback(source, pressedScale)
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
}

/** Mostra/esconde um bloco com fade + expansão curtos (resultados, avisos, painéis). Sem animação com "remover animações". */
@Composable
fun Appear(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduce = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible, modifier = modifier,
        enter = if (reduce) EnterTransition.None else fadeIn(tween(Motion.Medium)) + expandVertically(tween(Motion.Medium)),
        exit = if (reduce) ExitTransition.None else fadeOut(tween(Motion.Short)) + shrinkVertically(tween(Motion.Short)),
    ) { content() }
}

/** Entrada discreta (surge e sobe ~10 dp) ao aparecer na tela, com atraso escalonado por [index]. Só roda uma vez. */
fun Modifier.enterEffect(index: Int = 0, offset: Dp = 10.dp): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduce) {
            delay(index * 45L)
            progress.animateTo(1f, tween(Motion.Long, easing = FastOutSlowInEasing))
        }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offset.toPx()
    }
}
