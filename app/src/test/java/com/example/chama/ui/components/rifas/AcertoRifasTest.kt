package com.example.chama.ui.components.rifas

import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Rifa
import com.example.chama.data.model.PessoaVendedora
import com.example.chama.utils.TipoVendedor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AcertoRifasTest {

    private val ana = PessoaVendedora(id = 7, nome = "Ana Souza", tipo = TipoVendedor.CRISMANDO, celular = "11912345678")

    private fun bloco(numero: Int, vendedorId: Long?, pagas: Set<Int> = emptySet()) =
        (1..RIFAS_POR_BLOCO).map { i ->
            val n = (numero - 1) * RIFAS_POR_BLOCO + i
            Rifa(numero = n, bloco = numero, vendedorId = vendedorId, estaPaga = n in pagas)
        }

    @Test
    fun montar_ordenaBlocosERifasEResolveVendedor() {
        val rifas = (bloco(2, null) + bloco(1, 7, pagas = setOf(1, 2, 3))).shuffled()

        val acerto = montarAcertoRifas(rifas, mapOf(7L to ana), precoRifa = 5.0)

        assertEquals(listOf(1, 2), acerto.linhas.map { it.bloco })
        val primeira = acerto.linhas[0]
        assertEquals("Ana Souza", primeira.vendedor)
        assertEquals("11912345678", primeira.celular)
        assertEquals((1..10).toList(), primeira.rifas.map { it.numero })
        assertEquals(3, primeira.pagas)
        assertEquals(7, primeira.pendentes)
        assertEquals(35.0, primeira.valorPendente, 0.001)
        assertNull(acerto.linhas[1].vendedor)
    }

    @Test
    fun totais_ignoramPendenciaDeBlocoSemVendedor() {
        val rifas = bloco(1, 7, pagas = setOf(1, 2)) + bloco(2, null) + bloco(3, 7, pagas = (21..30).toSet())

        val acerto = montarAcertoRifas(rifas, mapOf(7L to ana), precoRifa = 5.0)

        assertEquals(3, acerto.totalBlocos)
        assertEquals(2, acerto.blocosComVendedor)
        assertEquals(listOf(1, 3), acerto.linhasComVendedor.map { it.bloco })
        assertEquals(30, acerto.totalRifas)
        assertEquals(12, acerto.rifasPagas)
        assertEquals(60.0, acerto.valorRecebido, 0.001)
        assertEquals(8, acerto.rifasPendentes)
        assertEquals(40.0, acerto.valorPendente, 0.001)
    }

    @Test
    fun vendedorForaDoMapa_apareceComoRemovidoSemCelular() {
        val acerto = montarAcertoRifas(bloco(1, 99), emptyMap())

        assertEquals("Vendedor removido", acerto.linhas.single().vendedor)
        assertNull(acerto.linhas.single().celular)
        assertEquals(10, acerto.rifasPendentes)
    }

    @Test
    fun devolvidos_saemDaListaADevolver() {
        val rifas = bloco(1, 7, pagas = (1..10).toSet()) + bloco(2, 7) + bloco(3, null)
        val devolucoes = mapOf(
            1 to DevolucaoBloco(1, 7L, "2026-12-20"),
            2 to DevolucaoBloco(2, 99L, "2026-12-20") // de outro vendedor: não vale
        )

        val acerto = montarAcertoRifas(rifas, mapOf(7L to ana), devolucoes)

        assertEquals("2026-12-20", acerto.linhas[0].devolvidoEm)
        assertNull(acerto.linhas[1].devolvidoEm)
        assertEquals(listOf(2), acerto.linhasADevolver.map { it.bloco })
        // Devolução não mexe no dinheiro
        assertEquals(10, acerto.rifasPendentes)
    }

    @Test
    fun semRifas_acertoVazio() {
        val acerto = montarAcertoRifas(emptyList(), emptyMap())

        assertEquals(0, acerto.totalBlocos)
        assertEquals(0.0, acerto.valorPendente, 0.001)
    }
}
