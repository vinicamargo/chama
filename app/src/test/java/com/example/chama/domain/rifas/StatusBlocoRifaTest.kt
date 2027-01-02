package com.example.chama.domain.rifas

import com.example.chama.data.entity.Rifa
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusBlocoRifaTest {

    private fun bloco(vendedorId: Long?, pagas: Int): List<Rifa> =
        (1..10).map { n -> Rifa(numero = n, bloco = 1, vendedorId = vendedorId, estaPaga = n <= pagas) }

    @Test
    fun semVendedorENenhumaPaga_livre() {
        assertEquals(StatusBloco.LIVRE, statusDoBloco(bloco(vendedorId = null, pagas = 0)))
    }

    @Test
    fun comVendedorENenhumaPaga_pendente() {
        assertEquals(StatusBloco.PENDENTE, statusDoBloco(bloco(vendedorId = 7L, pagas = 0)))
    }

    @Test
    fun algumasPagas_parcial() {
        assertEquals(StatusBloco.PARCIAL, statusDoBloco(bloco(vendedorId = 7L, pagas = 1)))
        assertEquals(StatusBloco.PARCIAL, statusDoBloco(bloco(vendedorId = 7L, pagas = 9)))
    }

    @Test
    fun todasPagas_pago() {
        assertEquals(StatusBloco.PAGO, statusDoBloco(bloco(vendedorId = 7L, pagas = 10)))
    }

    @Test
    fun blocoVazio_livre() {
        assertEquals(StatusBloco.LIVRE, statusDoBloco(emptyList()))
    }
}
