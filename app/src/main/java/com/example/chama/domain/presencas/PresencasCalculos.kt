package com.example.chama.domain.presencas

import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.utils.removerAcentos

enum class FiltroPresenca {
    TODOS, PRESENTES, AUSENTES
}

/** Presentes e inscritos de um encontro (quem não estava inscrito não entra na conta). */
data class ResumoEncontro(val presentes: Int, val inscritos: Int)

fun resumoDoEncontro(presencas: List<Presenca>): ResumoEncontro {
    val inscritos = presencas.filter { it.status != StatusPresenca.NAO_INSCRITO }
    return ResumoEncontro(
        presentes = inscritos.count { it.status == StatusPresenca.PRESENTE },
        inscritos = inscritos.size
    )
}

/**
 * Filtro da tela de presenças: nome (sem acento) e situação no encontro.
 * Presente inclui justificados e não inscritos; ausente é só falta.
 */
fun <T> filtrarPorNomeEPresenca(
    lista: List<T>,
    nome: (T) -> String,
    status: (T) -> StatusPresenca,
    busca: String,
    filtro: FiltroPresenca
): List<T> {
    val buscaLimpa = busca.removerAcentos()
    val porNome = if (busca.isBlank()) lista
    else lista.filter { nome(it).removerAcentos().contains(buscaLimpa, ignoreCase = true) }
    return when (filtro) {
        FiltroPresenca.TODOS -> porNome
        FiltroPresenca.PRESENTES -> porNome.filter { status(it) != StatusPresenca.FALTA }
        FiltroPresenca.AUSENTES -> porNome.filter { status(it) == StatusPresenca.FALTA }
    }
}
