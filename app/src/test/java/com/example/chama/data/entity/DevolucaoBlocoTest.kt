package com.example.chama.data.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DevolucaoBlocoTest {

    private fun bloco(numero: Int, vendedorId: Long?) =
        (1..10).map { Rifa(numero = (numero - 1) * 10 + it, bloco = numero, vendedorId = vendedorId) }

    @Test
    fun valeSoParaODonoAtualDoBloco() {
        val rifas = bloco(1, 7L) + bloco(2, 8L) + bloco(3, null)
        val devolucoes = listOf(
            DevolucaoBloco(1, 7L, "2026-12-20"),
            DevolucaoBloco(2, 7L, "2026-12-20"),  // bloco passou para o 8
            DevolucaoBloco(3, 7L, "2026-12-20"),  // bloco ficou sem vendedor
            DevolucaoBloco(4, 7L, "2026-12-20")   // bloco excluído
        )

        val validas = devolucoesValidas(devolucoes, rifas)

        assertEquals(setOf(1), validas.keys)
        assertEquals("2026-12-20", validas.getValue(1).data)
    }

    @Test
    fun semDevolucoes_mapaVazio() {
        assertTrue(devolucoesValidas(emptyList(), bloco(1, 7L)).isEmpty())
    }
}
