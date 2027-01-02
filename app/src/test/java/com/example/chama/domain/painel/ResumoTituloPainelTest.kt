package com.example.chama.domain.painel

import org.junit.Assert.assertEquals
import org.junit.Test

class ResumoTituloPainelTest {

    @Test
    fun resumoTituloPainel_singularEPlural() {
        assertEquals("32 crismandos · 8 encontros", resumoTituloPainel(32, 8))
        assertEquals("1 crismando · 1 encontro", resumoTituloPainel(1, 1))
        assertEquals("0 crismandos · 0 encontros", resumoTituloPainel(0, 0))
    }
}
