package com.example.chama.ui.components.painel

import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.screens.CrismandoFaltasInfo
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// Cálculos do Painel Gerencial, fora dos composables para poderem ser testados.
// "Hoje" sempre vem de fora (viewModel.dataDeHoje), que permite simular a data em dev.

/** Justificado conta como presença: é quem chegou atrasado e não é descontado por isso. */
internal fun StatusPresenca.contaComoPresenca(): Boolean =
    this == StatusPresenca.PRESENTE || this == StatusPresenca.JUSTIFICADO

/**
 * Não inscrito fica fora da conta: a pessoa ainda não era da turma naquele encontro
 * (ex.: faltas abonadas de quem entrou depois). Não entra nem como presença nem como falta.
 */
internal fun StatusPresenca.foraDaConta(): Boolean = this == StatusPresenca.NAO_INSCRITO

data class FrequenciaEncontro(
    val presentes: Int,
    val faltas: Int,
    val porcentagem: Float
)

/**
 * Frequência de um encontro: [totalPessoas] menos os "fora da conta" formam a base;
 * quem não tem registro conta como falta. Base vazia dá 0%.
 */
fun frequenciaDoEncontro(totalPessoas: Int, statusDoDia: List<StatusPresenca>): FrequenciaEncontro {
    val base = (totalPessoas - statusDoDia.count { it.foraDaConta() }).coerceAtLeast(0)
    val presentes = statusDoDia.count { it.contaComoPresenca() }
    return FrequenciaEncontro(
        presentes = presentes,
        faltas = (base - presentes).coerceAtLeast(0),
        porcentagem = if (base > 0) presentes * 100f / base else 0f
    )
}

/**
 * Barras do gráfico de evolução (crismandos e equipe): os últimos [quantidade] encontros em
 * ordem cronológica, cada um com a regra de [frequenciaDoEncontro].
 */
fun pontosFrequencia(
    totalPessoas: Int,
    statusPorData: Map<String, List<StatusPresenca>>,
    encontros: List<String>,
    quantidade: Int = 5
): List<PontoFrequencia> = encontros.sorted().takeLast(quantidade).map { data ->
    val dia = frequenciaDoEncontro(totalPessoas, statusPorData[data].orEmpty())
    PontoFrequencia(
        dataIso = data,
        dataFormatada = formatarDiaMes(data),
        porcentagem = dia.porcentagem,
        quantidadePresentes = dia.presentes
    )
}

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

/** Sem registro no dia conta como falta; Não inscrito sai da base. Sem nada a contar, a frequência é 100%. */
fun calcularMetricasGerais(
    totalCrismandos: Int,
    presencas: List<Presenca>,
    encontros: List<String>
): MetricasGerais {
    val datas = encontros.toSet()
    val doPeriodo = presencas.filter { it.data in datas }
    val base = (totalCrismandos * datas.size - doPeriodo.count { it.status.foraDaConta() }).coerceAtLeast(0)
    val presentes = doPeriodo.count { it.status.contaComoPresenca() }
    val faltas = (base - presentes).coerceAtLeast(0)
    return MetricasGerais(
        encontros = datas.size,
        porcentagemPresenca = if (base > 0) presentes * 100f / base else 100f,
        mediaFaltasPorEncontro = if (datas.isNotEmpty()) faltas.toFloat() / datas.size else 0f
    )
}

fun calcularFaltasPorCrismando(
    crismandos: List<Crismando>,
    presencas: List<Presenca>,
    encontros: List<String>
): List<CrismandoFaltasInfo> {
    val datas = encontros.toSet()
    val porCrismando = presencas.filter { it.data in datas }.groupBy { it.crismandoId }
    return crismandos.map { crismando ->
        val registros = porCrismando[crismando.crismandoId].orEmpty()
        val presentes = registros.count { it.status.contaComoPresenca() }
        // Encontros em que era da turma (os "Não inscrito" saem da conta)
        val encontrosDaPessoa = (datas.size - registros.count { it.status.foraDaConta() }).coerceAtLeast(0)
        CrismandoFaltasInfo(
            crismando = crismando,
            totalFaltas = (encontrosDaPessoa - presentes).coerceAtLeast(0),
            totalPresentes = presentes,
            porcentagemPresenca = if (encontrosDaPessoa > 0) presentes * 100f / encontrosDaPessoa else 100f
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

// ---------- Acessibilidade: descrição dos gráficos para o leitor de tela ----------

/** "Faixa etária, 30 no total: 13 - 15 anos, 12 (40%); 16 - 17 anos, 18 (60%)". */
fun descricaoGraficoFatias(titulo: String, fatias: List<Pair<String, Int>>): String {
    val total = fatias.sumOf { it.second }
    if (total == 0) return "$titulo: sem dados"
    val partes = fatias.joinToString("; ") { (rotulo, qtd) -> "$rotulo, $qtd (${(qtd * 100f / total).roundToInt()}%)" }
    return "$titulo, $total no total: $partes"
}

/** "Presença nos últimos encontros: 08/06, 18 presentes, 75%; 15/06, 1 presente, 5%". */
fun descricaoGraficoBarras(titulo: String, pontos: List<PontoFrequencia>): String {
    if (pontos.isEmpty()) return "$titulo: sem encontros"
    val partes = pontos.joinToString("; ") { p ->
        val presentes = if (p.quantidadePresentes == 1) "1 presente" else "${p.quantidadePresentes} presentes"
        "${p.dataFormatada}, $presentes, ${p.porcentagem.roundToInt()}%"
    }
    return "$titulo: $partes"
}
