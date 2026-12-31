package com.example.chama.utils.agendadores

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.chama.workers.AniversarioWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificacaoAgendador {

    const val WORK_NAME = "verificar_aniversarios_periodico"

    /** Nome do trabalho único (OneTime) das versões antigas, que se reagendava sozinho. */
    const val WORK_NAME_ANTIGO = "verificar_aniversarios_diarios"

    const val INTERVALO_HORAS = 24L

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

    fun criarWorkRequest(
        agora: LocalDateTime = LocalDateTime.now(),
        horarioAlvo: LocalTime = LocalTime.of(8, 0)
    ): PeriodicWorkRequest {
        val delayMs = calcularDelayInicial(agora, horarioAlvo)

        return PeriodicWorkRequestBuilder<AniversarioWorker>(INTERVALO_HORAS, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * Agenda a verificação diária de aniversários como trabalho periódico de 24h.
     *
     * Usa KEEP: ao abrir o app, se o trabalho já existe, nada muda (não duplica nem
     * empurra o horário). O WorkManager reexecuta sozinho a cada 24h, sem depender
     * do worker se reagendar nem de o app ser aberto.
     */
    fun agendarProximaExecucao(context: Context, horarioAlvo: LocalTime = LocalTime.of(8, 0)) {
        val workManager = WorkManager.getInstance(context)

        // Quem atualizou do agendamento antigo (OneTime) não deve ficar com os dois
        workManager.cancelUniqueWork(WORK_NAME_ANTIGO)

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            criarWorkRequest(horarioAlvo = horarioAlvo)
        )
    }
}
