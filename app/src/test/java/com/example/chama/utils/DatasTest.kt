package com.example.chama.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DatasTest {

    @Test
    fun formataDataIso() {
        assertEquals("08/06", diaMes("2026-06-08"))
        assertEquals("08/06/2026", diaMesAno("2026-06-08"))
        assertEquals("08/06/2026", LocalDate.of(2026, 6, 8).diaMesAno())
    }

    @Test
    fun dataInvalida_voltaComoVeio() {
        assertEquals("lixo", diaMes("lixo"))
        assertEquals("lixo", diaMesAno("lixo"))
        assertNull(lerData("2026-02-30"))
    }
}
