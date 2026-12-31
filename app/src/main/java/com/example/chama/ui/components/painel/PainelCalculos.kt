package com.example.chama.ui.components.painel

import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.screens.CrismandoFaltasInfo
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

// Cálculos do Painel Gerencial, fora dos composables para poderem ser testados.
// "Hoje" sempre vem de fora (viewModel.dataDeHoje), que permite simular a data em dev.

/**
 * Conta como presença tudo que não é falta: Justificado e Não Inscrito são casos de
 * quem chegou atrasado e não é descontado por isso.
 */
internal fun StatusPresenca.contaComoPresenca(): Boolean = this != StatusPresenca.FALTA

/** Encontros com chamada até hoje (inclusive), ignorando datas inválidas. */
fun encontrosAteHoje(diasComChamada: List<String>, hoje: LocalDate): List<String> =
    diasComChamada.filter { dia ->
        runCatching { LocalDate.parse(dia) <= hoje }.getOrDefault(false)
    }

data class MetricasGerais(
    val encontros: Int,
    val porcentagemPresenca: Float,
    val mediaFaltasPorEncontro: Float
)

/** Sem registro no dia conta como falta. Sem encontros ainda, a frequência é 100%. */
fun calcularMetricasGerais(
    totalCrismandos: Int,
    presencas: List<Presenca>,
    encontros: List<String>
): MetricasGerais {
    val datas = encontros.toSet()
    val totalPossivel = totalCrismandos * datas.size
    val presentes = presencas.count { it.data in datas && it.status.contaComoPresenca() }
    val faltas = (totalPossivel - presentes).coerceAtLeast(0)
    return MetricasGerais(
        encontros = datas.size,
        porcentagemPresenca = if (totalPossivel > 0) presentes * 100f / totalPossivel else 100f,
        mediaFaltasPorEncontro = if (datas.isNotEmpty()) faltas.toFloat() / datas.size else 0f
    )
}

fun calcularFaltasPorCrismando(
    crismandos: List<Crismando>,
    presencas: List<Presenca>,
    encontros: List<String>
): List<CrismandoFaltasInfo> {
    val datas = encontros.toSet()
    val presentesPorCrismando = presencas
        .filter { it.data in datas && it.status.contaComoPresenca() }
        .groupingBy { it.crismandoId }
        .eachCount()
    return crismandos.map { crismando ->
        val presentes = presentesPorCrismando[crismando.crismandoId] ?: 0
        CrismandoFaltasInfo(
            crismando = crismando,
            totalFaltas = (datas.size - presentes).coerceAtLeast(0),
            totalPresentes = presentes,
            porcentagemPresenca = if (datas.isNotEmpty()) presentes * 100f / datas.size else 100f
        )
    }
}

/** Idade na data informada; null sem data de nascimento válida. */
fun idadeEm(crismando: Crismando, hoje: LocalDate): Int? = runCatching {
    crismando.dataNascimento?.let { Period.between(LocalDate.parse(it), hoje).years }
}.getOrNull()

internal const val FAIXA_MENOR_13 = "< 13 anos"
internal const val FAIXA_26_MAIS = "26+ anos"
private val FAIXAS_BASE = listOf(FAIXA_MENOR_13, "13 - 15 anos", "16 - 17 anos", "18 - 19 anos", "20 - 25 anos")

internal fun faixaEtaria(idade: Int): String = when {
    idade < 13 -> FAIXA_MENOR_13
    idade <= 15 -> "13 - 15 anos"
    idade <= 17 -> "16 - 17 anos"
    idade <= 19 -> "18 - 19 anos"
    idade <= 25 -> "20 - 25 anos"
    else -> FAIXA_26_MAIS
}

/**
 * Agrupa por faixa etária, na ordem das faixas. As faixas base sempre aparecem (mesmo
 * vazias); "26+" só quando há alguém. Quem não tem data de nascimento fica de fora.
 */
fun agruparPorFaixaEtaria(crismandos: List<Crismando>, hoje: LocalDate): Map<String, List<CrismandoComIdade>> {
    val porFaixa = crismandos
        .mapNotNull { c -> idadeEm(c, hoje)?.let { CrismandoComIdade(c, it) } }
        .groupBy { faixaEtaria(it.idadeExata) }
    val mapa = linkedMapOf<String, List<CrismandoComIdade>>()
    FAIXAS_BASE.forEach { mapa[it] = porFaixa[it].orEmpty() }
    porFaixa[FAIXA_26_MAIS]?.let { mapa[FAIXA_26_MAIS] = it }
    return mapa
}

/** Aniversários nos próximos [janelaDias] dias (hoje incluso). Quem nasceu em 29/02 faz em 28/02 nos anos comuns. */
fun proximosAniversariantes(
    crismandos: List<Crismando>,
    hoje: LocalDate,
    janelaDias: Long = 30
): List<AniversarianteInfo> = crismandos.mapNotNull { crismando ->
    val nascimento = crismando.dataNascimento
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return@mapNotNull null
    // withYear já ajusta 29/02 para 28/02 em ano não bissexto
    var proximo = nascimento.withYear(hoje.year)
    if (proximo.isBefore(hoje)) proximo = nascimento.withYear(hoje.year + 1)
    val dias = ChronoUnit.DAYS.between(hoje, proximo)
    if (dias !in 0..janelaDias) return@mapNotNull null
    AniversarianteInfo(
        crismando = crismando,
        dataAniversario = proximo,
        diasRestantes = dias,
        // Diferença de anos (e não Period): em 28/02 quem nasceu em 29/02 já completa o ano
        idadeQueVaiFazer = proximo.year - nascimento.year
    )
}.sortedBy { it.diasRestantes }

/**
 * Divisão de uma aba do card de Vida Sacramental.
 * [base] é quem entra na conta; na Certidão só os batizados (quem não é batizado não tem certidão).
 */
data class ResumoSacramento(
    val sim: List<Crismando>,
    val nao: List<Crismando>,
    val foraDaConta: Int
) {
    val base: Int get() = sim.size + nao.size
}

fun resumoSacramento(tipo: TipoSacramentoGrafico, crismandos: List<Crismando>): ResumoSacramento =
    when (tipo) {
        is TipoSacramentoGrafico.Batismo -> crismandos.partition { it.isBatizado }
            .let { (sim, nao) -> ResumoSacramento(sim, nao, foraDaConta = 0) }
        is TipoSacramentoGrafico.Comunhao -> crismandos.partition { it.temPrimeiraComunhao }
            .let { (sim, nao) -> ResumoSacramento(sim, nao, foraDaConta = 0) }
        is TipoSacramentoGrafico.Certidao -> {
            val batizados = crismandos.filter { it.isBatizado }
            val (sim, nao) = batizados.partition { it.certidaoBatismoRegular }
            ResumoSacramento(sim, nao, foraDaConta = crismandos.size - batizados.size)
        }
    }
