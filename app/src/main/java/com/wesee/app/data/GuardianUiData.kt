package com.wesee.app.data

data class Responsavel(val nome: String)

data class PessoaAcompanhada(
    val nome: String,
    val endereco: String,
    val ultimaAtualizacao: String,
    val latitude: Double?,
    val longitude: Double?,
)

data class Dispositivo(
    val status: String,
    val bateria: Int,
    val localizacaoAtivada: Boolean,
    val iaAtivada: Boolean,
    val conectado: Boolean = true,
)

data class Alerta(val id: Int, val tipo: String, val titulo: String, val descricao: String, val horario: String)
data class Notificacao(val id: Int, val mensagem: String, val lida: Boolean = false)

/** Tudo que as telas do Responsável exibem. [dispositivo] = null enquanto não houver status do aparelho. */
data class GuardianData(
    val responsavel: Responsavel, val pessoa: PessoaAcompanhada, val dispositivo: Dispositivo?,
    val alertas: List<Alerta>, val notificacoes: List<Notificacao>,
)

object TipoAlerta {
    const val ROTA_DIFERENTE = "rota_diferente"
    const val CHEGADA_DESTINO = "chegada_destino"
    const val SAIDA_RESIDENCIA = "saida_residencia"
}

/**
 * Monta os dados das telas do Responsável SOMENTE com informação real: a pessoa (vínculos + localização no backend) e o status
 * do aparelho (enviado pelo app do PCD). Alertas e notificações ficam VAZIOS: o backend ainda não gera esses eventos
 * (GET .../alertas responde "indisponível"), e nada é inventado no lugar.
 */
object GuardianUiData {
    fun build(responsavelNome: String?, pessoa: PessoaAcompanhada, dispositivo: Dispositivo?): GuardianData =
        GuardianData(
            responsavel = Responsavel(responsavelNome.orEmpty().trim()),
            pessoa = pessoa,
            dispositivo = dispositivo,
            alertas = emptyList(),
            notificacoes = emptyList(),
        )
}
