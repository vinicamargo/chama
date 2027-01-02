package com.example.chama.ui

import com.example.chama.data.dao.EventoDao
import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.data.entity.TipoEvento
import com.example.chama.ui.components.eventos.FormularioEvento
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
        every { financeiroDao.getCategorias() } returns flowOf(emptyList())
        every { financeiroDao.inserirCategoria(any()) } returns 20L
        viewModel = EventosViewModel(dao, financeiroDao, ioDispatcher = dispatcher, agora = { "2026-03-10T09:00:00" })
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
    fun inscrever_marcaAHoraEOOnibusDoLote() {
        viewModel.inscrever(3L, listOf(TipoParticipante.CRISMANDO to 1L, TipoParticipante.EXTERNO to 2L), 1)

        val hora = "2026-03-10T09:00:00"
        verify {
            dao.inscreverVarias(
                listOf(
                    Inscricao(eventoId = 3L, tipo = TipoParticipante.CRISMANDO, crismandoId = 1L, onibus = 1, inscritoEm = hora),
                    Inscricao(eventoId = 3L, tipo = TipoParticipante.EXTERNO, externoId = 2L, onibus = 1, inscritoEm = hora)
                )
            )
        }
    }

    @Test
    fun inscrever_semNinguemNaoGrava() {
        viewModel.inscrever(3L, emptyList(), null)

        verify(exactly = 0) { dao.inscreverVarias(any()) }
    }

    @Test
    fun adicionarExterno_devolveOId() = runBlocking {
        every { dao.inserirExterno(any()) } returns 12L

        assertEquals(12L, viewModel.adicionarExterno(Externo(nome = "Teste")))
    }

    @Test
    fun encerrarEReabrir_soMexemNoEvento() {
        viewModel.encerrarEvento(evento)
        viewModel.reabrirEvento(evento.copy(encerrado = true))

        verify { dao.atualizarEvento(evento.copy(encerrado = true)) }
        verify { dao.atualizarEvento(evento) }
        verify(exactly = 0) { financeiroDao.atualizarCaixa(any()) }
    }

    private val inscricao = Inscricao(inscricaoId = 5L, eventoId = 3L, tipo = TipoParticipante.EXTERNO, externoId = 1L)

    @Test
    fun marcarPresenca_gravaSoAPresenca() {
        viewModel.marcarPresenca(5L, true)
        viewModel.marcarPresenca(5L, false)

        verify { dao.marcarPresenca(5L, true) }
        verify { dao.marcarPresenca(5L, false) }
        verify(exactly = 0) { dao.atualizarInscricao(any()) }
    }

    @Test
    fun atualizarInscricao_desistenciaTiraAPresenca() {
        viewModel.atualizarInscricao(inscricao.copy(presente = true))
        viewModel.atualizarInscricao(inscricao.copy(presente = true, desistiu = true))

        verify { dao.atualizarInscricao(inscricao.copy(presente = true)) }
        verify { dao.atualizarInscricao(inscricao.copy(desistiu = true)) }
    }
    private val comCaixa = evento.copy(valorCentavos = 5000L, caixaId = 7L)
    private val origem = CategoriaFinanceira(
        categoriaId = 9L, nome = "inscrições", tipo = TipoMovimentacao.ENTRADA, caixaId = 7L
    )
    private val pagamento = Movimentacao(
        data = "2026-03-09",
        tipo = TipoMovimentacao.ENTRADA,
        valorCentavos = 2000L,
        contaId = 1L,
        caixaId = 7L,
        categoriaId = 20L,
        descricao = "Inscrição – Pessoa Teste",
        observacao = "Pix",
        atualizadaEm = "2026-03-10T09:00:00",
        inscricaoId = 5L
    )

    private fun registrar(evento: Evento = comCaixa, valor: Long = 2000L) = viewModel.registrarPagamento(
        inscricao, evento, "Pessoa Teste", valor, LocalDate.of(2026, 3, 9), 1L, " Pix "
    )

    @Test
    fun registrarPagamento_criaAOrigemQueFaltaELancaAEntrada() {
        // Mesmo nome em outro caixa ou como destino não serve
        every { financeiroDao.getCategorias() } returns flowOf(
            listOf(origem.copy(caixaId = 8L), origem.copy(tipo = TipoMovimentacao.SAIDA))
        )

        registrar()

        verify {
            financeiroDao.inserirCategoria(
                CategoriaFinanceira(nome = "Inscrições", tipo = TipoMovimentacao.ENTRADA, caixaId = 7L)
            )
        }
        verify { financeiroDao.inserirMovimentacoes(listOf(pagamento)) }
    }

    @Test
    fun registrarPagamento_reaproveitaAOrigemExistente() {
        every { financeiroDao.getCategorias() } returns flowOf(listOf(origem))

        registrar()

        verify(exactly = 0) { financeiroDao.inserirCategoria(any()) }
        verify { financeiroDao.inserirMovimentacoes(listOf(pagamento.copy(categoriaId = 9L))) }
    }

    @Test
    fun registrarPagamento_semCaixaOuSemValorNaoGrava() {
        registrar(evento = evento)
        registrar(valor = 0L)

        verify(exactly = 0) { financeiroDao.inserirCategoria(any()) }
        verify(exactly = 0) { financeiroDao.inserirMovimentacoes(any()) }
    }

    @Test
    fun excluirPagamento_cancelaComMotivo() {
        viewModel.excluirPagamento(4L, " em dobro ")

        verify { financeiroDao.cancelarMovimentacao(4L, "em dobro", "2026-03-10T09:00:00") }
    }
}
