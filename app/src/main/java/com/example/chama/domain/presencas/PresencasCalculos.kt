package com.example.chama.domain.presencas

import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca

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
