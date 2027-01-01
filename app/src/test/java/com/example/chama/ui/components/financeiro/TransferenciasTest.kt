package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoMovimentacao.ENTRADA
import com.example.chama.data.entity.TipoMovimentacao.SAIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TransferenciasTest {

    private val hoje = LocalDate.of(2026, 3, 10)
    private val nubank = 1L
    private val especie = 2L
    private val aparecida = 10L
    private val retiro = 20L
    private val nomeConta = mapOf(nubank to "Nubank", especie to "Espécie")
    private val nomeCaixa = mapOf(aparecida to "Aparecida", retiro to "Retiro")

    private val deposito = FormularioTransferencia(
        data = hoje, valorTexto = "1.350,00", contaOrigemId = especie, contaDestinoId = nubank,
        caixaOrigemId = aparecida, descricao = " Depósito da espécie "
    )

    @Test
    fun formulario_validaOrigemEDestino() {
        assertNull(deposito.erro(hoje))
        assertEquals("Origem e destino são iguais", deposito.copy(contaDestinoId = especie).erro(hoje))
        // Mesma conta, mas troca de caixa: vale
        assertNull(deposito.copy(contaDestinoId = especie, mesmoCaixa = false, caixaDestinoId = retiro).erro(hoje))
        assertEquals("Escolha a conta de destino", deposito.copy(contaDestinoId = null).erro(hoje))
        assertEquals("Valor inválido", deposito.copy(valorTexto = "abc").erro(hoje))
        assertEquals("A data não pode ser no futuro", deposito.copy(data = hoje.plusDays(1)).erro(hoje))
    }

    @Test
    fun formulario_geraSaidaNaOrigemEEntradaNoDestino() {
        val (saida, entrada) = deposito.paraMovimentacoes(hoje, "t1")!!

        assertEquals(SAIDA, saida.tipo)
        assertEquals(especie, saida.contaId)
        assertEquals(ENTRADA, entrada.tipo)
        assertEquals(nubank, entrada.contaId)
        listOf(saida, entrada).forEach {
            assertEquals(135_000L, it.valorCentavos)
            assertEquals(aparecida, it.caixaId)
            assertEquals("t1", it.transferenciaId)
            assertEquals("Depósito da espécie", it.descricao)
        }
    }

    @Test
    fun transferencia_mudaContasSemMexerNoCaixaNemNosTotais() {
        val movs = deposito.paraMovimentacoes(hoje, "t1")!!

        assertEquals(mapOf(especie to -135_000L, nubank to 135_000L), saldoPorConta(movs))
        assertEquals(mapOf<Long?, Long>(aparecida to 0L), saldoPorCaixa(movs))
        assertEquals(TotaisFinanceiros(0, 0), totaisFinanceiros(movs))
    }

    private fun mov(tipo: TipoMovimentacao, valor: Long, conta: Long, caixa: Long?, cancelada: Boolean = false) =
        Movimentacao(data = "2026-03-01", tipo = tipo, valorCentavos = valor, contaId = conta, caixaId = caixa,
            canceladaEm = if (cancelada) "2026-03-02T10:00:00" else null)

    private val doRetiro = listOf(
        mov(ENTRADA, 100_000, nubank, retiro),
        mov(SAIDA, 60_000, nubank, retiro),
        mov(ENTRADA, 5_000, especie, retiro),
        mov(SAIDA, 7_000, especie, retiro),          // faltou dinheiro na espécie
        mov(ENTRADA, 99_999, nubank, retiro, cancelada = true),
        mov(ENTRADA, 1_000, nubank, aparecida)       // outro caixa: não entra
    )

    @Test
    fun saldoDoCaixaPorConta_separaPorContaIgnorandoCanceladas() {
        assertEquals(mapOf(nubank to 40_000L, especie to -2_000L), saldoDoCaixaPorConta(doRetiro, retiro))
        assertTrue(saldoDoCaixaPorConta(emptyList(), retiro).isEmpty())
    }

    @Test
    fun encerramento_zeraOCaixaEMantemOsSaldosDasContas() {
        val encerramento = movimentacoesDeEncerramento(doRetiro, retiro, aparecida, hoje, "t2", "Encerramento de Retiro")
        val depois = doRetiro + encerramento

        assertEquals(4, encerramento.size)
        assertTrue(encerramento.all { it.transferenciaId == "t2" && it.data == "2026-03-10" })
        assertEquals(0L, saldoPorCaixa(depois)[retiro])
        assertEquals(1_000L + 38_000L, saldoPorCaixa(depois)[aparecida])
        assertEquals(saldoPorConta(doRetiro), saldoPorConta(depois))
        assertEquals(totaisFinanceiros(doRetiro), totaisFinanceiros(depois))
    }

    @Test
    fun encerramento_deCaixaZeradoNaoGeraNada() {
        assertTrue(movimentacoesDeEncerramento(emptyList(), retiro, aparecida, hoje, "t3", "x").isEmpty())
    }

    @Test
    fun resumo_mostraOTrajetoConformeOQueMudou() {
        val deContas = deposito.paraMovimentacoes(hoje, "t1")!!
        assertEquals(
            ResumoTransferencia("Depósito da espécie", "Espécie → Nubank", 135_000L),
            resumirTransferencia(deContas, nomeConta, nomeCaixa)
        )

        val deCaixas = deposito.copy(contaDestinoId = especie, mesmoCaixa = false, caixaDestinoId = null, descricao = "")
            .paraMovimentacoes(hoje, "t2")!!
        assertEquals(
            ResumoTransferencia("Transferência", "Aparecida → Sem caixa", 135_000L),
            resumirTransferencia(deCaixas, nomeConta, nomeCaixa)
        )

        val dosDois = deposito.copy(mesmoCaixa = false, caixaDestinoId = retiro).paraMovimentacoes(hoje, "t3")!!
        assertEquals("Espécie → Nubank · Aparecida → Retiro", resumirTransferencia(dosDois, nomeConta, nomeCaixa).trajeto)
    }
}
