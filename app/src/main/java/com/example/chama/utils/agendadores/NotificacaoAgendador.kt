package com.example.chama.utils.agendadores

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.chama.workers.AniversarioWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificacaoAgendador {

    const val WORK_NAME = "verificar_aniversarios_diarios"

    fun calcularDelayInicial(
        agora: LocalDateTime = LocalDateTime.now(),
        horarioAlvo: LocalTime = LocalTime.of(8, 0)
    ): Long {
        var proximaExecucao = agora.toLocalDate().atTime(horarioAlvo)

        if (agora.isAfter(proximaExecucao) || agora.isEqual(proximaExecucao)) {
            proximaExecucao = proximaExecucao.plusDays(1)
        }

        return Duration.between(agora, proximaExecucao).toMillis()
    }

    fun agendarProximaExecucao(context: Context, horarioAlvo: LocalTime = LocalTime.of(8, 0)) {
        val delayMs = calcularDelayInicial(horarioAlvo = horarioAlvo)

        val workRequest = OneTimeWorkRequestBuilder<AniversarioWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.KEEP,
            workRequest
        )
    }
}