package com.example.chama.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ZipBackupUtils {

    const val PASTA_FOTOS_APP = "fotos_crismandos"

    /** Limite por arquivo de texto lido do zip (proteção contra zip bomb). */
    private const val LIMITE_TEXTO_BYTES = 50L * 1024 * 1024

    /** Conteúdo lido de um zip de backup. */
    data class ConteudoZip(
        /** Arquivos de texto da raiz (.csv / .json), pelo nome. */
        val textos: Map<String, String>,
        /** Entrada do zip (ex: fotos/crismando_3.jpg) → caminho do arquivo salvo no aparelho. */
        val fotos: Map<String, String>
    )

    /**
     * Cria o zip no cacheDir com os arquivos de texto na raiz e as fotos.
     * [fotos]: entrada no zip → referência da foto (arquivo local, content:// ou http).
     * Fotos que não puderem ser lidas são ignoradas.
     */
    suspend fun criarZip(
        context: Context,
        textos: Map<String, String>,
        fotos: Map<String, String> = emptyMap(),
        nomeArquivo: String = "backup_chama_${DateProvider.dataDeHoje}.zip"
    ): File = withContext(Dispatchers.IO) {
        val zipFile = File(context.cacheDir, nomeArquivo)
        if (zipFile.exists()) zipFile.delete()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            for ((nome, conteudo) in textos) {
                zos.putNextEntry(ZipEntry(nome))
                zos.write(conteudo.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            for ((entrada, referencia) in fotos) {
                if (referencia.isBlank()) continue
                abrirStreamFoto(context, referencia)?.use { input ->
                    zos.putNextEntry(ZipEntry(entrada))
                    input.copyTo(zos)
                    zos.closeEntry()
                }
            }
        }
        zipFile
    }

    /**
     * Lê o zip: textos da raiz ficam em memória e as fotos (pasta fotos/) são gravadas
     * em filesDir/[PASTA_FOTOS_APP], com proteção contra Zip Slip.
     */
    fun lerZip(context: Context, uriZip: Uri): ConteudoZip {
        val pastaFotos = File(context.filesDir, PASTA_FOTOS_APP).apply { mkdirs() }
        val textos = mutableMapOf<String, String>()
        val fotos = mutableMapOf<String, String>()

        val input = context.contentResolver.openInputStream(uriZip)
            ?: throw IllegalStateException("Não foi possível abrir o arquivo de backup")

        input.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val nome = entry.name
                    when {
                        entry.isDirectory -> Unit
                        nome.startsWith("fotos/") -> {
                            val nomeArquivo = File(nome).name
                            if (nomeArquivo.isNotBlank()) {
                                val destino = File(pastaFotos, nomeArquivo)
                                if (!destino.canonicalPath.startsWith(pastaFotos.canonicalPath + File.separator)) {
                                    throw SecurityException("Entrada ZIP inválida: $nome")
                                }
                                FileOutputStream(destino).use { fos -> zis.copyTo(fos) }
                                fotos[nome] = destino.absolutePath
                            }
                        }
                        !nome.contains('/') && (nome.endsWith(".csv") || nome.endsWith(".json")) -> {
                            textos[nome] = lerTextoLimitado(zis, nome)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return ConteudoZip(textos, fotos)
    }

    /**
     * Lê só o texto de um arquivo da raiz do zip (ex: manifest.json), sem extrair fotos.
     * Usado para mostrar o resumo do backup antes de confirmar a importação. Null se não existir.
     */
    fun lerTextoDoZip(context: Context, uriZip: Uri, nomeArquivo: String): String? {
        val input = context.contentResolver.openInputStream(uriZip) ?: return null
        input.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == nomeArquivo) return lerTextoLimitado(zis, nomeArquivo)
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return null
    }

    private fun lerTextoLimitado(input: InputStream, nome: String): String {
        val saida = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val lidos = input.read(buffer)
            if (lidos < 0) break
            total += lidos
            if (total > LIMITE_TEXTO_BYTES) throw SecurityException("Arquivo grande demais no backup: $nome")
            saida.write(buffer, 0, lidos)
        }
        return saida.toString(Charsets.UTF_8.name())
    }

    private fun abrirStreamFoto(context: Context, origem: String): InputStream? {
        return runCatching {
            when {
                origem.startsWith("http://") || origem.startsWith("https://") -> {
                    val conn = (URL(origem).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                    }
                    if (conn.responseCode == HttpURLConnection.HTTP_OK) conn.inputStream else null
                }
                origem.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(origem))
                }
                else -> {
                    val file = File(origem)
                    if (file.exists() && file.isFile) FileInputStream(file) else null
                }
            }
        }.getOrNull()
    }
}
