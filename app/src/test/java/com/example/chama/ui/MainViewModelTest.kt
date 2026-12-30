package com.example.chama.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.snapshots.Snapshot
import com.example.chama.FiltroPresenca
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Genero
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.TipoVendedor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    private val crismandoDao: CrismandoDao = mockk(relaxed = true)
    private val presencaDao: PresencaDao = mockk(relaxed = true)
    private val vendedorDao: VendedorDao = mockk(relaxed = true)
    private val rifaDao: RifaDao = mockk(relaxed = true)
    private val colaboradorDao: ColaboradorDao = mockk(relaxed = true)

    private val diasComChamadaFlow = MutableStateFlow(listOf("2026-09-20", "2026-09-27"))
    private val crismandosFlow = MutableStateFlow(emptyList<Crismando>())
    private val presencasPorDataFlow = MutableStateFlow(emptyList<Presenca>())
    private val vendedoresFlow = MutableStateFlow(emptyList<Vendedor>())
    private val rifasFlow = MutableStateFlow(emptyList<Rifa>())
    private val todasPresencasFlow = MutableStateFlow(emptyList<Presenca>())
    private val colaboradoresFlow = MutableStateFlow(emptyList<Colaborador>())

    private lateinit var viewModel: MainViewModel

    private val crismandoMock1 = Crismando(crismandoId = 1L, nome = "Lucas Cavalcanti")
    private val crismandoMock2 = Crismando(crismandoId = 2L, nome = "Mariana Costa")

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        crismandosFlow.value = listOf(crismandoMock1, crismandoMock2)
        presencasPorDataFlow.value = listOf(
            Presenca(crismandoId = 1L, data = "2026-09-20", status = StatusPresenca.PRESENTE),
            Presenca(crismandoId = 2L, data = "2026-09-20", status = StatusPresenca.FALTA)
        )
        diasComChamadaFlow.value = listOf("2026-09-20", "2026-09-27")
        vendedoresFlow.value = emptyList()
        rifasFlow.value = emptyList()
        todasPresencasFlow.value = emptyList()
        colaboradoresFlow.value = emptyList()

        coEvery { presencaDao.buscarDiasComPresencas() } returns diasComChamadaFlow
        coEvery { crismandoDao.getAllCrismandos() } returns crismandosFlow
        coEvery { presencaDao.buscarPresencasPorData(any()) } returns presencasPorDataFlow
        coEvery { vendedorDao.getAllVendedores() } returns vendedoresFlow
        coEvery { rifaDao.getRifas() } returns rifasFlow
        coEvery { presencaDao.buscarTodasAsPresencas() } returns todasPresencasFlow
        coEvery { presencaDao.buscarTodasAsPresencasStatic() } returns emptyList()
        coEvery { colaboradorDao.getAllColaboradores() } returns colaboradoresFlow
        coEvery { colaboradorDao.buscarTodosStatic() } returns emptyList()
        coEvery { vendedorDao.buscarTodosStatic() } returns emptyList()

        viewModel = MainViewModel(crismandoDao, presencaDao, vendedorDao, rifaDao, colaboradorDao, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.subscribeToFlows() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.listaCrismandosFiltrada.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.presencasDoDia.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.totalPresentes.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.totalAusentes.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.listaVendedores.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.listaVendedoresFiltrados.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.mapaNomeVendedores.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.todasPresencas.collect {}
        }
    }

    @Test
    fun testInicializacaoDeDiasESelecaoDefault() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        assertTrue(viewModel.diaSelecionado.value.isNotBlank())
        assertEquals(2, viewModel.diasComChamada.value.size)
    }

    @Test
    fun testInit_comDiasSemUltimoDomingo_selecionaEncontroMaisRecente() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(listOf("2025-01-01", "2025-01-08"))
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, testDispatcher)
        advanceUntilIdle()

        // Sem o último domingo na lista, cai no encontro mais recente até hoje
        assertEquals("2025-01-08", localViewModel.diaSelecionado.value)
    }

    @Test
    fun testInit_comDiasVazios_diaSelecionadoPermaneceVazio() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, testDispatcher)
        advanceUntilIdle()

        assertEquals("", localViewModel.diaSelecionado.value)
    }

    @Test
    fun testFiltroPorNomeComAcentos() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        viewModel.alterarFiltroNome("lucas")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(1, viewModel.listaCrismandosFiltrada.value.size)
        assertEquals("Lucas Cavalcanti", viewModel.listaCrismandosFiltrada.value.first().nome)

        viewModel.alterarFiltroNome("")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(2, viewModel.listaCrismandosFiltrada.value.size)
    }

    @Test
    fun testAlterarFiltroNome_resetaCrismandoSelecionado() = runTest {
        subscribeToFlows()
        viewModel.selecionarCrismando(crismandoMock1)
        assertEquals(crismandoMock1, viewModel.crismandoSelecionado.value)

        viewModel.alterarFiltroNome("Mariana")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertNull(viewModel.crismandoSelecionado.value)
        assertEquals("Mariana", viewModel.filtroNomeSelecionado.value)
    }

    @Test
    fun testFiltroPresencaPresentesEAusentes() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        viewModel.alterarFiltroPresenca(FiltroPresenca.PRESENTES)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(1, viewModel.listaCrismandosFiltrada.value.size)
        assertEquals(1L, viewModel.listaCrismandosFiltrada.value.first().crismandoId)

        viewModel.alterarFiltroPresenca(FiltroPresenca.AUSENTES)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(1, viewModel.listaCrismandosFiltrada.value.size)
        assertEquals(2L, viewModel.listaCrismandosFiltrada.value.first().crismandoId)

        viewModel.alterarFiltroPresenca(FiltroPresenca.TODOS)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(2, viewModel.listaCrismandosFiltrada.value.size)
    }

    @Test
    fun testSelecionarCrismando_alternaSelecao() {
        assertNull(viewModel.crismandoSelecionado.value)

        viewModel.selecionarCrismando(crismandoMock1)
        assertEquals(crismandoMock1, viewModel.crismandoSelecionado.value)

        viewModel.selecionarCrismando(crismandoMock1)
        assertNull(viewModel.crismandoSelecionado.value)

        viewModel.selecionarCrismando(crismandoMock2)
        assertEquals(crismandoMock2, viewModel.crismandoSelecionado.value)

        viewModel.selecionarCrismando(null)
        assertNull(viewModel.crismandoSelecionado.value)
    }

    @Test
    fun testTotalPresentesEAusentes() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        assertEquals(1, viewModel.totalPresentes.value)
        assertEquals(1, viewModel.totalAusentes.value)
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

        viewModel.alterarFiltroNome("pedro")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val filtrados = viewModel.listaVendedoresFiltrados.value
        assertEquals(1, filtrados.size)
        assertEquals("Pedro Rocha", filtrados.first().nome)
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
    fun testRegistrarCrismando_semGeneroInformaGeneroEIniciaPresencas() = runTest {
        coEvery { crismandoDao.inserir(any()) } returns 100L

        val novo = Crismando(nome = "Fernanda Silva", genero = null)
        viewModel.registrarCrismando(novo)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            crismandoDao.inserir(match { it.genero == Genero.FEMININO })
        }
        coVerify(timeout = 2000) {
            vendedorDao.inserirVendedor(Vendedor(vendedorId = 100L, tipo = TipoVendedor.CRISMANDO))
        }
        coVerify(timeout = 2000) {
            presencaDao.gerarListaPresenca(match {
                it.size == 2 && it.all { p -> p.crismandoId == 100L && p.status == StatusPresenca.FALTA }
            })
        }
    }

    @Test
    fun testRegistrarCrismando_comGeneroMantemGenero() = runTest {
        coEvery { crismandoDao.inserir(any()) } returns 101L

        val novo = Crismando(nome = "Ariel", genero = Genero.MASCULINO)
        viewModel.registrarCrismando(novo)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            crismandoDao.inserir(match { it.genero == Genero.MASCULINO })
        }
    }

    @Test
    fun testAlterarData() {
        viewModel.alterarData("2026-10-04")
        assertEquals("2026-10-04", viewModel.diaSelecionado.value)
    }

    @Test
    fun testDefinirStatusPresenca_falta() = runTest {
        viewModel.definirStatusPresenca(1L, "2026-09-20", StatusPresenca.FALTA)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            presencaDao.atualizarPresenca(1L, "2026-09-20", StatusPresenca.FALTA)
        }
    }

    @Test
    fun testDefinirStatusPresenca_presente() = runTest {
        viewModel.definirStatusPresenca(2L, "2026-09-20", StatusPresenca.PRESENTE)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            presencaDao.atualizarPresenca(2L, "2026-09-20", StatusPresenca.PRESENTE)
        }
    }

    @Test
    fun testDefinirStatusPresenca_justificado() = runTest {
        viewModel.definirStatusPresenca(2L, "2026-09-20", StatusPresenca.JUSTIFICADO)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            presencaDao.atualizarPresenca(2L, "2026-09-20", StatusPresenca.JUSTIFICADO)
        }
    }

    @Test
    fun testObterTodasPresencasAtualizadas() = runTest {
        val presencas = listOf(Presenca(crismandoId = 1L, data = "2026-09-20", status = StatusPresenca.PRESENTE))
        coEvery { presencaDao.buscarTodasAsPresencasStatic() } returns presencas

        val resultado = viewModel.obterTodasPresencasAtualizadas()
        assertEquals(1, resultado.size)
        assertEquals(1L, resultado.first().crismandoId)
    }

    @Test
    fun testLimparDatabase() {
        viewModel.limparDatabase()

        coVerify { presencaDao.deleteAllPresencas() }
        coVerify { vendedorDao.deletarVendedoresCRISMANDO() }
        coVerify { crismandoDao.deleteAllCrismandos() }
    }

    @Test
    fun testRegistrarVendedor() = runTest {
        viewModel.registrarVendedor("João Paulo", TipoVendedor.EXTERNO)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            vendedorDao.inserirVendedor(match {
                it.nomeExterno == "João Paulo" && it.tipo == TipoVendedor.EXTERNO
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
    fun testAtualizarCrismando() = runTest {
        viewModel.atualizarCrismando(crismandoMock1)
        advanceUntilIdle()

        coVerify(timeout = 2000) { crismandoDao.atualizar(crismandoMock1) }
    }

    @Test
    fun testExcluirCrismando() = runTest {
        viewModel.excluirCrismando(1L)
        advanceUntilIdle()

        coVerify(timeout = 2000) { rifaDao.desvincularRifasDoVendedor(1L) }
        coVerify(timeout = 2000) { presencaDao.deletarPresencasPorCrismando(1L) }
        coVerify(timeout = 2000) { vendedorDao.deletarVendedorPorId(1L) }
        coVerify(timeout = 2000) { crismandoDao.deletarCrismando(1L) }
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
    fun testExportarBackupCompletoCSV() = runTest {
        coEvery { presencaDao.buscarTodasAsPresencasStatic() } returns listOf(
            Presenca(crismandoId = 1L, data = "2026-09-20", status = StatusPresenca.PRESENTE),
            Presenca(crismandoId = 2L, data = "2026-09-20", status = StatusPresenca.FALTA)
        )
        rifasFlow.value = listOf(
            Rifa(numero = 1, bloco = 1, vendedorId = 1L, estaPaga = true),
            Rifa(numero = 2, bloco = 1, vendedorId = 1L, estaPaga = false),
            Rifa(numero = 3, bloco = 1, vendedorId = 1L, estaPaga = true)
        )

        subscribeToFlows()
        advanceUntilIdle()

        val csv = viewModel.exportarBackupCompletoCSV()

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Lucas Cavalcanti"))
        assertTrue(csv.contains("Mariana Costa"))
        assertEquals("1", colunaDaLinha(csv, "Lucas Cavalcanti", 21))

        val cabecalho = csv.removePrefix("\uFEFF").lines().first().split(",")
        assertEquals("RifasPagas", cabecalho.last())
        assertEquals("\"1;3\"", ultimaColunaDaLinha(csv, "Lucas Cavalcanti"))
        assertEquals("", ultimaColunaDaLinha(csv, "Mariana Costa"))
    }

    @Test
    fun testImportarBackupZip_comRifasPagas_marcaPagamentosDosBlocos() = runTest {
        val tempDir = Files.createTempDirectory("test_import_pagas").toFile()
        val zipFile = File(tempDir, "backup.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val cabecalho = listOf(
                "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
                "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
                "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
                "RelacionamentoResponsavel", "CelularResponsavel",
                "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
                "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa", "20/09/26", "RifasPagas"
            ).joinToString(",") + "\n"

            // 35 pertence ao bloco 4, que não é dele: deve ser ignorada
            val linha = listOf(
                "Lucas Cavalcanti", "", "2000-01-01", "", "", "", "", "", "", "", "", "", "", "", "",
                "S", "S", "", "", "N", "S", "1;2", "O", "\"1;12;35\""
            ).joinToString(",") + "\n"

            zos.write((cabecalho + linha).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 50L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        verify(timeout = 2000) { rifaDao.atualizarPagamentoRifas(listOf(1, 12), true) }
        coVerify(timeout = 2000) { presencaDao.gerarListaPresenca(match { it.size == 1 && it.first().status == StatusPresenca.PRESENTE }) }
    }

    @Test
    fun testExportarBackupCompletoZip() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val mockContext = mockk<Context>(relaxed = true)
        val tempDir = Files.createTempDirectory("test_zip").toFile()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir

        val zip = viewModel.exportarBackupCompletoZip(mockContext)

        assertTrue(zip.exists())
        assertTrue(zip.name.matches(Regex("""backup_chama_\d{4}-\d{2}-\d{2}\.zip""")))
    }

    @Test
    fun testImportarBackupZip_comSucesso() = runTest {
        val tempDir = Files.createTempDirectory("test_import").toFile()
        val zipFile = File(tempDir, "backup.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val cabecalho = listOf(
                "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
                "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
                "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
                "RelacionamentoResponsavel", "CelularResponsavel",
                "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
                "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa", "20/09/26"
            ).joinToString(",") + "\n"

            val linha = listOf(
                "Lucas Cavalcanti", "", "2000-01-01", "", "", "", "", "", "", "", "", "", "", "", "",
                "S", "S", "", "", "N", "S", "1;2", "O"
            ).joinToString(",") + "\n"

            zos.write((cabecalho + linha).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 50L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(timeout = 2000) { presencaDao.deleteAllPresencas() }
        coVerify(timeout = 2000) { crismandoDao.inserir(match { it.nome == "Lucas Cavalcanti" }) }
        coVerify(timeout = 2000) { vendedorDao.inserirVendedor(Vendedor(vendedorId = 50L, tipo = TipoVendedor.CRISMANDO)) }
        verify(timeout = 2000) { rifaDao.vincularVendedorAoBloco(50L, 1) }
        verify(timeout = 2000) { rifaDao.vincularVendedorAoBloco(50L, 2) }
        coVerify(timeout = 2000) { presencaDao.gerarListaPresenca(match { it.first().status == StatusPresenca.PRESENTE }) }
        verify(exactly = 0) { rifaDao.atualizarPagamentoRifas(any(), any()) }
    }

    @Test
    fun testImportarBackupZip_comCsvVazioOuInexistente_naoProcessa() = runTest {
        val tempDir = Files.createTempDirectory("test_import_empty").toFile()
        val zipFile = File(tempDir, "backup_empty.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("outro.txt"))
            zos.write("conteudo".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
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
        assertEquals("Mariana", (statusOutro as StatusBlocoRifa.Ocupado).nomeResponsavel)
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
    fun testImportarBackupZip_comSacramentosCompletosEPresencaAlternativa() = runTest {
        val tempDir = Files.createTempDirectory("test_import_sacramentos").toFile()
        val zipFile = File(tempDir, "backup_sacramentos.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val cabecalho = listOf(
                "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
                "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
                "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
                "RelacionamentoResponsavel", "CelularResponsavel",
                "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
                "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa", "20/09/26"
            ).joinToString(",") + "\n"

            val linha1 = listOf(
                "Carlos Teste", "", "2002-05-10", "", "", "", "", "", "", "", "", "", "", "", "",
                "N", "S", "Nenhuma", "", "N", "N", "1", "P"
            ).joinToString(",") + "\n"

            zos.write((cabecalho + linha1).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 70L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            crismandoDao.inserir(match {
                it.nome == "Carlos Teste" &&
                        !it.isBatizado &&
                        !it.certidaoBatismoEntregue &&
                        it.paroquiaBatismo == "Nenhuma" &&
                        !it.temPrimeiraComunhao
            })
        }
        coVerify(timeout = 2000) {
            presencaDao.gerarListaPresenca(match { it.first().status == StatusPresenca.PRESENTE })
        }
    }

    @Test
    fun testImportarBackupZip_comCsvApenasCabecalho_naoProcessa() = runTest {
        val tempDir = Files.createTempDirectory("test_import_header_only").toFile()
        val zipFile = File(tempDir, "backup_header.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val csvContent = "Nome,FotoUrl,DataNascimento,Telefone,NomeResponsavel,TelefoneResponsavel,IsBatizado,CertidaoBatismoEntregue,ParoquiaBatismo,TemPrimeiraComunhao,BlocosRifa,20/09/26\n"
            zos.write(csvContent.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarBackupZip_comNomeBlank_ignoraLinha() = runTest {
        val tempDir = Files.createTempDirectory("test_import_blank_name").toFile()
        val zipFile = File(tempDir, "backup_blank_name.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val csvContent = "Nome,FotoUrl,DataNascimento,Telefone,NomeResponsavel,TelefoneResponsavel,IsBatizado,CertidaoBatismoEntregue,ParoquiaBatismo,TemPrimeiraComunhao,BlocosRifa,20/09/26\n" +
                    "   ,,2000-01-01,11999999999,,,,,,,,\n"
            zos.write(csvContent.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarBackupZip_comExcecao_trataErro() = runTest {
        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.contentResolver.openInputStream(mockUri) } throws RuntimeException("Erro ao abrir stream")

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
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

    @Test
    fun testInit_diasSemDomingoRecente_selecionaPrimeiroOrdenado() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        val diasFuturos = listOf("2099-01-02", "2099-01-05")
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(diasFuturos)
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, testDispatcher)
        advanceUntilIdle()

        assertEquals("2099-01-02", localViewModel.diaSelecionado.value)
    }

    @Test
    fun testFiltroNomeComZeroResultados() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        viewModel.alterarFiltroNome("NomeInexistenteXYZ")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertTrue(viewModel.listaCrismandosFiltrada.value.isEmpty())
    }

    @Test
    fun testImportarBackupZip_cabecalhoCurtoESacramentosNumericosEDataInvalida() = runTest {
        val tempDir = Files.createTempDirectory("test_import_short_header").toFile()
        val zipFile = File(tempDir, "backup_short.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val cabecalho = listOf(
                "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
                "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
                "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
                "RelacionamentoResponsavel", "CelularResponsavel",
                "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
                "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa"
            ).joinToString(",") + "\n"

            val linha = listOf(
                "Ana Silva", "", "data_invalida", "", "", "", "", "", "", "", "", "", "", "", "",
                "1", "1", "", "", "1", "0", "bloco_invalido"
            ).joinToString(",") + "\n"

            zos.write((cabecalho + linha).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 80L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(timeout = 2000) {
            crismandoDao.inserir(match {
                it.nome == "Ana Silva" &&
                        it.isBatizado &&
                        it.certidaoBatismoEntregue &&
                        !it.temPrimeiraComunhao
            })
        }
    }

    @Test
    fun testExportarBackupCompletoCSV_semDiasComChamada() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarTodasAsPresencasStatic() } returns emptyList()

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, testDispatcher)
        advanceUntilIdle()

        val csv = localViewModel.exportarBackupCompletoCSV()
        assertTrue(csv.contains("Nome,FotoUrl"))
        assertTrue(csv.contains("Lucas Cavalcanti"))
    }

    @Test
    fun testExportarBackupCompletoCSV_cobreTodosCamposEBrancos() = runTest {
        val crismandoCompleto = Crismando(
            crismandoId = 10L,
            nome = "Ana Completa",
            fotoUrl = "http://foto.com/ana.jpg",
            dataNascimento = "2001-02-03",
            celular = "11988887777",
            relacionamentoResponsavel = "Mae da Ana",
            celularResponsavel = "11977776666",
            isBatizado = false,
            certidaoBatismoEntregue = true,
            paroquiaBatismo = "Paróquia São José",
            temPrimeiraComunhao = false
        )
        crismandosFlow.value = listOf(crismandoCompleto)
        rifasFlow.value = listOf(Rifa(numero = 1, bloco = 5, vendedorId = 10L))

        coEvery { presencaDao.buscarTodasAsPresencasStatic() } returns listOf(
            Presenca(crismandoId = 10L, data = "2026-09-20", status = StatusPresenca.FALTA)
        )

        subscribeToFlows()
        advanceUntilIdle()

        val csv = viewModel.exportarBackupCompletoCSV()

        assertTrue(csv.contains("Ana Completa"))
        assertTrue(csv.contains("http://foto.com/ana.jpg"))
        assertTrue(csv.contains("2001-02-03"))
        assertTrue(csv.contains("11988887777"))
        assertTrue(csv.contains("Mae da Ana"))
        assertTrue(csv.contains("11977776666"))
        assertTrue(csv.contains(",N,S,Paróquia São José,,S,N,"))
        assertEquals("5", colunaDaLinha(csv, "Ana Completa", 21))
        assertTrue(csv.contains("F"))
    }

    // region importarNovoCrismandoCsv

    private val cabecalhoCsvNovo = listOf(
        "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
        "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
        "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
        "RelacionamentoResponsavel", "CelularResponsavel",
        "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
        "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa", "20/09/26", "27/09/26"
    ).joinToString(",")

    private fun contextoComCsv(conteudo: String): Pair<Context, Uri> {
        val arquivo = Files.createTempFile("novo_crismando", ".csv").toFile()
        arquivo.writeText(conteudo, Charsets.UTF_8)
        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(arquivo) }
        return mockContext to mockUri
    }

    @Test
    fun testImportarNovoCrismandoCsv_completo_criaRifasVinculaBlocoEPresencas() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val linha = listOf(
            "ana souza", "", "03/02/2010", "123.456.789-00", "(11) 98888-7777",
            "Santo André", "SP", "", "Rua A, 10", "09000-000", "",
            "jose souza", "maria souza", "Mãe", "11977776666",
            "1", "N", "Paróquia X", "Mauá", "S", "N", "3", "J", "-"
        ).joinToString(",") { if (it.contains(",")) "\"$it\"" else it }
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n$linha\n")

        coEvery { crismandoDao.inserir(any()) } returns 60L
        coEvery { rifaDao.getMaiorNumeroRifa() } returns 10
        var idCriado: Long? = null

        viewModel.importarNovoCrismandoCsv(ctx, uri, onSucesso = { idCriado = it })
        advanceUntilIdle()

        assertEquals(60L, idCriado)
        coVerify {
            crismandoDao.inserir(match {
                it.cpf == "12345678900" &&
                    it.paisNascimento == "Brasil" &&
                    it.cidadeAtual == "Santo André" &&
                    it.cep == "09000000" &&
                    it.isBatizado && !it.batizadoNaDiocese &&
                    it.certidaoBatismoEntregue && !it.temPrimeiraComunhao &&
                    it.paroquiaBatismo == "Paróquia X" &&
                    it.endereco == "Rua A, 10"
            })
        }
        coVerify { vendedorDao.inserirVendedor(Vendedor(vendedorId = 60L, tipo = TipoVendedor.CRISMANDO)) }
        coVerify { rifaDao.inserirRifas(match { it.size == 20 && it.first().numero == 11 && it.last().bloco == 3 }) }
        coVerify { rifaDao.vincularVendedorAoBloco(60L, 3) }
        coVerify {
            presencaDao.gerarListaPresenca(match { lista ->
                lista.size == 2 &&
                    lista.first { it.data == "2026-09-20" }.status == StatusPresenca.JUSTIFICADO &&
                    lista.first { it.data == "2026-09-27" }.status == StatusPresenca.NAO_INSCRITO
            })
        }
    }

    @Test
    fun testImportarNovoCrismandoCsv_blocoJaExistenteEPresenteSemCabecalhoDeDatas() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val cabecalhoSemDatas = cabecalhoCsvNovo.substringBefore(",20/09/26")
        val linha = "Bruno Lima" + ",".repeat(21) + "1"
        val (ctx, uri) = contextoComCsv("$cabecalhoSemDatas\n$linha\n")

        coEvery { crismandoDao.inserir(any()) } returns 61L
        coEvery { rifaDao.getMaiorNumeroRifa() } returns 50

        viewModel.importarNovoCrismandoCsv(ctx, uri)
        advanceUntilIdle()

        coVerify(exactly = 0) { rifaDao.inserirRifas(any()) }
        coVerify { rifaDao.vincularVendedorAoBloco(61L, 1) }
        // Sem datas no CSV: todas as datas do app entram como FALTA
        coVerify {
            presencaDao.gerarListaPresenca(match { lista ->
                lista.size == 2 && lista.all { it.status == StatusPresenca.FALTA }
            })
        }
    }

    @Test
    fun testImportarNovoCrismandoCsv_siglasAlternativasDePresenca() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val linha = "Carla Dias" + ",".repeat(21) + ",p,•"
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n$linha\n")
        coEvery { crismandoDao.inserir(any()) } returns 62L

        viewModel.importarNovoCrismandoCsv(ctx, uri)
        advanceUntilIdle()

        coVerify(exactly = 0) { rifaDao.vincularVendedorAoBloco(62L, any()) }
        coVerify {
            presencaDao.gerarListaPresenca(match { lista ->
                lista.size == 2 && lista.all { it.status == StatusPresenca.PRESENTE }
            })
        }
    }

    @Test
    fun testImportarNovoCrismandoCsv_apenasCabecalho_naoInsere() = runTest {
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n")

        viewModel.importarNovoCrismandoCsv(ctx, uri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarNovoCrismandoCsv_nomeEmBranco_naoInsere() = runTest {
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n,,2010-01-01\n")

        viewModel.importarNovoCrismandoCsv(ctx, uri)
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarNovoCrismandoCsv_erroNaLeitura_chamaOnError() = runTest {
        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.contentResolver.openInputStream(mockUri) } throws RuntimeException("falha")
        var erro: Exception? = null

        viewModel.importarNovoCrismandoCsv(mockContext, mockUri, onError = { erro = it })
        advanceUntilIdle()

        assertEquals("falha", erro?.message)
        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    // endregion

    @Test
    fun testAbonarFaltasRetroativas_viraNaoInscritoAteHoje() = runTest {
        viewModel.abonarFaltasRetroativas(7L)
        advanceUntilIdle()

        coVerify {
            presencaDao.atualizarStatusRetroativo(
                crismandoId = 7L,
                dataLimite = any(),
                novoStatus = StatusPresenca.NAO_INSCRITO,
                statusAtual = StatusPresenca.FALTA
            )
        }
    }

    // region Colaboradores

    @Test
    fun testSalvarColaborador_novo_criaColaboradorEVendedorComIdNegativo() = runTest {
        coEvery { colaboradorDao.inserir(any()) } returns 7L

        viewModel.salvarColaborador(Colaborador(nome = "  ana   souza ", celular = "(11) 91234-5678", email = " Ana@Email.com "))
        advanceUntilIdle()

        verify {
            colaboradorDao.inserir(match {
                it.colaboradorId == 0L && it.nome == "Ana Souza" &&
                    it.celular == "11912345678" && it.email == "ana@email.com"
            })
        }
        verify { vendedorDao.inserirVendedor(Vendedor(vendedorId = -7L, tipo = TipoVendedor.COLABORADOR, colaboradorId = 7L)) }
    }

    @Test
    fun testSalvarColaborador_existente_apenasAtualiza() = runTest {
        viewModel.salvarColaborador(Colaborador(colaboradorId = 3L, nome = "Ana Souza", celular = "123"))
        advanceUntilIdle()

        // Celular inválido não é gravado
        verify { colaboradorDao.atualizar(Colaborador(colaboradorId = 3L, nome = "Ana Souza", celular = null)) }
        verify(exactly = 0) { colaboradorDao.inserir(any()) }
        verify(exactly = 0) { vendedorDao.inserirVendedor(any()) }
    }

    @Test
    fun testSalvarColaborador_nomeEmBranco_naoGrava() = runTest {
        viewModel.salvarColaborador(Colaborador(nome = "   "))
        advanceUntilIdle()

        verify(exactly = 0) { colaboradorDao.inserir(any()) }
    }

    @Test
    fun testRegistrarVendedor_colaborador_viraCadastroDeColaborador() = runTest {
        coEvery { colaboradorDao.inserir(any()) } returns 9L

        viewModel.registrarVendedor("Carla Dias", TipoVendedor.COLABORADOR)
        advanceUntilIdle()

        verify { colaboradorDao.inserir(match { it.nome == "Carla Dias" }) }
        verify { vendedorDao.inserirVendedor(match { it.vendedorId == -9L && it.colaboradorId == 9L && it.nomeExterno == null }) }
    }

    @Test
    fun testExcluirColaborador_liberaBlocosERemoveCadastro() = runTest {
        viewModel.excluirColaborador(Colaborador(colaboradorId = 4L, nome = "Ana Souza"))
        advanceUntilIdle()

        verify { rifaDao.desvincularRifasDoVendedor(-4L) }
        verify { colaboradorDao.deletar(4L) }
    }

    @Test
    fun testExportarVendedoresCSV_incluiColaboradoresEExternosComBlocosEPagamentos() = runTest {
        coEvery { colaboradorDao.buscarTodosStatic() } returns listOf(
            Colaborador(colaboradorId = 5L, nome = "Ana Souza", celular = "11912345678", email = "ana@email.com")
        )
        coEvery { vendedorDao.buscarTodosStatic() } returns listOf(
            Vendedor(vendedorId = 1L, tipo = TipoVendedor.CRISMANDO),
            Vendedor(vendedorId = -5L, tipo = TipoVendedor.COLABORADOR, colaboradorId = 5L),
            Vendedor(vendedorId = 99L, tipo = TipoVendedor.EXTERNO, nomeExterno = "Pedro Rocha")
        )
        rifasFlow.value = listOf(
            Rifa(numero = 11, bloco = 2, vendedorId = -5L, estaPaga = true),
            Rifa(numero = 12, bloco = 2, vendedorId = -5L, estaPaga = false),
            Rifa(numero = 21, bloco = 3, vendedorId = 99L, estaPaga = false)
        )
        subscribeToFlows()
        advanceUntilIdle()

        val linhas = viewModel.exportarVendedoresCSV().removePrefix("\uFEFF").lines().filter { it.isNotBlank() }

        assertEquals("Tipo,Nome,Celular,Email,BlocosRifa,RifasPagas", linhas[0])
        assertEquals("COLABORADOR,Ana Souza,11912345678,ana@email.com,2,11", linhas[1])
        assertEquals("EXTERNO,Pedro Rocha,,,3,", linhas[2])
        assertEquals(3, linhas.size) // crismando fica de fora (já está no dados.csv)
    }

    @Test
    fun testImportarBackupZip_comVendedores_substituiERestauraColaboradoresEExternos() = runTest {
        val tempDir = Files.createTempDirectory("test_import_vendedores").toFile()
        val zipFile = File(tempDir, "backup.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val cabecalho = listOf(
                "Nome", "FotoUrl", "DataNascimento", "CPF", "Celular",
                "CidadeNascimento", "EstadoNascimento", "PaisNascimento",
                "Endereco", "CEP", "CidadeAtual", "NomePai", "NomeMae",
                "RelacionamentoResponsavel", "CelularResponsavel",
                "IsBatizado", "BatizadoNaDiocese", "ParoquiaBatismo", "CidadeBatismo",
                "CertidaoBatismoEntregue", "TemPrimeiraComunhao", "BlocosRifa", "RifasPagas"
            ).joinToString(",") + "\n"
            val linha = listOf(
                "Lucas Cavalcanti", "", "2000-01-01", "", "", "", "", "", "", "", "", "", "", "", "",
                "S", "S", "", "", "N", "S", "1", ""
            ).joinToString(",") + "\n"
            zos.write((cabecalho + linha).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("vendedores.csv"))
            zos.write(
                (
                    "\uFEFFTipo,Nome,Celular,Email,BlocosRifa,RifasPagas\n" +
                        "COLABORADOR,Ana Souza,11912345678,ana@email.com,\"3;4\",\"21;45\"\n" +
                        "EXTERNO,Pedro Rocha,,,2,\n" +
                        "CRISMANDO,Ignorado,,,5,\n"
                    ).toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 50L
        coEvery { colaboradorDao.inserir(any()) } returns 8L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        verify(timeout = 2000) { rifaDao.zerarPagamentos() }
        verify(timeout = 2000) { colaboradorDao.deletarTodos() }
        verify(timeout = 2000) { vendedorDao.deletarVendedoresExternos() }
        // Rifas criadas até o maior bloco entre crismandos e vendedores (bloco 4)
        verify(timeout = 2000) { rifaDao.inserirRifas(match { it.size == 40 }) }

        verify(timeout = 2000) {
            colaboradorDao.inserir(Colaborador(nome = "Ana Souza", celular = "11912345678", email = "ana@email.com"))
        }
        verify(timeout = 2000) { rifaDao.vincularVendedorAoBloco(-8L, 3) }
        verify(timeout = 2000) { rifaDao.vincularVendedorAoBloco(-8L, 4) }
        verify(timeout = 2000) { rifaDao.atualizarPagamentoRifas(listOf(21), true) }

        verify(timeout = 2000) {
            vendedorDao.inserirVendedor(match { it.tipo == TipoVendedor.EXTERNO && it.nomeExterno == "Pedro Rocha" })
        }
        verify(exactly = 0) { rifaDao.vincularVendedorAoBloco(any(), 5) }
    }

    @Test
    fun testImportarBackupZip_semVendedores_mantemColaboradoresAtuais() = runTest {
        val tempDir = Files.createTempDirectory("test_import_sem_vendedores").toFile()
        val zipFile = File(tempDir, "backup.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val conteudo = "Nome,FotoUrl,DataNascimento\nLucas Cavalcanti,,2000-01-01\n"
            zos.write(conteudo.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.cacheDir } returns tempDir
        every { mockContext.getCacheDir() } returns tempDir
        every { mockContext.filesDir } returns tempDir
        every { mockContext.getFilesDir() } returns tempDir
        every { mockContext.contentResolver.openInputStream(mockUri) } answers { FileInputStream(zipFile) }

        coEvery { crismandoDao.inserir(any()) } returns 50L

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        coVerify(timeout = 2000) { crismandoDao.inserir(any()) }
        verify(exactly = 0) { colaboradorDao.deletarTodos() }
        verify(exactly = 0) { vendedorDao.deletarVendedoresExternos() }
        verify(exactly = 0) { rifaDao.zerarPagamentos() }
    }

    // endregion

    private fun colunaDaLinha(csv: String, nome: String, indice: Int): String? =
        csv.lines().firstOrNull { it.startsWith(nome) }?.split(",")?.getOrNull(indice)

    private fun ultimaColunaDaLinha(csv: String, nome: String): String? =
        csv.lines().firstOrNull { it.startsWith(nome) }?.substringAfterLast(",")
}
