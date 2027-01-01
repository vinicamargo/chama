package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import java.time.LocalDate

/**
 * Transferência: o dinheiro muda de conta (ex: depósito da espécie no Nubank), de caixa, ou os dois.
 * Vira uma saída na origem e uma entrada no destino, com o mesmo transferenciaId.
 */
data class FormularioTransferencia(
    val data: LocalDate,
    val valorTexto: String = "",
    val contaOrigemId: Long? = null,
    val contaDestinoId: Long? = null,
    val caixaOrigemId: Long? = null,
    /** Verdadeiro: o dinheiro continua no mesmo caixa (só troca de conta). */
    val mesmoCaixa: Boolean = true,
    val caixaDestinoId: Long? = null,
    val descricao: String = "",
    val observacao: String = ""
) {
    val valorCentavos: Long? get() = lerValorEmCentavos(valorTexto)
    private val caixaDestinoEfetivo: Long? get() = if (mesmoCaixa) caixaOrigemId else caixaDestinoId

    fun erro(hoje: LocalDate): String? = when {
        valorTexto.isBlank() -> "Informe o valor"
        valorCentavos == null -> "Valor inválido"
        contaOrigemId == null -> "Escolha a conta de origem"
        contaDestinoId == null -> "Escolha a conta de destino"
        contaOrigemId == contaDestinoId && caixaOrigemId == caixaDestinoEfetivo -> "Origem e destino são iguais"
        data.isAfter(hoje) -> "A data não pode ser no futuro"
        else -> null
    }

    /** Saída na origem e entrada no destino; nulo se houver [erro]. */
    fun paraMovimentacoes(hoje: LocalDate, transferenciaId: String): List<Movimentacao>? {
        if (erro(hoje) != null) return null
        val base = Movimentacao(
            data = data.toString(),
            tipo = TipoMovimentacao.SAIDA,
            valorCentavos = valorCentavos!!,
            contaId = contaOrigemId!!,
            caixaId = caixaOrigemId,
            descricao = descricao.trim().ifEmpty { null },
            observacao = observacao.trim().ifEmpty { null },
            transferenciaId = transferenciaId
        )
        return listOf(base, base.copy(tipo = TipoMovimentacao.ENTRADA, contaId = contaDestinoId!!, caixaId = caixaDestinoEfetivo))
    }
}

/** Saldo de um caixa separado por conta (ex: Aparecida tem R$ 40 no Nubank e R$ 2,32 em espécie). */
fun saldoDoCaixaPorConta(movimentacoes: List<Movimentacao>, caixaId: Long): Map<Long, Long> =
    movimentacoes.validas()
        .filter { it.caixaId == caixaId }
        .groupBy { it.contaId }
        .mapValues { (_, lista) -> lista.sumOf { it.valorComSinal() } }
        .filterValues { it != 0L }

/**
 * Leva todo o saldo de um caixa para outro, conta por conta, para os saldos das contas não mudarem.
 * Parte negativa (faltou dinheiro numa conta) vai no sentido contrário. Lista vazia se o caixa estiver zerado.
 */
fun movimentacoesDeEncerramento(
    movimentacoesDoCaixa: List<Movimentacao>,
    caixaOrigemId: Long,
    caixaDestinoId: Long,
    data: LocalDate,
    transferenciaId: String,
    descricao: String
): List<Movimentacao> =
    saldoDoCaixaPorConta(movimentacoesDoCaixa, caixaOrigemId).flatMap { (contaId, saldo) ->
        val base = Movimentacao(
            data = data.toString(),
            tipo = TipoMovimentacao.SAIDA,
            valorCentavos = kotlin.math.abs(saldo),
            contaId = contaId,
            transferenciaId = transferenciaId,
            descricao = descricao
        )
        val (sai, entra) = if (saldo > 0) caixaOrigemId to caixaDestinoId else caixaDestinoId to caixaOrigemId
        listOf(base.copy(caixaId = sai), base.copy(tipo = TipoMovimentacao.ENTRADA, caixaId = entra))
    }

/** Como uma transferência aparece no histórico: uma linha só, com origem → destino. */
data class ResumoTransferencia(val titulo: String, val trajeto: String, val valorCentavos: Long)

fun resumirTransferencia(
    grupo: List<Movimentacao>,
    nomeConta: Map<Long, String>,
    nomeCaixa: Map<Long, String>
): ResumoTransferencia {
    val saidas = grupo.filter { it.tipo == TipoMovimentacao.SAIDA }
    val entradas = grupo.filter { it.tipo == TipoMovimentacao.ENTRADA }
    fun nomes(ids: List<Long?>, nomesPorId: Map<Long, String>, vazio: String) =
        ids.distinct().joinToString(", ") { id -> id?.let { nomesPorId[it] } ?: vazio }

    val contasIguais = saidas.map { it.contaId }.toSet() == entradas.map { it.contaId }.toSet()
    val caixasIguais = saidas.map { it.caixaId }.toSet() == entradas.map { it.caixaId }.toSet()
    val trajetoContas = "${nomes(saidas.map { it.contaId }, nomeConta, "?")} → ${nomes(entradas.map { it.contaId }, nomeConta, "?")}"
    val trajetoCaixas = "${nomes(saidas.map { it.caixaId }, nomeCaixa, "Sem caixa")} → ${nomes(entradas.map { it.caixaId }, nomeCaixa, "Sem caixa")}"
    val trajeto = when {
        contasIguais -> trajetoCaixas
        caixasIguais -> trajetoContas
        else -> "$trajetoContas · $trajetoCaixas"
    }
    val primeira = grupo.minByOrNull { it.movimentacaoId }
    return ResumoTransferencia(
        titulo = primeira?.descricao ?: "Transferência",
        trajeto = trajeto,
        valorCentavos = saidas.sumOf { it.valorCentavos }
    )
}
