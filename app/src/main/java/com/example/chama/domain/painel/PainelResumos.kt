package com.example.chama.domain.painel

import com.example.chama.data.PreferenciasApp
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.domain.rifas.montarAcertoRifas
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.domain.rifas.statusDoBloco
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Resumos dos cards novos do Painel (alertas, rifas e equipe), testáveis fora da UI.

// ---------- Alertas ----------

data class AlertasPainel(
    val crismandosComMuitasFaltas: Int,
    val certidoesPendentes: Int,
    /** Limite usado na conta (ajustável em Configurações). */
    val limiteFaltas: Int = PreferenciasApp.LIMITE_FALTAS_PADRAO
) {
    val temAlerta: Boolean get() = crismandosComMuitasFaltas > 0 || certidoesPendentes > 0
}

/** [limiteFaltas]: a partir de quantas faltas o crismando entra no alerta. */
fun calcularAlertas(
    faltas: List<CrismandoFaltasInfo>,
    crismandos: List<Crismando>,
    limiteFaltas: Int = PreferenciasApp.LIMITE_FALTAS_PADRAO
): AlertasPainel =
    AlertasPainel(
        crismandosComMuitasFaltas = faltas.count { it.totalFaltas >= limiteFaltas },
        certidoesPendentes = crismandos.count { it.certidaoBatismoPendente },
        limiteFaltas = limiteFaltas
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

/** Ordenado por quem mais veio. Mesma regra dos crismandos: sem registro conta como falta; Justificado conta como presença; Não inscrito fica fora da conta. */
fun calcularFrequenciaEquipe(
    colaboradores: List<Colaborador>,
    presencas: List<PresencaColaborador>,
    encontros: List<String>
): FrequenciaEquipe {
    val datas = encontros.toSet()
    val porPessoa = presencas.filter { it.data in datas }.groupBy { it.colaboradorId }
    var baseTotal = 0
    val pessoas = colaboradores.map { c ->
        val registros = porPessoa[c.colaboradorId].orEmpty()
        val presentes = registros.count { it.status.contaComoPresenca() }
        val encontrosDaPessoa = (datas.size - registros.count { it.status.foraDaConta() }).coerceAtLeast(0)
        baseTotal += encontrosDaPessoa
        FrequenciaColaborador(
            colaborador = c,
            presentes = presentes,
            faltas = (encontrosDaPessoa - presentes).coerceAtLeast(0),
            porcentagemPresenca = if (encontrosDaPessoa > 0) presentes * 100f / encontrosDaPessoa else 100f
        )
    }.sortedWith(compareByDescending<FrequenciaColaborador> { it.presentes }.thenBy { it.colaborador.nome })
    val geral = if (baseTotal > 0) pessoas.sumOf { it.presentes } * 100f / baseTotal else 100f
    return FrequenciaEquipe(geral, pessoas)
}

/** Barras dos últimos [quantidade] encontros: quantos da equipe vieram em cada um. */
fun pontosPresencaEquipe(
    totalColaboradores: Int,
    presencas: List<PresencaColaborador>,
    encontros: List<String>,
    quantidade: Int = 5
): List<PontoFrequencia> = pontosFrequencia(
    totalPessoas = totalColaboradores,
    statusPorData = presencas.groupBy({ it.data }, { it.status }),
    encontros = encontros,
    quantidade = quantidade
)

/** "2026-06-08" → "08/06"; data inválida volta como veio. */
internal fun formatarDiaMes(dataIso: String): String =
    runCatching { LocalDate.parse(dataIso).format(DateTimeFormatter.ofPattern("dd/MM")) }.getOrDefault(dataIso)

/** "32 crismandos · 8 encontros" (singular quando for 1). */
internal fun resumoTituloPainel(crismandos: Int, encontros: Int): String {
    val c = if (crismandos == 1) "1 crismando" else "$crismandos crismandos"
    val e = if (encontros == 1) "1 encontro" else "$encontros encontros"
    return "$c · $e"
}

/** Texto explicativo da aba Certidão: quem entra na conta e o que é "dispensada". */
internal fun descricaoCertidao(naoBatizados: Int): String {
    val foraDaConta = when (naoBatizados) {
        0 -> ""
        1 -> " (1 não batizado fica de fora)"
        else -> " ($naoBatizados não batizados ficam de fora)"
    }
    return "Considera apenas os batizados$foraDaConta. " +
        "Dispensada: batizado na Diocese de Santo André, não precisa entregar a certidão."
}
