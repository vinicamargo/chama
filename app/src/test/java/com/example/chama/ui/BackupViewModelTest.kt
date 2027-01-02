package com.example.chama.ui

import android.content.Context
import android.net.Uri
import com.example.chama.data.backup.BackupLegado
import com.example.chama.data.backup.BackupNormalizado
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.backup.ResumoBackup
import com.example.chama.data.dao.BackupDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.TipoVendedor
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val backupDao: BackupDao = mockk(relaxed = true)
    private lateinit var viewModel: BackupViewModel

    private val crismandoMock1 = Crismando(crismandoId = 1L, nome = "Lucas Cavalcanti")
    private val crismandoMock2 = Crismando(crismandoId = 2L, nome = "Mariana Costa")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { backupDao.lerTudo() } returns DadosBackup(crismandos = listOf(crismandoMock1, crismandoMock2))
        viewModel = BackupViewModel(backupDao, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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
        return restaurado.captured
    }

    @Test
    fun testExportarBackupCompletoZip() = runTest {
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

        verify(exactly = 0) { backupDao.substituirTudo(any()) }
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

        verify(exactly = 0) { backupDao.substituirTudo(any()) }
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

        verify(exactly = 0) { backupDao.substituirTudo(any()) }
    }

    @Test
    fun testImportarBackupZip_comExcecao_trataErro() = runTest {
        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>()
        every { mockContext.contentResolver.openInputStream(mockUri) } throws RuntimeException("Erro ao abrir stream")

        viewModel.importarBackupZip(mockContext, mockUri)
        advanceUntilIdle()

        verify(exactly = 0) { backupDao.substituirTudo(any()) }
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
}
