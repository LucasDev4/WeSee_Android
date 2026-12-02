package com.wesee.app.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Estado do aparelho do PCD que só a tela de origem conhece e que o compartilhamento de status precisa enviar.
 * [aiActive] = a câmera/IA da Home está rodando de verdade (HomeScreen liga e desliga). É estado do Compose:
 * mudar dispara o envio imediato do status (PcdLocationSharing).
 */
object LiveStatus {
    var aiActive by mutableStateOf(false)
}
