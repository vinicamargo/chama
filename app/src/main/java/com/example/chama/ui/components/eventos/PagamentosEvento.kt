package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.ui.components.financeiro.validas
import com.example.chama.ui.components.financeiro.valorComSinal

/** Origem, no caixa do evento, onde entram os pagamentos das inscrições. */
const val CATEGORIA_INSCRICOES = "Inscrições"

enum class StatusPagamento { QUITADO, PARCIAL, PENDENTE, ISENTO, SEM_COBRANCA }

/** Quanto uma inscrição deve ([devidoCentavos] nulo: evento sem cobrança) e quanto já pagou. */
data class SituacaoPagamento(val devidoCentavos: Long?, val pagoCentavos: Long) {
    val faltaCentavos: Long get() = ((devidoCentavos ?: 0) - pagoCentavos).coerceAtLeast(0)

    val status: StatusPagamento
        get() = when {
            devidoCentavos == null -> StatusPagamento.SEM_COBRANCA
            devidoCentavos == 0L -> StatusPagamento.ISENTO
            faltaCentavos == 0L -> StatusPagamento.QUITADO
            pagoCentavos > 0 -> StatusPagamento.PARCIAL
            else -> StatusPagamento.PENDENTE
        }

    val pendente: Boolean
        get() = status == StatusPagamento.PARCIAL || status == StatusPagamento.PENDENTE

    /** Texto curto para listas; nulo quando não há cobrança. */
    val rotulo: String?
        get() = when (status) {
            StatusPagamento.QUITADO -> "Quitado"
            StatusPagamento.PARCIAL, StatusPagamento.PENDENTE -> "Falta ${formatarReais(faltaCentavos)}"
            StatusPagamento.ISENTO -> "Isento"
            StatusPagamento.SEM_COBRANCA -> null
        }
}

/** Os pagamentos válidos de uma inscrição, do mais recente ao mais antigo. */
fun pagamentosDaInscricao(movimentacoes: List<Movimentacao>, inscricaoId: Long): List<Movimentacao> =
    movimentacoes.validas()
        .filter { it.inscricaoId == inscricaoId }
        .sortedWith(compareByDescending<Movimentacao> { it.data }.thenByDescending { it.movimentacaoId })

/** Total pago por inscrição. Lançamento cancelado não conta; saída ligada à inscrição é devolução. */
fun pagoPorInscricao(movimentacoes: List<Movimentacao>): Map<Long, Long> =
    movimentacoes.validas()
        .filter { it.inscricaoId != null }
        .groupBy { it.inscricaoId!! }
        .mapValues { (_, lista) -> lista.sumOf { it.valorComSinal() } }

/** Situação de cada inscrição do evento, pela inscricaoId. */
fun situacoesDePagamento(
    evento: Evento,
    inscricoes: List<Inscricao>,
    movimentacoes: List<Movimentacao>
): Map<Long, SituacaoPagamento> {
    val pago = pagoPorInscricao(movimentacoes)
    return inscricoes.associate {
        val devido = if (evento.valorCentavos == null) null else it.valorDevidoCentavos(evento)
        it.inscricaoId to SituacaoPagamento(devido, pago[it.inscricaoId] ?: 0)
    }
}

data class ResumoFinanceiroEvento(
    val esperadoCentavos: Long,
    val arrecadadoCentavos: Long,
    val faltandoCentavos: Long,
    /** Quantas pessoas ainda devem algo. */
    val pendentes: Int
)

/**
 * [ResumoFinanceiroEvento.esperadoCentavos] e o que falta consideram só quem vai. O arrecadado conta
 * também o que os desistentes pagaram, porque o dinheiro entrou (devolução é uma saída, e desconta).
 */
fun resumoFinanceiroEvento(
    evento: Evento,
    inscricoes: List<Inscricao>,
    movimentacoes: List<Movimentacao>
): ResumoFinanceiroEvento {
    val situacoes = situacoesDePagamento(evento, inscricoes, movimentacoes)
    val ativas = inscricoes.filter { !it.desistiu }.mapNotNull { situacoes[it.inscricaoId] }
    return ResumoFinanceiroEvento(
        esperadoCentavos = ativas.sumOf { it.devidoCentavos ?: 0 },
        arrecadadoCentavos = situacoes.values.sumOf { it.pagoCentavos },
        faltandoCentavos = ativas.sumOf { it.faltaCentavos },
        pendentes = ativas.count { it.pendente }
    )
}
