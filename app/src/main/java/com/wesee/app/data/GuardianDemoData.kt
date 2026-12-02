package com.wesee.app.data

import com.wesee.app.R
import com.wesee.app.settings.tr

/**
 * A pessoa acompanhada vem dos vínculos e da localização guardada pelo backend.
 * O status do dispositivo, os alertas e as notificações abaixo são demonstrativos.
 */
object GuardianDemoData {
    fun build(
        responsavelNome: String?,
        pessoa: PessoaAcompanhada,
    ): GuardianData {
        return GuardianData(
            responsavel = Responsavel(responsavelNome.orEmpty().trim()),
            pessoa = pessoa,
            dispositivo = Dispositivo(
                status = tr(R.string.status_connected),
                bateria = 82,
                localizacaoAtivada = true,
                iaAtivada = true,
            ),
            alertas = listOf(
                Alerta(
                    1,
                    TipoAlerta.ROTA_DIFERENTE,
                    tr(R.string.demo_alert_1_title),
                    tr(R.string.demo_alert_1_desc),
                    tr(R.string.demo_alert_1_time),
                ),
                Alerta(
                    2,
                    TipoAlerta.CHEGADA_DESTINO,
                    tr(R.string.demo_alert_2_title),
                    tr(R.string.demo_alert_2_desc),
                    tr(R.string.demo_alert_2_time),
                ),
                Alerta(
                    3,
                    TipoAlerta.SAIDA_RESIDENCIA,
                    tr(R.string.demo_alert_3_title),
                    tr(R.string.demo_alert_3_desc),
                    tr(R.string.demo_alert_3_time),
                ),
            ),
            notificacoes = listOf(
                Notificacao(1, tr(R.string.demo_notif_1, pessoa.nome)),
                Notificacao(2, tr(R.string.demo_notif_2, pessoa.nome)),
                Notificacao(3, tr(R.string.demo_notif_3, pessoa.nome)),
            ),
        )
    }
}
