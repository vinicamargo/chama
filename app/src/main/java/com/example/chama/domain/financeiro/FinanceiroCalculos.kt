package com.example.chama.domain.financeiro

import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Valor com sinal: entrada soma, saída subtrai. */
fun Movimentacao.valorComSinal(): Long =
    if (tipo == TipoMovimentacao.ENTRADA) valorCentavos else -valorCentavos

/** Só o que vale: lançamento cancelado fica no histórico, mas fora de qualquer conta. */
fun List<Movimentacao>.validas(): List<Movimentacao> = filter { !it.cancelada }

/** Saldo de cada conta, em centavos. Conta sem movimentação não aparece. */
fun saldoPorConta(movimentacoes: List<Movimentacao>): Map<Long, Long> =
    movimentacoes.validas().groupBy { it.contaId }.mapValues { (_, lista) -> lista.sumOf { it.valorComSinal() } }

/** Saldo de cada caixa, em centavos. A chave nula junta o que foi lançado sem caixa. */
fun saldoPorCaixa(movimentacoes: List<Movimentacao>): Map<Long?, Long> =
    movimentacoes.validas().groupBy { it.caixaId }.mapValues { (_, lista) -> lista.sumOf { it.valorComSinal() } }

/** Saldo de cada caixa em cada conta, chave (caixaId, contaId). Usado nas transferências. */
fun saldoPorCaixaEConta(movimentacoes: List<Movimentacao>): Map<Pair<Long?, Long>, Long> =
    movimentacoes.validas().groupBy { it.caixaId to it.contaId }.mapValues { (_, lista) -> lista.sumOf { it.valorComSinal() } }

data class TotaisFinanceiros(val entradasCentavos: Long, val saidasCentavos: Long) {
    val resultadoCentavos: Long get() = entradasCentavos - saidasCentavos
}

/** Receitas e despesas de verdade: transferências (ex: depósito da espécie no banco) ficam de fora. */
fun totaisFinanceiros(movimentacoes: List<Movimentacao>): TotaisFinanceiros {
    val reais = movimentacoes.validas().filter { it.transferenciaId == null }
    return TotaisFinanceiros(
        entradasCentavos = reais.filter { it.tipo == TipoMovimentacao.ENTRADA }.sumOf { it.valorCentavos },
        saidasCentavos = reais.filter { it.tipo == TipoMovimentacao.SAIDA }.sumOf { it.valorCentavos }
    )
}

data class ProgressoMeta(val metaCentavos: Long, val saldoCentavos: Long) {
    val faltamCentavos: Long get() = (metaCentavos - saldoCentavos).coerceAtLeast(0)
    /** De 0 a 1. */
    val fracao: Float get() = if (metaCentavos <= 0) 1f else (saldoCentavos.toFloat() / metaCentavos).coerceIn(0f, 1f)
}

/** Nulo quando o caixa não tem meta. */
fun progressoMeta(caixa: Caixa, saldoCentavos: Long): ProgressoMeta? =
    caixa.metaCentavos?.let { ProgressoMeta(it, saldoCentavos) }

/** Lançamentos por mês, do mais recente ao mais antigo (a lista já vem ordenada por data). */
fun agruparPorMes(movimentacoes: List<Movimentacao>): List<Pair<YearMonth, List<Movimentacao>>> =
    movimentacoes
        .groupBy { runCatching { YearMonth.from(LocalDate.parse(it.data)) }.getOrDefault(YearMonth.of(1970, 1)) }
        .toList()
        .sortedByDescending { it.first }

/** Ex: "Março de 2026". */
fun rotuloMes(mes: YearMonth): String {
    val nome = mes.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("pt-BR"))
    return "${nome.replaceFirstChar { it.uppercase() }} de ${mes.year}"
}

/** Ao sair do campo: "100" vira "100,00", "1.350,5" vira "1.350,50". Texto inválido fica como está. */
fun completarCentavos(texto: String): String =
    lerValorEmCentavos(texto)?.let { formatarReais(it).removePrefix("R$ ") } ?: texto

/** Ex: 135000 → "R$ 1.350,00"; -2550 → "-R$ 25,50". Sem depender do locale do aparelho. */
fun formatarReais(centavos: Long): String {
    val absoluto = kotlin.math.abs(centavos)
    val inteiro = (absoluto / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    val sinal = if (centavos < 0) "-" else ""
    return "${sinal}R$ $inteiro,${(absoluto % 100).toString().padStart(2, '0')}"
}

private val VALOR_COM_VIRGULA = Regex("""\d{1,3}(\.\d{3})*(,\d{1,2})?|\d+(,\d{1,2})?""")
private val VALOR_COM_PONTO = Regex("""\d+\.\d{1,2}""")

/**
 * Lê um valor digitado ou vindo da planilha: "1.350,00", "R$ 159,75", "100", "0,5", "12.5".
 * Nulo quando não é um valor positivo válido com até dois decimais.
 */
fun lerValorEmCentavos(texto: String): Long? {
    val limpo = texto.replace("R$", "").replace("\u00A0", "").replace(" ", "").trim()
    val normalizado = when {
        VALOR_COM_VIRGULA.matches(limpo) -> limpo.replace(".", "").replace(',', '.')
        VALOR_COM_PONTO.matches(limpo) -> limpo
        else -> return null
    }
    // longValueExact estoura em valor fora do Long: trata como inválido
    val centavos = runCatching { normalizado.toBigDecimal().movePointRight(2).longValueExact() }.getOrNull() ?: return null
    return centavos.takeIf { it > 0 }
}

/** Nome já usado por outro item da mesma lista (sem diferenciar maiúsculas nem espaços nas pontas). */
fun nomeRepetido(nome: String, outrosNomes: List<String>): Boolean =
    outrosNomes.any { it.trim().equals(nome.trim(), ignoreCase = true) }
