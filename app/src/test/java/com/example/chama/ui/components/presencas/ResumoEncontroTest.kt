package com.example.chama.ui.components.presencas

import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumoEncontroTest {

    private fun presenca(id: Long, status: StatusPresenca) =
        Presenca(crismandoId = id, data = "2026-03-15", status = status)

    @Test
    fun resumo_contaPresentesEIgnoraNaoInscritos() {
        val resumo = resumoDoEncontro(
            listOf(
                presenca(1, StatusPresenca.PRESENTE),
                presenca(2, StatusPresenca.PRESENTE),
                presenca(3, StatusPresenca.FALTA),
                presenca(4, StatusPresenca.JUSTIFICADO),
                presenca(5, StatusPresenca.NAO_INSCRITO)
            )
        )

        assertEquals(ResumoEncontro(presentes = 2, inscritos = 4), resumo)
    }

    @Test
    fun resumo_listaVazia() {
        assertEquals(ResumoEncontro(0, 0), resumoDoEncontro(emptyList()))
    }
}
