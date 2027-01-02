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
        data = hoje, tipo = TipoTransferencia.DEPOSITO, valorTexto = "1.350,00", contaOrigemId = especie,
        contaDestinoId = nubank, caixaOrigemId = aparecida, descricao = " Depósito da espécie "
    )

    private val entreCaixas = FormularioTransferencia(
        data = hoje, valorTexto = "40", contaOrigemId = nubank, caixaOrigemId = aparecida, caixaDestinoId = retiro
    )

    @Test
    fun formulario_validaOrigemEDestino() {
        assertNull(deposito.erro(hoje))
        assertEquals("Escolha contas diferentes", deposito.copy(contaDestinoId = especie).erro(hoje))
        assertEquals("Escolha a conta de destino", deposito.copy(contaDestinoId = null).erro(hoje))
        assertEquals("Escolha o caixa", deposito.copy(caixaOrigemId = null).erro(hoje))

        assertNull(entreCaixas.erro(hoje))
        assertEquals("Escolha caixas diferentes", entreCaixas.copy(caixaDestinoId = aparecida).erro(hoje))
        assertEquals("Escolha o caixa de destino", entreCaixas.copy(caixaDestinoId = null).erro(hoje))
        assertEquals("Escolha o caixa de origem", entreCaixas.copy(caixaOrigemId = null).erro(hoje))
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
    fun entreCaixas_ficaNaMesmaContaEMudaDeCaixa() {
        // Conta de destino esquecida de um depósito não vale entre caixas
        val movs = entreCaixas.copy(contaDestinoId = especie).paraMovimentacoes(hoje, "t1")!!

        assertEquals(listOf(nubank, nubank), movs.map { it.contaId })
        assertEquals(mapOf<Long?, Long>(aparecida to -4_000L, retiro to 4_000L), saldoPorCaixa(movs))
        assertEquals(mapOf(nubank to 0L), saldoPorConta(movs))
        assertEquals(TotaisFinanceiros(0, 0), totaisFinanceiros(movs))
    }

    @Test
    fun saldoPorCaixaEConta_separaOsDois() {
        val movs = deposito.paraMovimentacoes(hoje, "t1")!! + mov(ENTRADA, 500, especie, null)

        assertEquals(
            mapOf((aparecida to especie) to -135_000L, (aparecida to nubank) to 135_000L, (null to especie) to 500L),
            saldoPorCaixaEConta(movs)
        )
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

        val deCaixas = entreCaixas.paraMovimentacoes(hoje, "t2")!!
        assertEquals(
            ResumoTransferencia("Transferência entre caixas", "Aparecida → Retiro", 4_000L),
            resumirTransferencia(deCaixas, nomeConta, nomeCaixa)
        )
        assertEquals("Depósito", resumirTransferencia(deposito.copy(descricao = "").paraMovimentacoes(hoje, "t3")!!, nomeConta, nomeCaixa).titulo)

        // Antigas, que mudavam conta e caixa juntos
        val dosDois = listOf(mov(SAIDA, 100, especie, aparecida), mov(ENTRADA, 100, nubank, retiro))
        val resumo = resumirTransferencia(dosDois, nomeConta, nomeCaixa)
        assertEquals("Transferência", resumo.titulo)
        assertEquals("Espécie → Nubank · Aparecida → Retiro", resumo.trajeto)
    }
}
