package com.example.chama.ui

import org.junit.Assert.assertFalse
import java.util.zip.ZipInputStream
import io.mockk.slot
import com.example.chama.data.backup.BackupLegado
import com.example.chama.data.backup.BackupNormalizado
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.backup.ResumoBackup
import com.example.chama.data.dao.BackupDao
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.compose.runtime.snapshots.Snapshot
import com.example.chama.FiltroPresenca
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.entity.DevolucaoBloco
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
    private val presencaColaboradorDao: PresencaColaboradorDao = mockk(relaxed = true)
    private val backupDao: BackupDao = mockk(relaxed = true)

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
        every { backupDao.lerTudo() } returns DadosBackup(crismandos = listOf(crismandoMock1, crismandoMock2))

        viewModel = MainViewModel(crismandoDao, presencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, backupDao, testDispatcher)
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

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, backupDao, testDispatcher)
        advanceUntilIdle()

        // Sem o último domingo na lista, cai no encontro mais recente até hoje
        assertEquals("2025-01-08", localViewModel.diaSelecionado.value)
    }

    @Test
    fun testInit_comDiasVazios_diaSelecionadoPermaneceVazio() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, backupDao, testDispatcher)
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
                it.nomeExterno == "João Paulo" && it.tipo == TipoVendedor.EXTERNO && it.celularExterno == null
            })
        }
    }

    @Test
    fun testRegistrarVendedorExterno_comCelular_salvaNormalizado() = runTest {
        viewModel.registrarVendedor("  Maria Lima ", TipoVendedor.EXTERNO, "(11) 99999-8888")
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

        every { backupDao.lerTudo() } returns DadosBackup(
            rifas = listOf(Rifa(numero = 5, bloco = 1, estaPaga = true), Rifa(numero = 35, bloco = 4, estaPaga = true))
        )

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        val restaurado = restauracaoCapturada()
        // Com a coluna RifasPagas, o pagamento passa a ser exatamente o do backup
        assertEquals(listOf(1, 12), restaurado.rifas.filter { it.estaPaga }.map { it.numero })
        assertEquals(StatusPresenca.PRESENTE, restaurado.presencas.single().status)
    }

    private fun restauracaoCapturada(): DadosBackup {
        val restaurado = slot<DadosBackup>()
        verify(exactly = 1) { backupDao.substituirTudo(capture(restaurado)) }
        // O caminho antigo (apagar e inserir linha a linha, fora de transação) não é mais usado
        verify(exactly = 0) { crismandoDao.deleteAllCrismandos() }
        verify(exactly = 0) { crismandoDao.inserir(any()) }
        return restaurado.captured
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
        assertTrue(zip.name, zip.name.matches(Regex("""chama_bkp_v1_\d{8}_\d{4}\.zip""")))

        val entradas = mutableMapOf<String, String>()
        ZipInputStream(FileInputStream(zip)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entradas[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        // Formato normalizado: manifest + um CSV por tabela, sem o dados.csv antigo
        assertTrue(entradas.containsKey(BackupNormalizado.MANIFEST))
        assertTrue(entradas.containsKey(BackupNormalizado.RIFAS))
        assertFalse(entradas.containsKey("dados.csv"))
        val crismandos = entradas.getValue(BackupNormalizado.CRISMANDOS).lines().filter { it.isNotBlank() }
        assertEquals(3, crismandos.size)
        assertTrue(crismandos[1].startsWith("1,Lucas Cavalcanti,"))
    }

    private fun zipComArquivos(arquivos: Map<String, String>, extras: Map<String, ByteArray> = emptyMap()): File {
        val tempDir = Files.createTempDirectory("test_backup_normalizado").toFile()
        val zipFile = File(tempDir, "backup.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            arquivos.forEach { (nome, conteudo) ->
                zos.putNextEntry(ZipEntry(nome))
                zos.write(conteudo.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            extras.forEach { (nome, bytes) ->
                zos.putNextEntry(ZipEntry(nome))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return zipFile
    }

    private fun contextoParaZip(zipFile: File, uri: Uri): Context {
        val pasta = Files.createTempDirectory("test_files").toFile()
        val mockContext = mockk<Context>(relaxed = true)
        every { mockContext.filesDir } returns pasta
        every { mockContext.cacheDir } returns pasta
        every { mockContext.contentResolver.openInputStream(uri) } answers { FileInputStream(zipFile) }
        return mockContext
    }

    @Test
    fun testImportarBackupZip_formatoNormalizado_restauraTudoNumaTransacao() = runTest {
        val dados = DadosBackup(
            crismandos = listOf(Crismando(crismandoId = 7L, nome = "Ana, \"Aninha\" Souza", fotoUrl = "/x.jpg")),
            presencas = listOf(Presenca(7L, "2026-03-15", StatusPresenca.JUSTIFICADO)),
            colaboradores = listOf(Colaborador(colaboradorId = 3L, nome = "Carla")),
            presencasColaboradores = listOf(PresencaColaborador(3L, "2026-03-15", StatusPresenca.PRESENTE)),
            vendedores = listOf(
                Vendedor(7L, TipoVendedor.CRISMANDO),
                Vendedor(-3L, TipoVendedor.COLABORADOR, colaboradorId = 3L)
            ),
            rifas = listOf(Rifa(numero = 1, bloco = 1, vendedorId = -3L, estaPaga = true))
        )
        val arquivos = BackupNormalizado.gerarArquivos(dados, versaoBanco = 14, versaoApp = "1.0", geradoEm = "2026-12-31T10:00")
        val zipFile = zipComArquivos(arquivos, mapOf(BackupNormalizado.entradaFoto(7L) to byteArrayOf(1, 2, 3)))
        val mockUri = mockk<Uri>()
        val mockContext = contextoParaZip(zipFile, mockUri)

        var resultado: Pair<Boolean, String>? = null
        viewModel.importarBackupZip(mockContext, mockUri) { ok, msg -> resultado = ok to msg }
        advanceUntilIdle()

        val restaurado = slot<DadosBackup>()
        verify(exactly = 1) { backupDao.substituirTudo(capture(restaurado)) }
        assertEquals(dados.presencas, restaurado.captured.presencas)
        assertEquals(dados.vendedores.sortedBy { it.vendedorId }, restaurado.captured.vendedores)
        assertEquals(dados.rifas, restaurado.captured.rifas)
        val crismando = restaurado.captured.crismandos.single()
        assertEquals("Ana, \"Aninha\" Souza", crismando.nome)
        assertTrue("foto restaurada no aparelho", crismando.fotoUrl!!.endsWith("crismando_7.jpg"))
        assertEquals(true, resultado?.first)
        // O caminho antigo (apagar e reinserir um a um) não é usado
        verify(exactly = 0) { crismandoDao.deleteAllCrismandos() }
    }

    @Test
    fun testImportarBackupZip_versaoMaisNova_naoAlteraOBanco() = runTest {
        val arquivos = BackupNormalizado.gerarArquivos(DadosBackup(), 14, "9.0", "2030-01-01T00:00")
            .toMutableMap()
        arquivos[BackupNormalizado.MANIFEST] = arquivos.getValue(BackupNormalizado.MANIFEST)
            .replace("\"versaoFormato\": ${BackupNormalizado.VERSAO_FORMATO}", "\"versaoFormato\": 99")
        val zipFile = zipComArquivos(arquivos)
        val mockUri = mockk<Uri>()
        val mockContext = contextoParaZip(zipFile, mockUri)

        var resultado: Pair<Boolean, String>? = null
        viewModel.importarBackupZip(mockContext, mockUri) { ok, msg -> resultado = ok to msg }
        advanceUntilIdle()

        verify(exactly = 0) { backupDao.substituirTudo(any()) }
        verify(exactly = 0) { crismandoDao.deleteAllCrismandos() }
        assertEquals(false, resultado?.first)
        assertTrue(resultado!!.second.contains("versão mais nova"))
    }

    @Test
    fun testImportarBackupZip_backupAutomaticoAntigo_recusaSemAlterarOBanco() = runTest {
        // Zips automáticos antigos: o ID viraria o nome do crismando ("1", "2"...)
        val zipFile = zipComArquivos(
            mapOf("dados.csv" to "ID,Nome,DataNascimento,FotoUrl\n1,Lucas Cavalcanti,2000-01-01,\n2,Mariana Costa,,\n")
        )
        val mockUri = mockk<Uri>()
        val mockContext = contextoParaZip(zipFile, mockUri)

        var resultado: Pair<Boolean, String>? = null
        viewModel.importarBackupZip(mockContext, mockUri) { ok, msg -> resultado = ok to msg }
        advanceUntilIdle()

        assertEquals(false, resultado?.first)
        assertTrue(resultado!!.second.contains("não suportado"))
        verify(exactly = 0) { backupDao.substituirTudo(any()) }
        verify(exactly = 0) { crismandoDao.deleteAllCrismandos() }
        verify(exactly = 0) { presencaDao.deleteAllPresencas() }
        verify(exactly = 0) { crismandoDao.inserir(any()) }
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

        // Estado atual: crismando 1 (outra pessoa) com o bloco 3 devolvido e um colaborador
        every { backupDao.lerTudo() } returns DadosBackup(
            crismandos = listOf(crismandoMock1, crismandoMock2),
            presencas = listOf(Presenca(2L, "2026-09-20", StatusPresenca.FALTA)),
            colaboradores = listOf(Colaborador(colaboradorId = 4L, nome = "Carla")),
            vendedores = listOf(
                Vendedor(1L, TipoVendedor.CRISMANDO),
                Vendedor(-4L, TipoVendedor.COLABORADOR, colaboradorId = 4L)
            ),
            rifas = (1..40).map { Rifa(numero = it, bloco = (it - 1) / 10 + 1, vendedorId = if (it in 21..30) 1L else if (it > 30) -4L else null, estaPaga = it == 5) },
            devolucoesBloco = listOf(DevolucaoBloco(3, 1L, "2026-09-01"), DevolucaoBloco(4, -4L, "2026-09-01"))
        )

        var resultado: Pair<Boolean, String>? = null
        viewModel.importarBackupZip(mockContext, mockUri) { ok, msg -> resultado = ok to msg }
        advanceUntilIdle()

        val restaurado = restauracaoCapturada()
        assertEquals(true, resultado?.first)
        val lucas = restaurado.crismandos.single()
        assertEquals("Lucas Cavalcanti", lucas.nome)
        assertEquals(listOf(Presenca(lucas.crismandoId, "2026-09-20", StatusPresenca.PRESENTE)), restaurado.presencas)
        assertTrue(Vendedor(lucas.crismandoId, TipoVendedor.CRISMANDO) in restaurado.vendedores)
        // Blocos 1 e 2 do backup; o bloco 3 do crismando antigo fica livre e perde a devolução
        assertEquals((1..20).toList(), restaurado.rifas.filter { it.vendedorId == lucas.crismandoId }.map { it.numero })
        assertTrue(restaurado.rifas.filter { it.bloco == 3 }.all { it.vendedorId == null })
        // Sem RifasPagas no backup, os pagamentos atuais ficam
        assertEquals(listOf(5), restaurado.rifas.filter { it.estaPaga }.map { it.numero })
        // Sem vendedores.csv, colaborador, seus blocos e a devolução dele continuam
        assertEquals(listOf(Colaborador(colaboradorId = 4L, nome = "Carla")), restaurado.colaboradores)
        assertTrue(restaurado.rifas.filter { it.bloco == 4 }.all { it.vendedorId == -4L })
        assertEquals(listOf(DevolucaoBloco(4, -4L, "2026-09-01")), restaurado.devolucoesBloco)
    }

    @Test
    fun testImportarBackupZip_legadoComFalhaNaGravacao_reportaErro() = runTest {
        val cabecalho = BackupLegado.COLUNAS_BASE.joinToString(",")
        val zipFile = zipComArquivos(mapOf("dados.csv" to "$cabecalho\nLucas Cavalcanti,,2000-01-01\n"))
        val mockUri = mockk<Uri>()
        val mockContext = contextoParaZip(zipFile, mockUri)
        // A transação falha: o Room desfaz tudo e nada é gravado aos pedaços
        every { backupDao.substituirTudo(any()) } throws RuntimeException("disco cheio")

        var resultado: Pair<Boolean, String>? = null
        viewModel.importarBackupZip(mockContext, mockUri) { ok, msg -> resultado = ok to msg }
        advanceUntilIdle()

        assertEquals(false, resultado?.first)
        verify(exactly = 0) { presencaDao.deleteAllPresencas() }
        verify(exactly = 0) { crismandoDao.inserir(any()) }
    }

    @Test
    fun testResumoDoBackup_formatoNovoMostraDataEContagens_antigoAvisaFormato() = runTest {
        val dados = DadosBackup(crismandos = listOf(crismandoMock1, crismandoMock2), colaboradores = listOf(Colaborador(1L, "Carla")))
        val arquivos = BackupNormalizado.gerarArquivos(dados, 15, "1.0", "2026-12-31T10:05:00")
        val uriNovo = mockk<Uri>()
        val resumoNovo = viewModel.resumoDoBackup(contextoParaZip(zipComArquivos(arquivos), uriNovo), uriNovo)
        assertEquals("Backup gerado em 31/12/2026 às 10:05, com 2 crismandos, 1 colaborador e 0 presenças.", resumoNovo)

        val uriAntigo = mockk<Uri>()
        val resumoAntigo = viewModel.resumoDoBackup(contextoParaZip(zipComArquivos(mapOf("dados.csv" to "Nome\n")), uriAntigo), uriAntigo)
        assertEquals(ResumoBackup.FORMATO_ANTIGO, resumoAntigo)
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

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        val restaurado = restauracaoCapturada()
        val carlos = restaurado.crismandos.single()
        assertEquals("Carlos Teste", carlos.nome)
        assertFalse(carlos.isBatizado)
        assertFalse(carlos.certidaoBatismoEntregue)
        assertEquals("Nenhuma", carlos.paroquiaBatismo)
        assertFalse(carlos.temPrimeiraComunhao)
        assertEquals(StatusPresenca.PRESENTE, restaurado.presencas.single().status)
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

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, backupDao, testDispatcher)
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

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        val ana = restauracaoCapturada().crismandos.single()
        assertEquals("Ana Silva", ana.nome)
        assertTrue(ana.isBatizado)
        assertTrue(ana.certidaoBatismoEntregue)
        assertFalse(ana.temPrimeiraComunhao)
    }

    @Test
    fun testExportarBackupCompletoCSV_semDiasComChamada() = runTest {
        val mockPresencaDao = mockk<PresencaDao>(relaxed = true)
        coEvery { mockPresencaDao.buscarDiasComPresencas() } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarPresencasPorData(any()) } returns flowOf(emptyList())
        coEvery { mockPresencaDao.buscarTodasAsPresencasStatic() } returns emptyList()

        val localViewModel = MainViewModel(crismandoDao, mockPresencaDao, vendedorDao, rifaDao, colaboradorDao, presencaColaboradorDao, backupDao, testDispatcher)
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
    fun testImportarNovoCrismandoCsv_cpfDuplicado_avisaSemVincular() = runTest {
        val linha = "Bruno Lima,,,12345678900" + ",".repeat(18) + "1"
        val (ctx, uri) = contextoComCsv("$cabecalhoCsvNovo\n$linha\n")
        every { crismandoDao.inserir(any()) } throws excecaoCpfDuplicado()
        every { crismandoDao.buscarPorCpf("12345678900") } returns crismandoMock2.copy(cpf = "12345678900")
        var erro: Exception? = null

        viewModel.importarNovoCrismandoCsv(ctx, uri, onError = { erro = it })
        advanceUntilIdle()

        assertEquals("Já existe um crismando com este CPF: Mariana Costa", erro?.message)
        coVerify(exactly = 0) { vendedorDao.inserirVendedor(any()) }
        coVerify(exactly = 0) { rifaDao.vincularVendedorAoBloco(any(), any()) }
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
            Vendedor(vendedorId = 99L, tipo = TipoVendedor.EXTERNO, nomeExterno = "Pedro Rocha", celularExterno = "21987654321")
        )
        coEvery { presencaColaboradorDao.buscarTodasStatic() } returns listOf(
            PresencaColaborador(colaboradorId = 5L, data = "2026-03-22", status = StatusPresenca.JUSTIFICADO),
            PresencaColaborador(colaboradorId = 5L, data = "2026-03-15", status = StatusPresenca.PRESENTE)
        )
        rifasFlow.value = listOf(
            Rifa(numero = 11, bloco = 2, vendedorId = -5L, estaPaga = true),
            Rifa(numero = 12, bloco = 2, vendedorId = -5L, estaPaga = false),
            Rifa(numero = 21, bloco = 3, vendedorId = 99L, estaPaga = false)
        )
        subscribeToFlows()
        advanceUntilIdle()

        val linhas = viewModel.exportarVendedoresCSV().removePrefix("\uFEFF").lines().filter { it.isNotBlank() }

        assertEquals("Tipo,Nome,Celular,Email,BlocosRifa,RifasPagas,Presencas", linhas[0])
        assertEquals(
            "COLABORADOR,Ana Souza,11912345678,ana@email.com,2,11,\"2026-03-15:PRESENTE;2026-03-22:JUSTIFICADO\"",
            linhas[1]
        )
        assertEquals("EXTERNO,Pedro Rocha,21987654321,,3,,", linhas[2])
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
                    "\uFEFFTipo,Nome,Celular,Email,BlocosRifa,RifasPagas,Presencas\n" +
                        "COLABORADOR,Ana Souza,11912345678,ana@email.com,\"3;4\",\"21;45\",\"2026-03-15:PRESENTE;lixo;2026-13-99:FALTA\"\n" +
                        "EXTERNO,Pedro Rocha,(21) 98765-4321,,2,\n" +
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

        // Estado atual: colaborador e externo que devem sair, com pagamento que deve ser zerado
        every { backupDao.lerTudo() } returns DadosBackup(
            colaboradores = listOf(Colaborador(colaboradorId = 1L, nome = "Antigo")),
            presencasColaboradores = listOf(PresencaColaborador(1L, "2026-03-08", StatusPresenca.FALTA)),
            vendedores = listOf(
                Vendedor(-1L, TipoVendedor.COLABORADOR, colaboradorId = 1L),
                Vendedor(77L, TipoVendedor.EXTERNO, nomeExterno = "Externo Antigo")
            ),
            rifas = (1..60).map { Rifa(numero = it, bloco = (it - 1) / 10 + 1, vendedorId = if (it > 50) 77L else null, estaPaga = it == 55) }
        )

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        val restaurado = restauracaoCapturada()
        // Colaboradores e externos substituídos pelos do backup
        val ana = restaurado.colaboradores.single()
        assertEquals(Colaborador(colaboradorId = ana.colaboradorId, nome = "Ana Souza", celular = "11912345678", email = "ana@email.com"), ana)
        // Só a presença válida é restaurada, já com o novo id do colaborador
        assertEquals(listOf(PresencaColaborador(ana.colaboradorId, "2026-03-15", StatusPresenca.PRESENTE)), restaurado.presencasColaboradores)
        val pedro = restaurado.vendedores.single { it.tipo == TipoVendedor.EXTERNO }
        assertEquals("Pedro Rocha", pedro.nomeExterno)
        assertEquals("21987654321", pedro.celularExterno)
        assertTrue(restaurado.vendedores.none { it.vendedorId == 77L })

        // Rifas até o maior bloco (as que já existiam continuam, sem o dono antigo)
        assertEquals((1..60).toList(), restaurado.rifas.map { it.numero })
        assertTrue(restaurado.rifas.filter { it.bloco in 3..4 }.all { it.vendedorId == ana.vendedorId })
        assertTrue(restaurado.rifas.filter { it.bloco == 2 }.all { it.vendedorId == pedro.vendedorId })
        assertTrue(restaurado.rifas.filter { it.bloco == 5 || it.bloco == 6 }.all { it.vendedorId == null })
        // Pagamentos zerados e refeitos a partir do backup (45 é do bloco 5, que não é dela)
        assertEquals(listOf(21), restaurado.rifas.filter { it.estaPaga }.map { it.numero })
    }

    @Test
    fun testImportarBackupZip_semVendedores_mantemColaboradoresAtuais() = runTest {
        val tempDir = Files.createTempDirectory("test_import_sem_vendedores").toFile()
        val zipFile = File(tempDir, "backup.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dados.csv"))
            val conteudo = BackupLegado.COLUNAS_BASE.joinToString(",") + "\nLucas Cavalcanti,,2000-01-01\n"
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

        val colaborador = Colaborador(colaboradorId = 4L, nome = "Carla")
        val externo = Vendedor(77L, TipoVendedor.EXTERNO, nomeExterno = "Pedro")
        every { backupDao.lerTudo() } returns DadosBackup(
            colaboradores = listOf(colaborador),
            presencasColaboradores = listOf(PresencaColaborador(4L, "2026-03-08", StatusPresenca.PRESENTE)),
            vendedores = listOf(Vendedor(-4L, TipoVendedor.COLABORADOR, colaboradorId = 4L), externo),
            rifas = listOf(Rifa(numero = 1, bloco = 1, vendedorId = 77L, estaPaga = true))
        )

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        val restaurado = restauracaoCapturada()
        assertEquals("Lucas Cavalcanti", restaurado.crismandos.single().nome)
        assertEquals(listOf(colaborador), restaurado.colaboradores)
        assertEquals(1, restaurado.presencasColaboradores.size)
        assertTrue(externo in restaurado.vendedores)
        assertEquals(listOf(Rifa(numero = 1, bloco = 1, vendedorId = 77L, estaPaga = true)), restaurado.rifas)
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

    private fun colunaDaLinha(csv: String, nome: String, indice: Int): String? =
        csv.lines().firstOrNull { it.startsWith(nome) }?.split(",")?.getOrNull(indice)

    private fun ultimaColunaDaLinha(csv: String, nome: String): String? =
        csv.lines().firstOrNull { it.startsWith(nome) }?.substringAfterLast(",")
}
