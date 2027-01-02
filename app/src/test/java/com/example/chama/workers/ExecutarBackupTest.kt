package com.example.chama.workers

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class ExecutarBackupTest {

    private val eventos = mutableListOf<String>()

    private fun executar(backup: suspend () -> Unit) = runBlocking {
        executarBackup(
            backup = backup,
            aoConcluir = { eventos += "concluiu" },
            aoFalhar = { eventos += "falhou: ${it.message}" }
        )
    }

    @Test
    fun backupCerto_soConclui() {
        executar { eventos += "backup" }

        assertEquals(listOf("backup", "concluiu"), eventos)
    }

    @Test
    fun backupComErro_avisaAFalhaENaoConclui() {
        executar { throw IOException("sem espaço") }

        assertEquals(listOf("falhou: sem espaço"), eventos)
    }

    @Test
    fun backupCancelado_naoAvisaFalha() {
        assertThrows(CancellationException::class.java) {
            executar { throw CancellationException("reagendado") }
        }

        assertEquals(emptyList<String>(), eventos)
    }
}
