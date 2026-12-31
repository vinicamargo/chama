package com.example.chama.utils

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ZipBackupUtilsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockContext: Context
    private lateinit var cacheDir: File
    private lateinit var filesDir: File
    private lateinit var mockContentResolver: ContentResolver

    @Before
    fun setUp() {
        cacheDir = tempFolder.newFolder("cache")
        filesDir = tempFolder.newFolder("files")

        mockContext = mockk(relaxed = true)
        mockContentResolver = mockk(relaxed = true)

        every { mockContext.cacheDir } returns cacheDir
        every { mockContext.filesDir } returns filesDir
        every { mockContext.contentResolver } returns mockContentResolver
    }

    private fun entradas(zip: File): List<String> {
        val nomes = mutableListOf<String>()
        ZipInputStream(FileInputStream(zip)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                nomes.add(entry.name)
                entry = zis.nextEntry
            }
        }
        return nomes
    }

    private fun uriPara(zip: File): Uri {
        val uri = mockk<Uri>()
        every { mockContentResolver.openInputStream(uri) } answers { FileInputStream(zip) }
        return uri
    }

    @Test
    fun `criarZip grava textos na raiz e fotos locais`() = runBlocking {
        val foto = tempFolder.newFile("foto.jpg").apply { writeText("pixels") }

        val zip = ZipBackupUtils.criarZip(
            mockContext,
            textos = mapOf("manifest.json" to "{}", "crismandos.csv" to "crismandoId,nome\n1,Ana"),
            fotos = mapOf("fotos/crismando_1.jpg" to foto.absolutePath)
        )

        assertTrue(zip.exists())
        assertEquals(listOf("manifest.json", "crismandos.csv", "fotos/crismando_1.jpg"), entradas(zip))
    }

    @Test
    fun `criarZip ignora fotos em branco, inexistentes ou inacessiveis`() = runBlocking {
        val zip = ZipBackupUtils.criarZip(
            mockContext,
            textos = mapOf("a.csv" to "x"),
            fotos = mapOf(
                "fotos/crismando_1.jpg" to "",
                "fotos/crismando_2.jpg" to "   ",
                "fotos/crismando_3.jpg" to "/caminho/inexistente.jpg",
                "fotos/crismando_4.jpg" to "http://127.0.0.1:65535/foto.jpg"
            )
        )

        assertEquals(listOf("a.csv"), entradas(zip))
    }

    @Test
    fun `criarZip inclui fotos vindas de content Uri`() = runBlocking {
        mockkStatic(Uri::class)
        try {
            val contentUri = "content://media/external/images/media/99"
            val mockUri = mockk<Uri>()
            every { Uri.parse(contentUri) } returns mockUri
            every { mockContentResolver.openInputStream(mockUri) } answers { ByteArrayInputStream("img".toByteArray()) }

            val zip = ZipBackupUtils.criarZip(mockContext, mapOf("a.csv" to "x"), mapOf("fotos/crismando_9.jpg" to contentUri))

            assertTrue(entradas(zip).contains("fotos/crismando_9.jpg"))
        } finally {
            unmockkStatic(Uri::class)
        }
    }

    @Test
    fun `criarZip sobrescreve zip antigo com o mesmo nome`() = runBlocking {
        File(cacheDir, "backup_teste.zip").writeText("lixo")

        val zip = ZipBackupUtils.criarZip(mockContext, mapOf("a.csv" to "x"), nomeArquivo = "backup_teste.zip")

        assertEquals(listOf("a.csv"), entradas(zip))
    }

    @Test
    fun `lerZip devolve textos da raiz e extrai fotos`() = runBlocking {
        val foto = tempFolder.newFile("avatar.jpg").apply { writeText("pixels_da_imagem") }
        val zip = ZipBackupUtils.criarZip(
            mockContext,
            textos = mapOf("manifest.json" to "{\"a\":1}", "crismandos.csv" to "crismandoId,nome\n1,Ana Júlia"),
            fotos = mapOf("fotos/crismando_1.jpg" to foto.absolutePath)
        )

        val conteudo = ZipBackupUtils.lerZip(mockContext, uriPara(zip))

        assertEquals("crismandoId,nome\n1,Ana Júlia", conteudo.textos["crismandos.csv"])
        assertEquals("{\"a\":1}", conteudo.textos["manifest.json"])
        val restaurada = File(conteudo.fotos.getValue("fotos/crismando_1.jpg"))
        assertEquals(File(filesDir, ZipBackupUtils.PASTA_FOTOS_APP), restaurada.parentFile)
        assertEquals("pixels_da_imagem", restaurada.readText())
    }

    @Test
    fun `lerZip ignora diretorios, subpastas e arquivos que nao sao csv ou json`() {
        val zip = tempFolder.newFile("misto.zip")
        ZipOutputStream(zip.outputStream()).use { zos ->
            listOf("fotos/", "dados.csv", "relatorio.pdf", "outra/coisa.csv", "fotos/perfil_k1.jpg").forEach { nome ->
                zos.putNextEntry(ZipEntry(nome))
                if (!nome.endsWith("/")) zos.write("conteudo".toByteArray())
                zos.closeEntry()
            }
        }

        val conteudo = ZipBackupUtils.lerZip(mockContext, uriPara(zip))

        assertEquals(setOf("dados.csv"), conteudo.textos.keys)
        assertEquals(setOf("fotos/perfil_k1.jpg"), conteudo.fotos.keys)
    }

    @Test(expected = IllegalStateException::class)
    fun `lerZip lanca excecao quando nao consegue abrir o arquivo`() {
        val mockUri = mockk<Uri>()
        every { mockContentResolver.openInputStream(mockUri) } returns null

        ZipBackupUtils.lerZip(mockContext, mockUri)
    }
}
