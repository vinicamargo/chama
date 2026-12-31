package com.example.chama.ui.screens

import com.example.chama.data.entity.Rifa
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltroBlocoTest {

    private fun bloco(vendedorId: Long?, pagas: Int) =
        (1..10).map { Rifa(numero = it, bloco = 1, vendedorId = vendedorId, estaPaga = it <= pagas) }

    @Test
    fun devolucaoEIndependenteDoPagamento() {
        val pagoNaoDevolvido = bloco(7L, pagas = 10)

        assertTrue(blocoAtendeFiltro(FiltroBloco.PAGOS, pagoNaoDevolvido, devolvido = false))
        assertTrue(blocoAtendeFiltro(FiltroBloco.A_DEVOLVER, pagoNaoDevolvido, devolvido = false))
        assertFalse(blocoAtendeFiltro(FiltroBloco.DEVOLVIDOS, pagoNaoDevolvido, devolvido = false))

        val pendenteDevolvido = bloco(7L, pagas = 0)
        assertTrue(blocoAtendeFiltro(FiltroBloco.PENDENTES, pendenteDevolvido, devolvido = true))
        assertTrue(blocoAtendeFiltro(FiltroBloco.DEVOLVIDOS, pendenteDevolvido, devolvido = true))
        assertFalse(blocoAtendeFiltro(FiltroBloco.A_DEVOLVER, pendenteDevolvido, devolvido = true))
    }

    @Test
    fun blocoLivreNuncaEntraNosFiltrosDeDevolucao() {
        val livre = bloco(null, pagas = 0)

        assertTrue(blocoAtendeFiltro(FiltroBloco.LIVRES, livre, devolvido = false))
        assertFalse(blocoAtendeFiltro(FiltroBloco.A_DEVOLVER, livre, devolvido = false))
        assertFalse(blocoAtendeFiltro(FiltroBloco.DEVOLVIDOS, livre, devolvido = true))
        assertTrue(blocoAtendeFiltro(null, livre, devolvido = false))
    }
}
