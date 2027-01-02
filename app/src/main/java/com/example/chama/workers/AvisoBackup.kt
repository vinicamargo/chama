package com.example.chama.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.chama.MainActivity
import com.example.chama.R
import kotlinx.coroutines.CancellationException

/**
 * Roda o [backup] e informa o resultado. Cancelamento não é falha: acontece quando o app é aberto
 * durante o backup, porque o trabalho é reagendado.
 */
internal suspend fun executarBackup(
    backup: suspend () -> Unit,
    aoConcluir: () -> Unit,
    aoFalhar: (Exception) -> Unit
) {
    try {
        backup()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        aoFalhar(e)
        return
    }
    aoConcluir()
}

/** Notificação de falha do backup automático; some quando um backup seguinte dá certo. */
internal object AvisoBackup {

    private const val CANAL = "backup_channel"
    private const val ID = 1002

    fun mostrarFalha(context: Context) {
        val gerenciador = gerenciador(context)
        gerenciador.createNotificationChannel(
            NotificationChannel(CANAL, "Backup automático", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Avisa quando o backup automático de domingo falha"
            }
        )

        val abrirApp = PendingIntent.getActivity(
            context,
            ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val texto = "O backup automático não foi salvo. Abra o app e exporte um backup em Configurações."
        gerenciador.notify(
            ID,
            NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notification_backup)
                .setColor(0xFF5B0000.toInt())
                .setContentTitle("Falha no backup")
                .setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(abrirApp)
                .setAutoCancel(true)
                // O backup tenta de novo a cada 15 minutos: só a primeira falha faz barulho
                .setOnlyAlertOnce(true)
                .build()
        )
    }

    fun remover(context: Context) = gerenciador(context).cancel(ID)

    private fun gerenciador(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
