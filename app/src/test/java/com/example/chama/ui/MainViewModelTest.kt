package com.example.chama.ui

import org.junit.Assert.assertFalse
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.compose.runtime.snapshots.Snapshot
import com.example.chama.domain.presencas.FiltroPresenca
import com.example.chama.data.backup.lerCrismandoDoCsv
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Genero
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.ModoPresenca
import com.example.chama.utils.TipoVendedor
import com.example.chama.domain.presencas.filtrarPorNomeEPresenca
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
import java.io.FileInputStream
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    private val crismandoDao: CrismandoDao = mockk(relaxed = true)
    private val presencaDao: PresencaDao = mockk(relaxed = true)
    private val vendedorDao: VendedorDao = mockk(relaxed = true)
    private val rifaDao: RifaDao = mockk(relaxed = true)
    private val colaboradorDao: ColaboradorDao = mockk(relaxed = true)
    private val presencaColaboradorDao: PresencaColaboradorDao = mockk(relaxed = true)

    private val diasComChamadaFlow = MutableStateFlow(listOf("2026-09-20", "2026-09-27"))
    private val crismandosFlow = MutableStateFlow(emptyList<Crismando>())
    private val presencasPorDataFlow = MutableStateFlow(emptyList<Presenca>())
    private val vendedoresFlow = MutableStateFlow(emptyList<Vendedor>())
    private val rifasFlow = MutableStateFlow(emptyList<Rifa>())
    private val todasPresencasFlow = MutableStateFlow(emptyList<Presenca>())
    private val colaboradoresFlow = MutableStateFlow(emptyList<Colaborador>())
    private val presencasColaboradoresFlow = MutableStateFlow(emptyList<PresencaColaborador>())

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
        presencasColaboradoresFlow.value = emptyList()

        coEvery { presencaDao.buscarDiasComPresencas() } returns diasComChamadaFlow
        coEvery { crismandoDao.getAllCrismandos() } returns crismandosFlow
        coEvery { presencaDao.buscarPresencasPorData(any()) } returns presencasPorDataFlow
        coEvery { vendedorDao.getAllVendedores() } returns vendedoresFlow
        coEvery { rifaDao.getRifas() } returns rifasFlow
        coEvery { rifaDao.getDevolucoes() } returns kotlinx.coroutines.flow.flowOf(emptyList())
        coEvery { presencaDao.buscarTodasAsPresencas() } returns todasPresencasFlow
        coEvery { presencaDao.buscarTodasAsPresencasStatic() } returns emptyList()
        coEvery { colaboradorDao.getAllColaboradores() } returns colaboradoresFlow
        coEvery { colaboradorDao.buscarTodosStatic() } returns emptyList()
        coEvery { presencaColaboradorDao.buscarPorData(any()) } returns presencasColaboradoresFlow
        coEvery { presencaColaboradorDao.buscarTodas() } returns presencasColaboradoresFlow
        coEvery { presencaColaboradorDao.buscarTodasStatic() } returns emptyList()
        coEvery { vendedorDao.buscarTodosStatic() } returns emptyList()

        viewModel = MainViewModel(crismandoDao, presencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, testDispatcher)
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

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, testDispatcher)
        advanceUntilIdle()

        // Sem o último domingo na lista, cai no encontro mais recente até hoje
        assertEquals("2025-01-08", localViewModel.diaSelecionado.value)
    }

    @Test
    fun testInit_comDiasVazios_diaSelecionadoPermaneceVazio() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, testDispatcher)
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

    /** SQLiteConstraintException real se o android.jar dos testes permitir; senão, um mock dela. */
    private fun excecaoCpfDuplicado(): SQLiteConstraintException =
        runCatching { SQLiteConstraintException("UNIQUE constraint failed: crismandos.cpf") }
            .getOrElse { mockk(relaxed = true) }

    @Test
    fun testRegistrarCrismando_cpfDuplicado_naoAlteraExistenteEAvisa() = runTest {
        every { crismandoDao.inserir(any()) } throws excecaoCpfDuplicado()
        every { crismandoDao.buscarPorCpf("12345678900") } returns crismandoMock2.copy(cpf = "12345678900")

        var sucesso = false
        var erro: String? = null
        viewModel.registrarCrismando(
            Crismando(nome = "Fernanda Silva", cpf = "123.456.789-00"),
            onSucesso = { sucesso = true },
            onErro = { erro = it }
        )
        advanceUntilIdle()

        assertFalse(sucesso)
        assertEquals("Já existe um crismando com este CPF: Mariana Costa", erro)
        coVerify { crismandoDao.inserir(match { it.cpf == "12345678900" }) }
        // Nada mais é criado para o cadastro recusado
        coVerify(exactly = 0) { vendedorDao.inserirVendedor(any()) }
        coVerify(exactly = 0) { presencaDao.gerarListaPresenca(any()) }
    }

    @Test
    fun testRegistrarCrismando_cpfEmBrancoViraNull() = runTest {
        coEvery { crismandoDao.inserir(any()) } returns 102L

        var sucesso = false
        viewModel.registrarCrismando(Crismando(nome = "Ariel", cpf = ""), onSucesso = { sucesso = true })
        advanceUntilIdle()

        coVerify { crismandoDao.inserir(match { it.cpf == null }) }
        assertTrue(sucesso)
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
    fun testAtualizarCrismando() = runTest {
        viewModel.atualizarCrismando(crismandoMock1)
        advanceUntilIdle()

        coVerify(timeout = 2000) { crismandoDao.atualizar(crismandoMock1) }
    }

    @Test
    fun testAtualizarCrismando_cpfDuplicado_naoDerrubaEAvisa() = runTest {
        val editado = crismandoMock1.copy(cpf = "12345678900")
        every { crismandoDao.atualizar(editado) } throws excecaoCpfDuplicado()
        every { crismandoDao.buscarPorCpf("12345678900") } returns crismandoMock2.copy(cpf = "12345678900")

        var sucesso = false
        var erro: String? = null
        viewModel.atualizarCrismando(editado, onSucesso = { sucesso = true }, onErro = { erro = it })
        advanceUntilIdle()

        assertFalse(sucesso)
        assertEquals("Já existe um crismando com este CPF: Mariana Costa", erro)
    }

    @Test
    fun testAtualizarCrismando_cpfVazioViraNull() = runTest {
        var sucesso = false
        viewModel.atualizarCrismando(crismandoMock1.copy(cpf = "  "), onSucesso = { sucesso = true })
        advanceUntilIdle()

        coVerify { crismandoDao.atualizar(match { it.crismandoId == 1L && it.cpf == null }) }
        assertTrue(sucesso)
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
    fun testInit_diasSemDomingoRecente_selecionaPrimeiroOrdenado() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        val diasFuturos = listOf("2099-01-02", "2099-01-05")
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(diasFuturos)
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, testDispatcher)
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

    // region importarNovoCrismando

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
    fun testImportarNovoCrismando_completo_criaRifasVinculaBlocoEPresencas() = runTest {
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

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) }, onSucesso = { idCriado = it })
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
    fun testImportarNovoCrismando_blocoJaExistenteEPresenteSemCabecalhoDeDatas() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val cabecalhoSemDatas = cabecalhoCsvNovo.substringBefore(",20/09/26")
        val linha = "Bruno Lima" + ",".repeat(21) + "1"
        val (ctx, uri) = contextoComCsv("$cabecalhoSemDatas\n$linha\n")

        coEvery { crismandoDao.inserir(any()) } returns 61L
        coEvery { rifaDao.getMaiorNumeroRifa() } returns 50

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) })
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
    fun testImportarNovoCrismando_siglasAlternativasDePresenca() = runTest {
        subscribeToFlows()
        advanceUntilIdle()

        val linha = "Carla Dias" + ",".repeat(21) + ",p,•"
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n$linha\n")
        coEvery { crismandoDao.inserir(any()) } returns 62L

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) })
        advanceUntilIdle()

        coVerify(exactly = 0) { rifaDao.vincularVendedorAoBloco(62L, any()) }
        coVerify {
            presencaDao.gerarListaPresenca(match { lista ->
                lista.size == 2 && lista.all { it.status == StatusPresenca.PRESENTE }
            })
        }
    }

    @Test
    fun testImportarNovoCrismando_cpfDuplicado_avisaSemVincular() = runTest {
        val linha = "Bruno Lima,,,12345678900" + ",".repeat(18) + "1"
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n$linha\n")
        every { crismandoDao.inserir(any()) } throws excecaoCpfDuplicado()
        every { crismandoDao.buscarPorCpf("12345678900") } returns crismandoMock2.copy(cpf = "12345678900")
        var erro: Exception? = null

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) }, onError = { erro = it })
        advanceUntilIdle()

        assertEquals("Já existe um crismando com este CPF: Mariana Costa", erro?.message)
        coVerify(exactly = 0) { vendedorDao.inserirVendedor(any()) }
        coVerify(exactly = 0) { rifaDao.vincularVendedorAoBloco(any(), any()) }
    }

    @Test
    fun testImportarNovoCrismando_apenasCabecalho_naoInsere() = runTest {
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n")

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) })
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarNovoCrismando_nomeEmBranco_naoInsere() = runTest {
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n,,2010-01-01\n")

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(ctx, uri) })
        advanceUntilIdle()

        coVerify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testImportarNovoCrismando_erroNaLeitura_chamaOnError() = runTest {
        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.contentResolver.openInputStream(mockUri) } throws RuntimeException("falha")
        var erro: Exception? = null

        viewModel.importarNovoCrismando({ lerCrismandoDoCsv(mockContext, mockUri) }, onError = { erro = it })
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
    fun testExcluirColaborador_liberaBlocosERemoveCadastro() = runTest {
        viewModel.excluirColaborador(Colaborador(colaboradorId = 4L, nome = "Ana Souza"))
        advanceUntilIdle()

        verify { rifaDao.desvincularRifasDoVendedor(-4L) }
        verify { colaboradorDao.deletar(4L) }
    }

    // endregion

    // region Presença de colaboradores

    @Test
    fun testAlterarModoPresenca_limpaBuscaESelecao() = runTest {
        viewModel.alterarFiltroNome("ana")
        viewModel.alterarModoPresenca(ModoPresenca.COLABORADORES)

        assertEquals(ModoPresenca.COLABORADORES, viewModel.modoPresenca.value)
        assertEquals("", viewModel.filtroNomeSelecionado.value)
        assertEquals(null, viewModel.crismandoSelecionado.value)
    }

    @Test
    fun testListaColaboradoresFiltrada_porNomeEPresenca() = runTest {
        colaboradoresFlow.value = listOf(
            Colaborador(colaboradorId = 1L, nome = "Ana Souza"),
            Colaborador(colaboradorId = 2L, nome = "Bruno Lima"),
            Colaborador(colaboradorId = 3L, nome = "Álvaro Dias")
        )
        presencasColaboradoresFlow.value = listOf(
            PresencaColaborador(1L, "2026-09-20", StatusPresenca.PRESENTE),
            PresencaColaborador(3L, "2026-09-20", StatusPresenca.JUSTIFICADO)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.listaColaboradoresFiltrada.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.totalPresentesColaboradores.collect {} }
        advanceUntilIdle()

        assertEquals(3, viewModel.listaColaboradoresFiltrada.value.size)
        assertEquals(2, viewModel.totalPresentesColaboradores.value)

        viewModel.alterarFiltroPresenca(FiltroPresenca.AUSENTES)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(listOf("Bruno Lima"), viewModel.listaColaboradoresFiltrada.value.map { it.nome })

        viewModel.alterarFiltroPresenca(FiltroPresenca.TODOS)
        viewModel.alterarFiltroNome("alvaro")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(listOf("Álvaro Dias"), viewModel.listaColaboradoresFiltrada.value.map { it.nome })
    }

    @Test
    fun testDefinirStatusPresencaColaborador_gravaRegistro() = runTest {
        viewModel.definirStatusPresencaColaborador(4L, "2026-09-20", StatusPresenca.PRESENTE)
        advanceUntilIdle()

        verify { presencaColaboradorDao.definir(PresencaColaborador(4L, "2026-09-20", StatusPresenca.PRESENTE)) }
    }

    @Test
    fun testDefinirStatusPresencaColaborador_semData_naoGrava() = runTest {
        viewModel.definirStatusPresencaColaborador(4L, "", StatusPresenca.PRESENTE)
        advanceUntilIdle()

        verify(exactly = 0) { presencaColaboradorDao.definir(any()) }
    }

    @Test
    fun testFiltrarPorNomeEPresenca_presenteIncluiJustificado() {
        val pessoas = listOf("Ana" to StatusPresenca.PRESENTE, "Bia" to StatusPresenca.FALTA, "Caio" to StatusPresenca.JUSTIFICADO)

        val presentes = filtrarPorNomeEPresenca(pessoas, { it.first }, { it.second }, "", FiltroPresenca.PRESENTES)
        val ausentes = filtrarPorNomeEPresenca(pessoas, { it.first }, { it.second }, "", FiltroPresenca.AUSENTES)

        assertEquals(listOf("Ana", "Caio"), presentes.map { it.first })
        assertEquals(listOf("Bia"), ausentes.map { it.first })
    }

    // endregion
}
