package com.example.chama.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ServicoBackupTest {

    private val momento = LocalDateTime.of(2026, 12, 31, 9, 5, 42)

    @Test
    fun nomeArquivo_manual_temVersaoDoFormatoDataEHora() {
        assertEquals("chama_bkp_v1_20261231_0905.zip", ServicoBackup.nomeArquivo(momento))
    }

    @Test
    fun nomeArquivo_automatico_terminaComAuto() {
        assertEquals("chama_bkp_v1_20261231_0905_auto.zip", ServicoBackup.nomeArquivo(momento, automatico = true))
    }
}
