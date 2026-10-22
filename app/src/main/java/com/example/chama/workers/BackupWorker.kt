package com.example.chama.workers

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.chama.data.AppDatabase
import com.example.chama.utils.BackupAgendador
import com.example.chama.utils.ZipBackupUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Date
import java.util.Locale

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
            runCatching {
                realizarBackupPublico(context)
            }
        }

        BackupAgendador.agendarProximaExecucao(context)
        Result.success()
    }

    private suspend fun realizarBackupPublico(context: Context) {
        val database = AppDatabase.getDatabase(context)
        val crismandoDao = database.crismandoDao()
        val presencaDao = database.presencaDao()

        val crismandos = crismandoDao.getAllCrismandosStatic()
        val presencas = presencaDao.buscarTodasAsPresencasStatic()

        val csvBuilder = StringBuilder()
        csvBuilder.append("ID,Nome,DataNascimento,FotoUrl\n")
        crismandos.forEach { c ->
            csvBuilder.append("${c.crismandoId},\"${c.nome}\",${c.dataNascimento ?: ""},\"${c.fotoUrl ?: ""}\"\n")
        }

        val crismandosFotos = crismandos.map {
            Triple(it.crismandoId.toString(), it.nome, it.fotoUrl)
        }

        val zipTemp = ZipBackupUtils.criarZipBackup(
            context = context,
            conteudoCsv = csvBuilder.toString(),
            crismandosComFoto = crismandosFotos
        )

        val dataStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val nomeArquivo = "backup_chama_$dataStr.zip"

        salvarEmDownloadsPublicos(context, zipTemp, nomeArquivo)

        zipTemp.delete()
    }

    private fun salvarEmDownloadsPublicos(context: Context, arquivoOrigem: File, nomeArquivo: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, nomeArquivo)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/CHAMA_Backups"
                )
            }

            val uri: Uri? = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                contentValues
            )

            uri?.let { destinoUri ->
                context.contentResolver.openOutputStream(destinoUri)?.use { output ->
                    arquivoOrigem.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
            }
        } else {
            // Android 9 ou inferior
            val pastaDestino = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "CHAMA_Backups"
            ).apply { mkdirs() }

            val arquivoFinal = File(pastaDestino, nomeArquivo)
            arquivoOrigem.inputStream().use { input ->
                FileOutputStream(arquivoFinal).use { output ->
                    input.copyTo(output)
                }
            }
        }
    }
}