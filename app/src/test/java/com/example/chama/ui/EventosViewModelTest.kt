package com.example.chama.ui

import com.example.chama.data.dao.EventoDao
import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.TipoEvento
import com.example.chama.ui.components.eventos.FormularioEvento
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class EventosViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dao: EventoDao = mockk(relaxed = true)
    private val financeiroDao: FinanceiroDao = mockk(relaxed = true)
    private lateinit var viewModel: EventosViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { financeiroDao.getCaixas() } returns flowOf(emptyList())
        every { financeiroDao.inserirCaixa(any()) } returns 7L
        viewModel = EventosViewModel(dao, financeiroDao, ioDispatcher = dispatcher)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val form = FormularioEvento(nome = "Retiro", dataInicio = LocalDate.of(2026, 3, 10))
    private val evento = Evento(eventoId = 3L, nome = "Retiro", tipo = TipoEvento.RETIRO, dataInicio = "2026-03-10")

    @Test
    fun salvarEvento_novoComValorCriaOCaixa() {
        viewModel.salvarEvento(form.copy(valorTexto = "50"))

        verify { financeiroDao.inserirCaixa(Caixa(nome = "Retiro")) }
        verify { dao.inserirEvento(evento.copy(eventoId = 0L, valorCentavos = 5000L, caixaId = 7L)) }
    }

    @Test
    fun salvarEvento_semValorNaoCriaCaixa() {
        viewModel.salvarEvento(form)

        verify { dao.inserirEvento(evento.copy(eventoId = 0L)) }
        verify(exactly = 0) { financeiroDao.inserirCaixa(any()) }
    }

    @Test
    fun salvarEvento_edicaoQueGanhaValorCriaOCaixa() {
        viewModel.salvarEvento(form.copy(valorTexto = "50"), evento)

        verify { dao.atualizarEvento(evento.copy(valorCentavos = 5000L, caixaId = 7L)) }
    }

    @Test
    fun salvarEvento_edicaoComCaixaNaoCriaOutro() {
        viewModel.salvarEvento(form.copy(valorTexto = "60"), evento.copy(caixaId = 2L))

        verify { dao.atualizarEvento(evento.copy(valorCentavos = 6000L, caixaId = 2L)) }
        verify(exactly = 0) { financeiroDao.inserirCaixa(any()) }
    }

    @Test
    fun salvarEvento_formularioInvalidoNaoGrava() {
        viewModel.salvarEvento(form.copy(nome = ""))

        verify(exactly = 0) { dao.inserirEvento(any()) }
    }

    @Test
    fun encerrarEReabrir_soMexemNoEvento() {
        viewModel.encerrarEvento(evento)
        viewModel.reabrirEvento(evento.copy(encerrado = true))

        verify { dao.atualizarEvento(evento.copy(encerrado = true)) }
        verify { dao.atualizarEvento(evento) }
        verify(exactly = 0) { financeiroDao.atualizarCaixa(any()) }
    }
}
