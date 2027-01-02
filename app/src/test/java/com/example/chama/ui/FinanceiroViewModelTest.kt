package com.example.chama.ui

import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
import com.example.chama.ui.components.financeiro.FormularioTransferencia
import com.example.chama.ui.components.financeiro.TipoTransferencia
import java.time.LocalDate
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceiroViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dao: FinanceiroDao = mockk(relaxed = true)
    private lateinit var viewModel: FinanceiroViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = FinanceiroViewModel(
            dao, ioDispatcher = dispatcher, agora = { "2026-03-10T09:00:00" }, novoIdTransferencia = { "t1" }
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val mov = Movimentacao(data = "2026-03-10", tipo = TipoMovimentacao.ENTRADA, valorCentavos = 100L, contaId = 1L)

    @Test
    fun salvarMovimentacao_novaInsereComHoraDaAlteracao() {
        viewModel.salvarMovimentacao(mov)

        verify { dao.inserirMovimentacoes(listOf(mov.copy(atualizadaEm = "2026-03-10T09:00:00"))) }
    }

    @Test
    fun salvarMovimentacao_existenteAtualiza() {
        viewModel.salvarMovimentacao(mov.copy(movimentacaoId = 5L))

        verify { dao.atualizarMovimentacao(mov.copy(movimentacaoId = 5L, atualizadaEm = "2026-03-10T09:00:00")) }
        verify(exactly = 0) { dao.inserirMovimentacoes(any()) }
    }

    @Test
    fun cancelarMovimentacao_limpaOMotivo() {
        viewModel.cancelarMovimentacao(5L, "  lançado em dobro ")

        verify { dao.cancelarMovimentacao(5L, "lançado em dobro", "2026-03-10T09:00:00") }
    }

    @Test
    fun salvarCaixa_limpaONomeEDecideEntreInserirEAtualizar() {
        viewModel.salvarCaixa(Caixa(nome = " Aparecida "))
        viewModel.salvarCaixa(Caixa(caixaId = 3L, nome = "Retiro", encerrado = true))

        verify { dao.inserirCaixa(Caixa(nome = "Aparecida")) }
        verify { dao.atualizarCaixa(Caixa(caixaId = 3L, nome = "Retiro", encerrado = true)) }
    }

    private val hoje = LocalDate.of(2026, 3, 10)

    @Test
    fun salvarTransferencia_gravaOsDoisLadosJuntos() {
        val form = FormularioTransferencia(
            data = hoje, tipo = TipoTransferencia.DEPOSITO, valorTexto = "50",
            contaOrigemId = 2L, contaDestinoId = 1L, caixaOrigemId = 10L
        )

        viewModel.salvarTransferencia(form, hoje)

        verify {
            dao.inserirMovimentacoes(match { lista ->
                lista.size == 2 && lista.all { it.transferenciaId == "t1" && it.atualizadaEm == "2026-03-10T09:00:00" }
            })
        }
    }

    @Test
    fun salvarTransferencia_invalidaNaoGrava() {
        viewModel.salvarTransferencia(FormularioTransferencia(data = hoje, valorTexto = "50"), hoje)

        verify(exactly = 0) { dao.inserirMovimentacoes(any()) }
    }

    @Test
    fun encerrarCaixa_levaOSaldoEEncerra() {
        every { dao.movimentacoesDoCaixa(20L) } returns listOf(
            Movimentacao(data = "2026-03-01", tipo = TipoMovimentacao.ENTRADA, valorCentavos = 500L, contaId = 1L, caixaId = 20L)
        )

        viewModel.encerrarCaixa(Caixa(caixaId = 20L, nome = "Retiro "), caixaDestinoId = 10L, hoje = hoje)

        verifyOrder {
            dao.inserirMovimentacoes(match { lista ->
                lista.map { it.caixaId to it.tipo } == listOf(20L to TipoMovimentacao.SAIDA, 10L to TipoMovimentacao.ENTRADA) &&
                    lista.all { it.descricao == "Encerramento de Retiro" && it.data == "2026-03-10" }
            })
            dao.atualizarCaixa(Caixa(caixaId = 20L, nome = "Retiro", encerrado = true))
        }
    }

    @Test
    fun encerrarCaixa_semDestinoSoEncerra() {
        viewModel.encerrarCaixa(Caixa(caixaId = 20L, nome = "Retiro"), caixaDestinoId = null, hoje = hoje)

        verify(exactly = 0) { dao.movimentacoesDoCaixa(any()) }
        verify { dao.atualizarCaixa(Caixa(caixaId = 20L, nome = "Retiro", encerrado = true)) }
    }
}
