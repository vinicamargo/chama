package com.example.chama.workers

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.chama.data.AppDatabase
import com.example.chama.utils.BackupAgendador
import com.example.chama.data.backup.ServicoBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class BackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val agora = LocalDateTime.now()

        val ehDomingo = agora.dayOfWeek == DayOfWeek.SUNDAY
        val horaInicio = LocalTime.of(8, 0)
        val horaFim = LocalTime.of(11, 0)
        val horaAtual = agora.toLocalTime()

        if (ehDomingo && !horaAtual.isBefore(horaInicio) && !horaAtual.isAfter(horaFim)) {
            executarBackup(
                backup = { realizarBackupPublico(context) },
                aoConcluir = { AvisoBackup.remover(context) },
                aoFalhar = {
                    Log.e("BackupWorker", "Backup automático falhou", it)
                    AvisoBackup.mostrarFalha(context)
                }
            )
        }

        BackupAgendador.agendarProximaExecucao(context)
        Result.success()
    }

    /** Mesmo backup completo do botão de exportar, salvo em Downloads/CHAMA_Backups. */
    private suspend fun realizarBackupPublico(context: Context) {
        val nomeArquivo = ServicoBackup.nomeArquivo(automatico = true)

        val zipTemp = ServicoBackup.gerarZip(
            context = context,
            backupDao = AppDatabase.getDatabase(context).backupDao(),
            nomeArquivo = nomeArquivo
        )

        try {
            salvarEmDownloadsPublicos(context, zipTemp, nomeArquivo)
        } finally {
            zipTemp.delete()
        }
    }

    // minSdk 29: MediaStore (scoped storage) cobre todas as versões suportadas
    private fun salvarEmDownloadsPublicos(context: Context, arquivoOrigem: File, nomeArquivo: String) {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, nomeArquivo)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/CHAMA_Backups"
            )
        }

        val destinoUri = context.contentResolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: throw IOException("O Android não criou o arquivo em Downloads")

        try {
            val destino = context.contentResolver.openOutputStream(destinoUri)
                ?: throw IOException("O Android não abriu o arquivo em Downloads")
            destino.use { output ->
                arquivoOrigem.inputStream().use { input ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            // Sem isto, um zip incompleto ficaria na pasta parecendo um backup bom
            context.contentResolver.delete(destinoUri, null, null)
            throw e
        }
    }
}
