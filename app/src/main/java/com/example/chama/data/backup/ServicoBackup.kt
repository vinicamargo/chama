package com.example.chama.data.backup

import android.content.Context
import com.example.chama.BuildConfig
import com.example.chama.data.VERSAO_BANCO
import com.example.chama.data.dao.BackupDao
import com.example.chama.utils.ZipBackupUtils
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Gera o zip do backup normalizado. Usado pelo botão de exportar e pelo backup automático. */
object ServicoBackup {

    private val FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    /**
     * Nome do arquivo: `chama_bkp_v<formato>_<aaaammdd>_<hhmm>.zip`, com `_auto` antes da extensão
     * no backup automático (ex: `chama_bkp_v1_20261231_1015.zip`). A versão é a do formato do backup.
     */
    fun nomeArquivo(agora: LocalDateTime = LocalDateTime.now(), automatico: Boolean = false): String {
        val sufixo = if (automatico) "_auto" else ""
        return "chama_bkp_v${BackupNormalizado.VERSAO_FORMATO}_${agora.format(FORMATO_DATA_HORA)}$sufixo.zip"
    }

    suspend fun gerarZip(
        context: Context,
        backupDao: BackupDao,
        nomeArquivo: String = nomeArquivo()
    ): File {
        val dados = backupDao.lerTudo()
        val textos = BackupNormalizado.gerarArquivos(
            dados = dados,
            versaoBanco = VERSAO_BANCO,
            versaoApp = BuildConfig.VERSION_NAME,
            geradoEm = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString()
        )
        val fotos = dados.crismandos
            .filter { !it.fotoUrl.isNullOrBlank() }
            .associate { BackupNormalizado.entradaFoto(it.crismandoId) to it.fotoUrl!! }

        return ZipBackupUtils.criarZip(context, textos, fotos, nomeArquivo)
    }
}
