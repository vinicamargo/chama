package com.example.chama.ui.components.painel

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.ui.components.rifas.montarAcertoRifas
import com.example.chama.ui.screens.CrismandoFaltasInfo
import com.example.chama.ui.screens.StatusBloco
import com.example.chama.ui.screens.statusDoBloco
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Resumos dos cards novos do Painel (alertas, rifas e equipe), testáveis fora da UI.

// ---------- Alertas ----------

/** A partir de quantas faltas o crismando entra no alerta do topo. */
const val LIMITE_FALTAS_ALERTA = 3

data class AlertasPainel(
    val crismandosComMuitasFaltas: Int,
    val certidoesPendentes: Int
) {
    val temAlerta: Boolean get() = crismandosComMuitasFaltas > 0 || certidoesPendentes > 0
}

fun calcularAlertas(faltas: List<CrismandoFaltasInfo>, crismandos: List<Crismando>): AlertasPainel =
    AlertasPainel(
        crismandosComMuitasFaltas = faltas.count { it.totalFaltas >= LIMITE_FALTAS_ALERTA },
        certidoesPendentes = crismandos.count { it.certidaoBatismoPendente }
    )

// ---------- Rifas ----------

data class ResumoRifasPainel(
    val totalBlocos: Int,
    val valorRecebido: Double,
    val valorAReceber: Double,
    val blocosPendentes: Int,
    val blocosParciais: Int,
    val blocosADevolver: Int
) {
    val progressoRecebido: Float
        get() = (valorRecebido + valorAReceber).let { total -> if (total > 0) (valorRecebido / total).toFloat() else 0f }
}

/** Mesmas regras da tela de Rifas: a receber só conta blocos com vendedor; devolução só vale para o vendedor atual. */
fun resumoRifasPainel(rifas: List<Rifa>, devolucoes: Map<Int, DevolucaoBloco>): ResumoRifasPainel {
    // Os nomes dos vendedores não importam para as contagens
    val acerto = montarAcertoRifas(rifas, vendedores = emptyMap(), devolucoes = devolucoes)
    val status = rifas.groupBy { it.bloco }.values.map { statusDoBloco(it) }
    return ResumoRifasPainel(
        totalBlocos = acerto.totalBlocos,
        valorRecebido = acerto.valorRecebido,
        valorAReceber = acerto.valorPendente,
        blocosPendentes = status.count { it == StatusBloco.PENDENTE },
        blocosParciais = status.count { it == StatusBloco.PARCIAL },
        blocosADevolver = acerto.linhasADevolver.size
    )
}

/** Texto do alerta financeiro; null quando todos os blocos com vendedor já voltaram. */
fun textoAlertaDevolucao(blocosADevolver: Int): String? = when (blocosADevolver) {
    0 -> null
    1 -> "1 bloco de rifa ainda não devolvido"
    else -> "$blocosADevolver blocos de rifa ainda não devolvidos"
}

// ---------- Equipe (colaboradores) ----------

data class FrequenciaColaborador(
    val colaborador: Colaborador,
    val presentes: Int,
    val faltas: Int,
    val porcentagemPresenca: Float
)

data class FrequenciaEquipe(
    val porcentagemGeral: Float,
    val pessoas: List<FrequenciaColaborador>
)

/** Ordenado por quem mais veio. Mesma regra dos crismandos: sem registro conta como falta; Justificado/Não inscrito contam como presença. */
fun calcularFrequenciaEquipe(
    colaboradores: List<Colaborador>,
    presencas: List<PresencaColaborador>,
    encontros: List<String>
): FrequenciaEquipe {
    val datas = encontros.toSet()
    val presentesPorPessoa = presencas
        .filter { it.data in datas && it.status.contaComoPresenca() }
        .groupingBy { it.colaboradorId }
        .eachCount()
    val pessoas = colaboradores.map { c ->
        val presentes = presentesPorPessoa[c.colaboradorId] ?: 0
        FrequenciaColaborador(
            colaborador = c,
            presentes = presentes,
            faltas = (datas.size - presentes).coerceAtLeast(0),
            porcentagemPresenca = if (datas.isNotEmpty()) presentes * 100f / datas.size else 100f
        )
    }.sortedWith(compareByDescending<FrequenciaColaborador> { it.presentes }.thenBy { it.colaborador.nome })
    val possivel = colaboradores.size * datas.size
    val geral = if (possivel > 0) pessoas.sumOf { it.presentes } * 100f / possivel else 100f
    return FrequenciaEquipe(geral, pessoas)
}

/** Barras dos últimos [quantidade] encontros: quantos da equipe vieram em cada um. */
fun pontosPresencaEquipe(
    totalColaboradores: Int,
    presencas: List<PresencaColaborador>,
    encontros: List<String>,
    quantidade: Int = 5
): List<PontoFrequencia> = encontros.sorted().takeLast(quantidade).map { data ->
    val presentes = presencas.count { it.data == data && it.status.contaComoPresenca() }
    PontoFrequencia(
        dataIso = data,
        dataFormatada = formatarDiaMes(data),
        porcentagem = if (totalColaboradores > 0) presentes * 100f / totalColaboradores else 0f,
        quantidadePresentes = presentes
    )
}

/** "2026-06-08" → "08/06"; data inválida volta como veio. */
internal fun formatarDiaMes(dataIso: String): String =
    runCatching { LocalDate.parse(dataIso).format(DateTimeFormatter.ofPattern("dd/MM")) }.getOrDefault(dataIso)
