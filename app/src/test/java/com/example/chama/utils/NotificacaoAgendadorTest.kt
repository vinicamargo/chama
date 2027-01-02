package com.example.chama.utils

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.example.chama.utils.agendadores.NotificacaoAgendador
import com.example.chama.workers.AniversarioWorker
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class NotificacaoAgendadorTest {

    private val horarioAlvo = LocalTime.of(8, 0)

    @Test
    fun `deve agendar para o mesmo dia quando agora for antes do horario alvo`() {
        // Simula 06:00 do mesmo dia
        val agora = LocalDateTime.of(2026, 9, 8, 6, 0, 0)
        val delay = NotificacaoAgendador.calcularDelayInicial(agora, horarioAlvo)

        // De 06:00 até 08:00 são exatamente 2 horas
        val duasHorasEmMs = TimeUnit.HOURS.toMillis(2)
        assertEquals(duasHorasEmMs, delay)
    }

    @Test
    fun `deve agendar para o dia seguinte quando agora for depois do horario alvo`() {
        // Simula 10:00 (já passou das 08:00)
        val agora = LocalDateTime.of(2026, 9, 8, 10, 0, 0)
        val delay = NotificacaoAgendador.calcularDelayInicial(agora, horarioAlvo)

        // De 10:00 até as 08:00 do dia seguinte são 22 horas
        val vinteEDuasHorasEmMs = TimeUnit.HOURS.toMillis(22)
        assertEquals(vinteEDuasHorasEmMs, delay)
    }

    @Test
    fun `deve agendar para o dia seguinte quando agora for exatamente o horario alvo`() {
        // Simula exatamente 08:00:00
        val agora = LocalDateTime.of(2026, 9, 8, 8, 0, 0)
        val delay = NotificacaoAgendador.calcularDelayInicial(agora, horarioAlvo)

        // Como já é o horário exato, deve programar para as 08:00 de amanhã (24h)
        val vinteEQuatroHorasEmMs = TimeUnit.HOURS.toMillis(24)
        assertEquals(vinteEQuatroHorasEmMs, delay)
    }

    @Test
    fun `request deve ser periodico de 24h com delay ate o horario alvo`() {
        val agora = LocalDateTime.of(2026, 9, 8, 6, 0, 0)
        val request = NotificacaoAgendador.criarWorkRequest(agora, horarioAlvo)

        assertEquals(TimeUnit.HOURS.toMillis(24), request.workSpec.intervalDuration)
        assertEquals(TimeUnit.HOURS.toMillis(2), request.workSpec.initialDelay)
        assertEquals(AniversarioWorker::class.java.name, request.workSpec.workerClassName)
    }

    @Test
    fun `agendar deve usar trabalho periodico unico com KEEP e cancelar o agendamento antigo`() {
        val context: Context = mockk(relaxed = true)
        val workManager: WorkManager = mockk(relaxed = true)
        mockkObject(WorkManager.Companion)
        try {
            every { WorkManager.getInstance(any()) } returns workManager

            NotificacaoAgendador.agendarProximaExecucao(context)
            NotificacaoAgendador.agendarProximaExecucao(context)

            val requests = mutableListOf<PeriodicWorkRequest>()
            verify(exactly = 2) { workManager.cancelUniqueWork(NotificacaoAgendador.WORK_NAME_ANTIGO) }
            verify(exactly = 2) {
                workManager.enqueueUniquePeriodicWork(
                    NotificacaoAgendador.WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    capture(requests)
                )
            }
            verify(exactly = 0) { workManager.enqueueUniqueWork(any<String>(), any(), any<OneTimeWorkRequest>()) }
            assertNotEquals(NotificacaoAgendador.WORK_NAME_ANTIGO, NotificacaoAgendador.WORK_NAME)
            assertEquals(TimeUnit.HOURS.toMillis(24), requests.first().workSpec.intervalDuration)
        } finally {
            unmockkObject(WorkManager.Companion)
        }
    }
}