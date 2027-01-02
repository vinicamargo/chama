package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoMovimentacao.ENTRADA
import com.example.chama.data.entity.TipoMovimentacao.SAIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceiroCalculosTest {

    private val nubank = 1L
    private val especie = 2L
    private val aparecida = 10L
    private val retiro = 20L

    private fun mov(
        tipo: TipoMovimentacao,
        valor: Long,
        conta: Long = nubank,
        caixa: Long? = aparecida,
        transferencia: String? = null,
        cancelada: Boolean = false
    ) = Movimentacao(
        data = "2026-03-01", tipo = tipo, valorCentavos = valor, contaId = conta, caixaId = caixa,
        transferenciaId = transferencia, canceladaEm = if (cancelada) "2026-03-02T10:00:00" else null
    )

    private val movimentacoes = listOf(
        mov(ENTRADA, 10_000, caixa = retiro),                       // inscrições do retiro, Pix
        mov(ENTRADA, 15_975, conta = especie),                      // venda de doces
        mov(SAIDA, 2_500, caixa = retiro),                          // compras
        // depósito da espécie no banco: mexe nas contas, não no caixa nem nos totais
        mov(SAIDA, 5_000, conta = especie, transferencia = "t1"),
        mov(ENTRADA, 5_000, conta = nubank, transferencia = "t1"),
        mov(ENTRADA, 99_999, cancelada = true),                     // lançado errado
        mov(ENTRADA, 300, caixa = null)
    )

    @Test
    fun saldoPorConta_somaEntradasESubtraiSaidasIgnorandoCanceladas() {
        assertEquals(mapOf(nubank to 12_800L, especie to 10_975L), saldoPorConta(movimentacoes))
    }

    @Test
    fun saldoPorCaixa_separaOQueFoiLancadoSemCaixa() {
        assertEquals(
            mapOf(retiro to 7_500L, aparecida to 15_975L, null to 300L),
            saldoPorCaixa(movimentacoes)
        )
    }

    @Test
    fun saldos_fecham_contasECaixasSomamOMesmoTotal() {
        assertEquals(saldoPorConta(movimentacoes).values.sum(), saldoPorCaixa(movimentacoes).values.sum())
    }

    @Test
    fun totais_deixamTransferenciasECanceladasDeFora() {
        val totais = totaisFinanceiros(movimentacoes)

        assertEquals(26_275L, totais.entradasCentavos)
        assertEquals(2_500L, totais.saidasCentavos)
        assertEquals(23_775L, totais.resultadoCentavos)
    }

    @Test
    fun progressoMeta_calculaOQueFaltaELimitaAFracao() {
        val caixa = Caixa(aparecida, "Aparecida", metaCentavos = 720_000L)

        val progresso = progressoMeta(caixa, 4_232L)!!
        assertEquals(715_768L, progresso.faltamCentavos)
        assertEquals(0.0058778f, progresso.fracao, 0.00001f)

        val estourado = progressoMeta(caixa, 800_000L)!!
        assertEquals(0L, estourado.faltamCentavos)
        assertEquals(1f, estourado.fracao)
        assertEquals(0f, progressoMeta(caixa, -100L)!!.fracao)

        assertNull(progressoMeta(Caixa(retiro, "Retiro"), 100L))
    }

    @Test
    fun formatarReais_usaPontoNoMilharEVirgulaNosCentavos() {
        assertEquals("R$ 0,00", formatarReais(0))
        assertEquals("R$ 0,25", formatarReais(25))
        assertEquals("R$ 159,75", formatarReais(15_975))
        assertEquals("R$ 1.350,00", formatarReais(135_000))
        assertEquals("R$ 1.234.567,89", formatarReais(123_456_789))
        assertEquals("-R$ 25,50", formatarReais(-2_550))
    }

    @Test
    fun lerValorEmCentavos_aceitaOsFormatosDaPlanilhaEDoTeclado() {
        assertEquals(10_000L, lerValorEmCentavos("R$ 100,00"))
        assertEquals(15_975L, lerValorEmCentavos("159,75"))
        assertEquals(135_000L, lerValorEmCentavos("1.350,00"))
        assertEquals(135_000L, lerValorEmCentavos("1.350"))
        assertEquals(10_000L, lerValorEmCentavos("100"))
        assertEquals(50L, lerValorEmCentavos("0,5"))
        assertEquals(1_250L, lerValorEmCentavos("12.5"))
        assertEquals(25L, lerValorEmCentavos("R\$\u00A00,25"))
    }

    @Test
    fun completarCentavos_acrescentaOsCentavosSoQuandoValido() {
        assertEquals("100,00", completarCentavos("100"))
        assertEquals("1.350,50", completarCentavos("1350,5"))
        assertEquals("1.350,00", completarCentavos("1.350"))
        assertEquals("12,50", completarCentavos("12.5"))
        assertEquals("", completarCentavos(""))
        assertEquals("1,234", completarCentavos("1,234"))
    }

    @Test
    fun lerValorEmCentavos_recusaValoresInvalidos() {
        listOf("", "abc", "0", "0,00", "-10", "1,234", "10,5,0", "1.35.0", "99999999999999999999").forEach {
            assertNull("\"$it\" deveria ser inválido", lerValorEmCentavos(it))
        }
    }
}
