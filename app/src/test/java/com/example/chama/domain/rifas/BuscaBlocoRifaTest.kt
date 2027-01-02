package com.example.chama.domain.rifas

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuscaBlocoRifaTest {

    @Test
    fun buscaVazia_aceitaTudo() {
        assertTrue(blocoCorrespondeBusca(bloco = 3, nomeVendedor = null, busca = "  "))
    }

    @Test
    fun buscaPorNumeroDoBloco() {
        assertTrue(blocoCorrespondeBusca(bloco = 12, nomeVendedor = null, busca = "12"))
        assertFalse(blocoCorrespondeBusca(bloco = 13, nomeVendedor = null, busca = "12"))
    }

    @Test
    fun buscaPorNumeroDaRifa_encontraOBlocoQueAContem() {
        // Bloco 12 = rifas 111 a 120
        assertTrue(blocoCorrespondeBusca(bloco = 12, nomeVendedor = null, busca = "111"))
        assertTrue(blocoCorrespondeBusca(bloco = 12, nomeVendedor = null, busca = "120"))
        assertFalse(blocoCorrespondeBusca(bloco = 12, nomeVendedor = null, busca = "121"))
        assertFalse(blocoCorrespondeBusca(bloco = 12, nomeVendedor = null, busca = "110"))
    }

    @Test
    fun buscaPorVendedor_ignoraAcentosEMaiusculas() {
        assertTrue(blocoCorrespondeBusca(bloco = 1, nomeVendedor = "João Pedro", busca = "joao"))
        assertTrue(blocoCorrespondeBusca(bloco = 1, nomeVendedor = "Cauã Lima", busca = "CAUA"))
        assertTrue(blocoCorrespondeBusca(bloco = 1, nomeVendedor = "Maria Eduarda", busca = "edu"))
        assertFalse(blocoCorrespondeBusca(bloco = 1, nomeVendedor = "Ana", busca = "bruno"))
        assertFalse(blocoCorrespondeBusca(bloco = 1, nomeVendedor = null, busca = "ana"))
    }
}
