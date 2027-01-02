package com.example.chama.domain.rifas

import com.example.chama.data.entity.Rifa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltroBlocoTest {

    private fun bloco(vendedorId: Long?, pagas: Int) =
        (1..10).map { Rifa(numero = it, bloco = 1, vendedorId = vendedorId, estaPaga = it <= pagas) }

    @Test
    fun devolucaoEIndependenteDoPagamento() {
        val pagoNaoDevolvido = bloco(7L, pagas = 10)

        assertEquals(StatusBloco.PAGO, statusDoBloco(pagoNaoDevolvido))
        assertTrue(blocoAtendeDevolucao(FiltroDevolucao.A_DEVOLVER, pagoNaoDevolvido, devolvido = false))
        assertFalse(blocoAtendeDevolucao(FiltroDevolucao.DEVOLVIDOS, pagoNaoDevolvido, devolvido = false))

        val pendenteDevolvido = bloco(7L, pagas = 0)
        assertEquals(StatusBloco.PENDENTE, statusDoBloco(pendenteDevolvido))
        assertTrue(blocoAtendeDevolucao(FiltroDevolucao.DEVOLVIDOS, pendenteDevolvido, devolvido = true))
        assertFalse(blocoAtendeDevolucao(FiltroDevolucao.A_DEVOLVER, pendenteDevolvido, devolvido = true))
    }

    @Test
    fun blocoLivreNuncaEntraNosFiltrosDeDevolucao() {
        val livre = bloco(null, pagas = 0)

        assertFalse(blocoAtendeDevolucao(FiltroDevolucao.A_DEVOLVER, livre, devolvido = false))
        assertFalse(blocoAtendeDevolucao(FiltroDevolucao.DEVOLVIDOS, livre, devolvido = true))
        assertTrue(blocoAtendeDevolucao(null, livre, devolvido = false))
    }
}
