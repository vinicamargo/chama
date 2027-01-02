package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import java.time.LocalDate

/** Os dois jeitos de mudar dinheiro de lugar. Saque (banco → espécie) não é usado. */
enum class TipoTransferencia(val rotulo: String) {
    /** Mesma conta: o dinheiro passa a ser de outro caixa. */
    ENTRE_CAIXAS("Entre caixas"),
    /** Mesmo caixa: o dinheiro muda de conta (ex: espécie depositada no Nubank). */
    DEPOSITO("Depósito")
}

/**
 * Transferência entre caixas ou depósito. Vira uma saída na origem e uma entrada no destino,
 * com o mesmo transferenciaId; mexe nos saldos, mas não conta como entrada nem saída.
 */
data class FormularioTransferencia(
    val data: LocalDate,
    val tipo: TipoTransferencia = TipoTransferencia.ENTRE_CAIXAS,
    val valorTexto: String = "",
    /** Entre caixas: a conta onde o dinheiro está (e continua). Depósito: de onde sai. */
    val contaOrigemId: Long? = null,
    /** Só no depósito. */
    val contaDestinoId: Long? = null,
    /** Entre caixas: de onde sai. Depósito: o caixa do dinheiro depositado. */
    val caixaOrigemId: Long? = null,
    /** Só entre caixas. */
    val caixaDestinoId: Long? = null,
    val descricao: String = "",
    val observacao: String = ""
) {
    val valorCentavos: Long? get() = lerValorEmCentavos(valorTexto)
    private val entreCaixas get() = tipo == TipoTransferencia.ENTRE_CAIXAS
    val contaDestinoEfetiva: Long? get() = if (entreCaixas) contaOrigemId else contaDestinoId
    val caixaDestinoEfetivo: Long? get() = if (entreCaixas) caixaDestinoId else caixaOrigemId

    fun erro(hoje: LocalDate): String? = when {
        valorTexto.isBlank() -> "Informe o valor"
        valorCentavos == null -> "Valor inválido"
        entreCaixas && caixaOrigemId == null -> "Escolha o caixa de origem"
        entreCaixas && contaOrigemId == null -> "Escolha a conta"
        entreCaixas && caixaDestinoId == null -> "Escolha o caixa de destino"
        entreCaixas && caixaOrigemId == caixaDestinoId -> "Escolha caixas diferentes"
        !entreCaixas && contaOrigemId == null -> "Escolha de qual conta sai"
        !entreCaixas && contaDestinoId == null -> "Escolha a conta de destino"
        !entreCaixas && contaOrigemId == contaDestinoId -> "Escolha contas diferentes"
        !entreCaixas && caixaOrigemId == null -> "Escolha o caixa"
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
        return listOf(base, base.copy(tipo = TipoMovimentacao.ENTRADA, contaId = contaDestinoEfetiva!!, caixaId = caixaDestinoEfetivo))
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
    val tituloPadrao = when {
        contasIguais && !caixasIguais -> "Transferência entre caixas"
        caixasIguais && !contasIguais -> "Depósito"
        else -> "Transferência"
    }
    return ResumoTransferencia(
        titulo = primeira?.descricao ?: tituloPadrao,
        trajeto = trajeto,
        valorCentavos = saidas.sumOf { it.valorCentavos }
    )
}
