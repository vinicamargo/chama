package com.example.chama.utils

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.chama.workers.BackupWorker
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

object BackupAgendador {

    const val WORK_NAME = "backup_chamada_domingo"

    fun calcularProximoDelay(agora: LocalDateTime = LocalDateTime.now()): Long {
        val ehDomingo = agora.dayOfWeek == DayOfWeek.SUNDAY
        val horaAtual = agora.toLocalTime()
        val horaInicio = LocalTime.of(8, 0)
        val horaLimiteParaMais15Min = LocalTime.of(10, 45)

        if (ehDomingo && !horaAtual.isBefore(horaInicio) && !horaAtual.isAfter(horaLimiteParaMais15Min)) {
            return TimeUnit.MINUTES.toMillis(15)
        }

        val proximoDomingo = if (ehDomingo && horaAtual.isBefore(horaInicio)) {
            agora.toLocalDate()
        } else {
            agora.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.SUNDAY))
        }

        val dataHoraAlvo = proximoDomingo.atTime(horaInicio)
        return Duration.between(agora, dataHoraAlvo).toMillis()
    }

    fun agendarProximaExecucao(context: Context) {
        val delayMs = calcularProximoDelay()

        val workRequest = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
}