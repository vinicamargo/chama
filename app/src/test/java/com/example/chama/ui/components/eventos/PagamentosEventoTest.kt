package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoParticipante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PagamentosEventoTest {

    private val evento = Evento(
        eventoId = 1L, nome = "Retiro", tipo = TipoEvento.RETIRO, dataInicio = "2026-03-10", valorCentavos = 5000L
    )

    private fun inscricao(id: Long, combinado: Long? = null, desistiu: Boolean = false) = Inscricao(
        inscricaoId = id, eventoId = 1L, tipo = TipoParticipante.CRISMANDO, crismandoId = id,
        valorCombinadoCentavos = combinado, desistiu = desistiu
    )

    private fun pagamento(
        inscricaoId: Long?,
        valor: Long,
        tipo: TipoMovimentacao = TipoMovimentacao.ENTRADA,
        cancelada: Boolean = false,
        data: String = "2026-03-01",
        id: Long = 0
    ) = Movimentacao(
        movimentacaoId = id, data = data, tipo = tipo, valorCentavos = valor, contaId = 1L,
        inscricaoId = inscricaoId, canceladaEm = "2026-03-02T00:00:00".takeIf { cancelada }
    )

    private val inscricoes = listOf(
        inscricao(1),
        inscricao(2),
        inscricao(3),
        inscricao(4, combinado = 0),
        inscricao(5, desistiu = true)
    )
    private val movimentacoes = listOf(
        pagamento(1, 3000),
        pagamento(1, 2000),
        pagamento(2, 1000),
        pagamento(2, 4000, cancelada = true),
        pagamento(5, 2500),
        pagamento(null, 9999)
    )

    @Test
    fun pagoPorInscricao_ignoraCanceladoEDescontaDevolucao() {
        val comDevolucao = movimentacoes + pagamento(1, 500, TipoMovimentacao.SAIDA)

        assertEquals(mapOf(1L to 4500L, 2L to 1000L, 5L to 2500L), pagoPorInscricao(comDevolucao))
    }

    @Test
    fun situacoes_cobremCadaStatus() {
        val situacoes = situacoesDePagamento(evento, inscricoes, movimentacoes)

        assertEquals(StatusPagamento.QUITADO, situacoes.getValue(1).status)
        assertEquals(StatusPagamento.PARCIAL, situacoes.getValue(2).status)
        assertEquals(4000L, situacoes.getValue(2).faltaCentavos)
        assertEquals(StatusPagamento.PENDENTE, situacoes.getValue(3).status)
        assertEquals("Falta R$ 50,00", situacoes.getValue(3).rotulo)
        assertEquals(StatusPagamento.ISENTO, situacoes.getValue(4).status)
    }

    @Test
    fun situacoes_eventoSemValorNaoCobraMesmoComValorCombinado() {
        val situacao = situacoesDePagamento(
            evento.copy(valorCentavos = null), listOf(inscricao(1, combinado = 100)), emptyList()
        ).getValue(1)

        assertEquals(StatusPagamento.SEM_COBRANCA, situacao.status)
        assertNull(situacao.devidoCentavos)
        assertNull(situacao.rotulo)
        assertEquals(0L, situacao.faltaCentavos)
    }

    @Test
    fun resumo_desistenteSoContaNoArrecadado() {
        val resumo = resumoFinanceiroEvento(evento, inscricoes, movimentacoes)

        assertEquals(ResumoFinanceiroEvento(15000, 8500, 9000, 2), resumo)
    }

    @Test
    fun pagamentosDaInscricao_doMaisRecenteSemCancelados() {
        val lista = listOf(
            pagamento(1, 100, data = "2026-03-01", id = 1),
            pagamento(1, 200, data = "2026-03-05", id = 2),
            pagamento(1, 300, cancelada = true, id = 3),
            pagamento(2, 400, id = 4)
        )

        assertEquals(listOf(2L, 1L), pagamentosDaInscricao(lista, 1).map { it.movimentacaoId })
    }

    @Test
    fun filtro_pagamentoPendente() {
        val participantes = inscricoes.map { Participante(it, "Pessoa ${it.inscricaoId}", "Crismando") }
        val filtro = FiltroInscritos(pagamentoPendente = true)

        assertEquals(
            listOf(2L),
            filtrarParticipantes(participantes, filtro, 0, setOf(2L, 5L)).map { it.inscricao.inscricaoId }
        )
        // Evento sem cobrança: o filtro não esconde ninguém
        assertEquals(4, filtrarParticipantes(participantes, filtro, 0, null).size)
    }
}
