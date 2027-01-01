package com.example.chama.ui

import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import io.mockk.mockk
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
        viewModel = FinanceiroViewModel(dao, ioDispatcher = dispatcher, agora = { "2026-03-10T09:00:00" })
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
}
