package com.example.chama.data.entity

import org.junit.Assert.assertEquals
import org.junit.Test

class PresencaConvertersTest {

    private val converters = PresencaConverters()

    @Test
    fun fromStatus_gravaNomeDoEnum() {
        StatusPresenca.entries.forEach { status ->
            assertEquals(status.name, converters.fromStatus(status))
        }
    }

    @Test
    fun toStatus_leNomeValido() {
        StatusPresenca.entries.forEach { status ->
            assertEquals(status, converters.toStatus(status.name))
        }
    }

    @Test
    fun toStatus_valorDesconhecido_viraFalta() {
        assertEquals(StatusPresenca.FALTA, converters.toStatus("true"))
        assertEquals(StatusPresenca.FALTA, converters.toStatus(""))
    }

    @Test
    fun presenca_statusPadraoEhFalta() {
        val presenca = Presenca(crismandoId = 1L, data = "2026-09-20")
        assertEquals(StatusPresenca.FALTA, presenca.status)
        assertEquals("F", presenca.status.sigla)
    }
}
