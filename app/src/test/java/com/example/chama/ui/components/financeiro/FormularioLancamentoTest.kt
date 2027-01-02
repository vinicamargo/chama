package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao.ENTRADA
import com.example.chama.data.entity.TipoMovimentacao.SAIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FormularioLancamentoTest {

    private val hoje = LocalDate.of(2026, 3, 10)
    private val valido = FormularioLancamento(data = hoje, valorTexto = "159,75", contaId = 2L, caixaId = 10L)

    @Test
    fun erro_apontaOPrimeiroProblema() {
        assertEquals("Informe o valor", valido.copy(valorTexto = " ").erro(hoje))
        assertEquals("Valor inválido", valido.copy(valorTexto = "1,234").erro(hoje))
        assertEquals("Escolha a conta", valido.copy(contaId = null).erro(hoje))
        assertEquals("Escolha o caixa", valido.copy(caixaId = null).erro(hoje))
        assertEquals("A data não pode ser no futuro", valido.copy(data = hoje.plusDays(1)).erro(hoje))
        assertNull(valido.erro(hoje))
    }

    @Test
    fun paraMovimentacao_limpaTextosEConverteOValor() {
        val m = valido.copy(caixaId = 10L, categoriaId = 3L, descricao = "  Doces na missa ", observacao = "   ")
            .paraMovimentacao(hoje)!!

        assertEquals(Movimentacao(
            data = "2026-03-10", tipo = ENTRADA, valorCentavos = 15_975L, contaId = 2L,
            caixaId = 10L, categoriaId = 3L, descricao = "Doces na missa", observacao = null
        ), m)
        assertNull(valido.copy(contaId = null).paraMovimentacao(hoje))
    }

    @Test
    fun edicao_mantemCancelamentoETransferenciaDaOriginal() {
        val original = Movimentacao(
            movimentacaoId = 7L, data = "2026-03-01", tipo = SAIDA, valorCentavos = 5_000L, contaId = 2L, caixaId = 10L,
            transferenciaId = "t1", canceladaEm = "2026-03-02T10:00:00", motivoCancelamento = "Dobrado",
            atualizadaEm = "2026-03-02T10:00:00"
        )

        val form = FormularioLancamento.de(original)
        assertEquals("50,00", form.valorTexto)

        val editada = form.copy(valorTexto = "1.350").paraMovimentacao(hoje, original)!!
        assertEquals(original.copy(valorCentavos = 135_000L), editada)
    }

    @Test
    fun trocarCaixaOuTipo_limpaAOrigemDestino() {
        val base = valido.copy(caixaId = 10L, categoriaId = 3L)

        assertEquals(base.copy(caixaId = 20L, categoriaId = null), base.comCaixa(20L))
        assertEquals(base.copy(tipo = SAIDA, categoriaId = null), base.comTipo(SAIDA))
        // Mesmo caixa / mesmo tipo: nada muda
        assertEquals(base, base.comCaixa(10L))
        assertEquals(base, base.comTipo(ENTRADA))
    }

    @Test
    fun opcoesDeCategoria_soDoCaixaEDoTipo_ativasOuAEscolhida() {
        val categorias = listOf(
            CategoriaFinanceira(1L, "Venda doces", ENTRADA, caixaId = 10L),
            CategoriaFinanceira(2L, "Ônibus", SAIDA, caixaId = 10L),
            CategoriaFinanceira(3L, "Venda doces", ENTRADA, caixaId = 20L),
            CategoriaFinanceira(4L, "Bazar", ENTRADA, caixaId = 10L, ativa = false),
            CategoriaFinanceira(5L, "Rifa", ENTRADA, caixaId = 10L, ativa = false)
        )

        val form = valido.copy(caixaId = 10L, categoriaId = 5L)

        assertEquals(listOf(1L, 5L), form.opcoesDeCategoria(categorias).map { it.categoriaId })
        assertTrue(valido.copy(caixaId = null).opcoesDeCategoria(categorias).isEmpty())
    }

    @Test
    fun agruparPorMes_doMaisRecenteAoMaisAntigo() {
        fun mov(id: Long, data: String) = Movimentacao(id, data, ENTRADA, 100L, 1L)
        val lista = listOf(mov(1, "2026-03-05"), mov(2, "2026-01-20"), mov(3, "2026-03-01"), mov(4, "2025-12-31"))

        val meses = agruparPorMes(lista)

        assertEquals(listOf(YearMonth.of(2026, 3), YearMonth.of(2026, 1), YearMonth.of(2025, 12)), meses.map { it.first })
        assertEquals(listOf(1L, 3L), meses.first().second.map { it.movimentacaoId })
    }

    @Test
    fun rotuloMes_emPortugues() {
        assertEquals("Março de 2026", rotuloMes(YearMonth.of(2026, 3)))
    }

    @Test
    fun nomeRepetido_ignoraMaiusculasEEspacos() {
        assertTrue(nomeRepetido(" venda DOCES ", listOf("Venda doces", "Ônibus")))
        assertFalse(nomeRepetido("Venda rifas", listOf("Venda doces")))
    }
}
