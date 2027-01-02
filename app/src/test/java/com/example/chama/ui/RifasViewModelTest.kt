package com.example.chama.ui

import androidx.compose.runtime.snapshots.Snapshot
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor
import com.example.chama.domain.rifas.StatusBlocoRifa
import com.example.chama.domain.rifas.VinculoBlocoResult
import com.example.chama.utils.TipoVendedor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RifasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val rifaDao: RifaDao = mockk(relaxed = true)
    private val vendedorDao: VendedorDao = mockk(relaxed = true)
    private val crismandoDao: CrismandoDao = mockk(relaxed = true)
    private val colaboradorDao: ColaboradorDao = mockk(relaxed = true)

    private val crismandosFlow = MutableStateFlow(
        listOf(
            Crismando(crismandoId = 1L, nome = "Lucas Cavalcanti"),
            Crismando(crismandoId = 2L, nome = "Mariana Costa")
        )
    )
    private val vendedoresFlow = MutableStateFlow(emptyList<Vendedor>())
    private val rifasFlow = MutableStateFlow(emptyList<Rifa>())
    private val colaboradoresFlow = MutableStateFlow(emptyList<Colaborador>())

    private lateinit var viewModel: RifasViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { crismandoDao.getAllCrismandos() } returns crismandosFlow
        every { vendedorDao.getAllVendedores() } returns vendedoresFlow
        every { rifaDao.getRifas() } returns rifasFlow
        every { rifaDao.getDevolucoes() } returns flowOf(emptyList())
        every { colaboradorDao.getAllColaboradores() } returns colaboradoresFlow

        viewModel = RifasViewModel(rifaDao, vendedorDao, crismandoDao, colaboradorDao, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.subscribeToFlows() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.listaVendedores.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.listaVendedoresFiltrados.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.mapaNomeVendedores.collect {} }
    }

    @Test
    fun testListaVendedoresEFiltragem() = runTest {
        val vendedorExterno = Vendedor(vendedorId = 10L, tipo = TipoVendedor.EXTERNO, nomeExterno = "Pedro Rocha")
        val colaborador = Vendedor(vendedorId = -5L, tipo = TipoVendedor.COLABORADOR, colaboradorId = 5L)
        val colaboradorSemCadastro = Vendedor(vendedorId = 11L, tipo = TipoVendedor.COLABORADOR)

        vendedoresFlow.value = listOf(vendedorExterno, colaborador, colaboradorSemCadastro)
        colaboradoresFlow.value = listOf(Colaborador(colaboradorId = 5L, nome = "Ana Souza"))

        subscribeToFlows()
        advanceUntilIdle()

        val lista = viewModel.listaVendedores.value
        assertEquals(5, lista.size)

        val mapa = viewModel.mapaNomeVendedores.value
        assertEquals("Pedro Rocha", mapa[10L])
        assertEquals("Ana Souza", mapa[-5L])
        assertEquals("Colaborador", mapa[11L])
        assertEquals("Lucas Cavalcanti", mapa[1L])

        viewModel.alterarBuscaVendedor("pedro")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val filtrados = viewModel.listaVendedoresFiltrados.value
        assertEquals(1, filtrados.size)
        assertEquals("Pedro Rocha", filtrados.first().nome)
    }

    @Test
    fun obterAcertoRifas_trazOVendedorMesmoSemTelaObservando() = runTest(testDispatcher) {
        vendedoresFlow.value = listOf(Vendedor(vendedorId = 1L, tipo = TipoVendedor.CRISMANDO))
        rifasFlow.value = listOf(
            Rifa(numero = 1, bloco = 1, estaPaga = true, vendedorId = 1L),
            Rifa(numero = 11, bloco = 2, estaPaga = false, vendedorId = null)
        )

        val acerto = viewModel.obterAcertoRifas()

        assertEquals(listOf("Lucas Cavalcanti", null), acerto.linhas.map { it.vendedor })
        assertEquals(1, acerto.rifasPagas)
    }

    @Test
    fun testListaVendedores_resolveCelularDeCadaTipo() = runTest {
        crismandosFlow.value = listOf(
            Crismando(crismandoId = 1L, nome = "Com Celular", celular = "11911112222", celularResponsavel = "11933334444"),
            Crismando(crismandoId = 2L, nome = "Sem Celular", celular = null, celularResponsavel = "11955556666"),
            Crismando(crismandoId = 3L, nome = "Sem Nada")
        )
        vendedoresFlow.value = listOf(
            Vendedor(vendedorId = 10L, tipo = TipoVendedor.EXTERNO, nomeExterno = "Pedro", celularExterno = "21987654321"),
            Vendedor(vendedorId = -5L, tipo = TipoVendedor.COLABORADOR, colaboradorId = 5L)
        )
        colaboradoresFlow.value = listOf(Colaborador(colaboradorId = 5L, nome = "Ana", celular = "11977778888"))

        subscribeToFlows()
        advanceUntilIdle()

        val porId = viewModel.listaVendedores.value.associateBy { it.id }
        assertEquals("11911112222", porId.getValue(1L).celular)
        assertFalse(porId.getValue(1L).celularDoResponsavel)
        // Crismando sem celular: usa o do responsável e marca isso
        assertEquals("11955556666", porId.getValue(2L).celular)
        assertTrue(porId.getValue(2L).celularDoResponsavel)
        assertNull(porId.getValue(3L).celular)
        assertFalse(porId.getValue(3L).celularDoResponsavel)
        assertEquals("21987654321", porId.getValue(10L).celular)
        assertEquals("11977778888", porId.getValue(-5L).celular)
    }

    @Test
    fun testListaRifasESelecaoRifa() = runTest {
        val rifa1 = Rifa(numero = 1, bloco = 1)
        val rifa2 = Rifa(numero = 2, bloco = 1)

        rifasFlow.value = listOf(rifa1, rifa2)

        subscribeToFlows()
        advanceUntilIdle()

        assertEquals(2, viewModel.listaRifas.value.size)
        assertNull(viewModel.rifaSelecionada.value)

        viewModel.selecionarRifa(rifa1)
        assertEquals(rifa1, viewModel.rifaSelecionada.value)

        viewModel.selecionarRifa(rifa1)
        assertNull(viewModel.rifaSelecionada.value)

        viewModel.selecionarRifa(rifa2)
        assertEquals(rifa2, viewModel.rifaSelecionada.value)
    }

    @Test
    fun testRegistrarVendedor() = runTest {
        viewModel.registrarVendedorExterno("João Paulo")
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            vendedorDao.inserirVendedor(match {
                it.nomeExterno == "João Paulo" && it.tipo == TipoVendedor.EXTERNO && it.celularExterno == null
            })
        }
    }

    @Test
    fun testRegistrarVendedorExterno_comCelular_salvaNormalizado() = runTest {
        viewModel.registrarVendedorExterno("  Maria Lima ", "(11) 99999-8888")
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            vendedorDao.inserirVendedor(match {
                it.nomeExterno == "Maria Lima" && it.celularExterno == "11999998888"
            })
        }
    }

    @Test
    fun testVincularEDesvincularVendedorDoBloco() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 10
        coEvery { rifaDao.buscarDonoDoBloco(3) } returns null

        viewModel.vincularVendedorAoBloco(10L, 3)
        advanceUntilIdle()
        coVerify(timeout = 2000) { rifaDao.vincularVendedorAoBloco(10L, 3) }

        viewModel.desvincularVendedorDoBloco(3)
        advanceUntilIdle()
        coVerify(timeout = 2000) { rifaDao.desvincularVendedorDoBloco(3) }
        coVerify(timeout = 2000) { rifaDao.desfazerDevolucao(3) }
    }

    @Test
    fun testMarcarDevolucaoBloco_registraComVendedorAtualEDesfaz() = runTest {
        rifasFlow.value = (11..20).map { Rifa(numero = it, bloco = 2, vendedorId = 7L) } +
            (21..30).map { Rifa(numero = it, bloco = 3) }
        advanceUntilIdle()

        viewModel.marcarDevolucaoBloco(2, devolvido = true)
        advanceUntilIdle()
        coVerify(timeout = 2000) {
            rifaDao.registrarDevolucao(DevolucaoBloco(bloco = 2, vendedorId = 7L, data = viewModel.dataDeHoje.toString()))
        }

        // Bloco sem vendedor: nada a devolver
        viewModel.marcarDevolucaoBloco(3, devolvido = true)
        advanceUntilIdle()
        coVerify(exactly = 0) { rifaDao.registrarDevolucao(match { it.bloco == 3 }) }

        viewModel.marcarDevolucaoBloco(2, devolvido = false)
        advanceUntilIdle()
        coVerify(timeout = 2000) { rifaDao.desfazerDevolucao(2) }
    }

    @Test
    fun testAlternarPagamentoRifa() = runTest {
        val rifa = Rifa(numero = 1, bloco = 1, estaPaga = false)
        viewModel.alternarPagamentoRifa(rifa)
        advanceUntilIdle()

        coVerify(timeout = 2000) { rifaDao.atualizarPagamentoBloco(1, true) }
    }

    @Test
    fun testSalvarPagamentosBloco_parcial() = runTest {
        rifasFlow.value = (1..20).map { n -> Rifa(numero = n, bloco = (n - 1) / 10 + 1, vendedorId = 1L) }
        advanceUntilIdle()

        viewModel.salvarPagamentosBloco(bloco = 1, numerosPagos = setOf(1, 2, 3))
        advanceUntilIdle()

        coVerify { rifaDao.atualizarPagamentoRifas(listOf(1, 2, 3), true) }
        coVerify { rifaDao.atualizarPagamentoRifas((4..10).toList(), false) }
        // Não mexe em rifas de outros blocos
        coVerify(exactly = 0) { rifaDao.atualizarPagamentoRifas(match { 11 in it }, any()) }
    }

    @Test
    fun testSalvarPagamentosBloco_todasOuNenhuma() = runTest {
        rifasFlow.value = (1..10).map { n -> Rifa(numero = n, bloco = 1, vendedorId = 1L) }
        advanceUntilIdle()

        viewModel.salvarPagamentosBloco(bloco = 1, numerosPagos = (1..10).toSet())
        advanceUntilIdle()
        coVerify { rifaDao.atualizarPagamentoRifas((1..10).toList(), true) }
        coVerify(exactly = 0) { rifaDao.atualizarPagamentoRifas(any(), false) }

        viewModel.salvarPagamentosBloco(bloco = 1, numerosPagos = emptySet())
        advanceUntilIdle()
        coVerify { rifaDao.atualizarPagamentoRifas((1..10).toList(), false) }
    }

    @Test
    fun testGerarBlocosEmLote_quantidadeInvalida_naoFazNada() = runTest {
        viewModel.gerarBlocosEmLote(0)
        viewModel.gerarBlocosEmLote(-5)
        advanceUntilIdle()

        coVerify(exactly = 0) { rifaDao.getMaiorNumeroRifa() }
    }

    @Test
    fun testGerarBlocosEmLote_quantidadeValida_criaRifas() = runTest {
        coEvery { rifaDao.getMaiorNumeroRifa() } returns 10

        viewModel.gerarBlocosEmLote(2)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            rifaDao.inserirRifas(match { rifas ->
                rifas.size == 20 &&
                        rifas.first().numero == 11 &&
                        rifas.first().bloco == 2 &&
                        rifas.last().numero == 30 &&
                        rifas.last().bloco == 3
            })
        }
    }

    @Test
    fun testExcluirUltimosBlocos_quantidadeInvalida_naoFazNada() = runTest {
        viewModel.excluirUltimosBlocos(0)
        advanceUntilIdle()

        coVerify(exactly = 0) { rifaDao.contarRifasEmUsoNosUltimosBlocos(any()) }
    }

    @Test
    fun testExcluirUltimosBlocos_emUsoSemForcar_retornaFalha() = runTest {
        coEvery { rifaDao.contarRifasEmUsoNosUltimosBlocos(2) } returns 3

        var sucesso: Boolean? = null
        var emUso: Int? = null

        viewModel.excluirUltimosBlocos(2, forcar = false) { s, u ->
            sucesso = s
            emUso = u
        }

        advanceUntilIdle()

        coVerify {
            rifaDao.contarRifasEmUsoNosUltimosBlocos(2)
        }

        assertEquals(false, sucesso)
        assertEquals(3, emUso)
        coVerify(exactly = 0) { rifaDao.excluirUltimosBlocos(any()) }
    }

    @Test
    fun testExcluirUltimosBlocos_emUsoComForcar_retornaSucesso() = runTest {
        coEvery { rifaDao.contarRifasEmUsoNosUltimosBlocos(2) } returns 3

        var sucesso: Boolean? = null

        viewModel.excluirUltimosBlocos(2, forcar = true) { s, _ ->
            sucesso = s
        }

        advanceUntilIdle()

        coVerify { rifaDao.excluirUltimosBlocos(2) }

        assertEquals(true, sucesso)
    }

    @Test
    fun testExcluirUltimosBlocos_semUso_retornaSucesso() = runTest {
        coEvery { rifaDao.contarRifasEmUsoNosUltimosBlocos(2) } returns 0

        var sucesso: Boolean? = null

        viewModel.excluirUltimosBlocos(2) { s, _ ->
            sucesso = s
        }

        advanceUntilIdle()

        coVerify { rifaDao.excluirUltimosBlocos(2) }

        assertEquals(true, sucesso)
    }

    @Test
    fun testChecarStatusBloco_deveCobrirTodosOsStatus() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 10
        coEvery { rifaDao.buscarDonoDoBloco(1) } returns null
        coEvery {
            rifaDao.buscarDonoDoBloco(2)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 1L, nomeVendedor = "Lucas")
        coEvery {
            rifaDao.buscarDonoDoBloco(3)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 2L, nomeVendedor = "Mariana")

        val statusInexistente = viewModel.checarStatusBloco(15, crismandoIdAtual = 1L)
        assertTrue(statusInexistente is StatusBlocoRifa.Inexistente)
        assertEquals(10, (statusInexistente as StatusBlocoRifa.Inexistente).ultimoBloco)

        coEvery { rifaDao.getMaiorNumeroBloco() } returns 0
        val statusZero = viewModel.checarStatusBloco(1, crismandoIdAtual = 1L)
        assertTrue(statusZero is StatusBlocoRifa.Inexistente)

        coEvery { rifaDao.getMaiorNumeroBloco() } returns 10

        val statusDisponivel = viewModel.checarStatusBloco(1, crismandoIdAtual = 1L)
        assertTrue(statusDisponivel is StatusBlocoRifa.Disponivel)

        val statusMesmo = viewModel.checarStatusBloco(2, crismandoIdAtual = 1L)
        assertTrue(statusMesmo is StatusBlocoRifa.Ocupado)
        assertTrue((statusMesmo as StatusBlocoRifa.Ocupado).isMesmoCrismando)

        val statusOutro = viewModel.checarStatusBloco(3, crismandoIdAtual = 1L)
        assertTrue(statusOutro is StatusBlocoRifa.Ocupado)
        org.junit.Assert.assertFalse((statusOutro as StatusBlocoRifa.Ocupado).isMesmoCrismando)
        assertEquals("Mariana", statusOutro.nomeResponsavel)
    }

    @Test
    fun testVincularVendedorAoBloco_comCallback_cobreTodosOsResultados() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 5
        coEvery { rifaDao.buscarDonoDoBloco(1) } returns null
        coEvery {
            rifaDao.buscarDonoDoBloco(2)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 10L, nomeVendedor = "Dono 10")
        coEvery {
            rifaDao.buscarDonoDoBloco(3)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 99L, nomeVendedor = "Outro Dono")

        var resSucesso: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(10L, 1) { resSucesso = it }
        advanceUntilIdle()
        assertTrue(resSucesso is VinculoBlocoResult.Sucesso)
        coVerify { rifaDao.vincularVendedorAoBloco(10L, 1) }

        var resInexistente: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(10L, 99) { resInexistente = it }
        advanceUntilIdle()
        assertTrue(resInexistente is VinculoBlocoResult.BlocoInexistente)

        var resMesmo: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(10L, 2) { resMesmo = it }
        advanceUntilIdle()
        assertTrue(resMesmo is VinculoBlocoResult.BlocoOcupado)
        assertEquals("este mesmo crismando", (resMesmo as VinculoBlocoResult.BlocoOcupado).nomeResponsavel)

        var resOutro: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(10L, 3) { resOutro = it }
        advanceUntilIdle()
        assertTrue(resOutro is VinculoBlocoResult.BlocoOcupado)
        assertEquals("Outro Dono", (resOutro as VinculoBlocoResult.BlocoOcupado).nomeResponsavel)

        coEvery { rifaDao.buscarDonoDoBloco(4) } throws RuntimeException("Falha de IO simulada")
        var resErro: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(10L, 4) { resErro = it }
        advanceUntilIdle()
        assertTrue(resErro is VinculoBlocoResult.ErroGenerico)
        assertEquals("Falha de IO simulada", (resErro as VinculoBlocoResult.ErroGenerico).mensagem)
    }

    @Test
    fun testTrocarVendedorDoBloco_blocoOcupado_trocaDonoMantendoPagamentos() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 5
        coEvery {
            rifaDao.buscarDonoDoBloco(3)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 99L, nomeVendedor = "Dono Antigo")

        var resultado: VinculoBlocoResult? = null
        viewModel.trocarVendedorDoBloco(3, 10L) { resultado = it }
        advanceUntilIdle()

        assertTrue(resultado is VinculoBlocoResult.Sucesso)
        coVerify { rifaDao.desfazerDevolucao(3) }
        coVerify { rifaDao.vincularVendedorAoBloco(10L, 3) }
        // Pagamentos do bloco ficam como estavam
        coVerify(exactly = 0) { rifaDao.atualizarPagamentoBloco(any(), any()) }
        coVerify(exactly = 0) { rifaDao.atualizarPagamentoRifas(any(), any()) }
        coVerify(exactly = 0) { rifaDao.desvincularVendedorDoBloco(any()) }
    }

    @Test
    fun testTrocarVendedorDoBloco_mesmoDonoOuBlocoInexistente_naoAlteraNada() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 5
        coEvery {
            rifaDao.buscarDonoDoBloco(2)
        } returns com.example.chama.data.dao.BlocoDonoInfo(vendedorId = 10L, nomeVendedor = "Dono 10")

        var resMesmo: VinculoBlocoResult? = null
        viewModel.trocarVendedorDoBloco(2, 10L) { resMesmo = it }
        advanceUntilIdle()
        assertTrue(resMesmo is VinculoBlocoResult.Sucesso)

        var resInexistente: VinculoBlocoResult? = null
        viewModel.trocarVendedorDoBloco(99, 10L) { resInexistente = it }
        advanceUntilIdle()
        assertTrue(resInexistente is VinculoBlocoResult.BlocoInexistente)

        coVerify(exactly = 0) { rifaDao.vincularVendedorAoBloco(any(), any()) }
        coVerify(exactly = 0) { rifaDao.desfazerDevolucao(any()) }

        coEvery { rifaDao.buscarDonoDoBloco(4) } throws RuntimeException("Falha de IO simulada")
        var resErro: VinculoBlocoResult? = null
        viewModel.trocarVendedorDoBloco(4, 10L) { resErro = it }
        advanceUntilIdle()
        assertTrue(resErro is VinculoBlocoResult.ErroGenerico)
    }

    @Test
    fun testVincularVendedorAoBloco_ultimoBlocoZero_retornaInexistente() = runTest {
        coEvery { rifaDao.getMaiorNumeroBloco() } returns 0

        var resultado: VinculoBlocoResult? = null
        viewModel.vincularVendedorAoBloco(1L, 1) { resultado = it }
        advanceUntilIdle()

        assertTrue(resultado is VinculoBlocoResult.BlocoInexistente)
        assertEquals(0, (resultado as VinculoBlocoResult.BlocoInexistente).ultimoBloco)
    }
}
