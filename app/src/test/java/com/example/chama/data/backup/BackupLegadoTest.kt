package com.example.chama.data.backup

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupLegadoTest {

    @Test
    fun validarCabecalho_aceitaPlanilhaCompletaComBomDatasERifasPagas() {
        val cabecalho = listOf("\uFEFFNome") + BackupLegado.COLUNAS_BASE.drop(1) + listOf("20/09/26", "27/09/26", "RifasPagas")

        BackupLegado.validarCabecalho(cabecalho)
    }

    @Test
    fun validarCabecalho_aceitaSoAsColunasBase() {
        BackupLegado.validarCabecalho(BackupLegado.COLUNAS_BASE.map { " $it " })
    }

    @Test
    fun validarCabecalho_recusaBackupAutomaticoAntigoComIdNoLugarDoNome() {
        val erro = assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupLegado.validarCabecalho(listOf("ID", "Nome", "DataNascimento", "FotoUrl"))
        }
        assertTrue(erro.message!!.contains("não suportado"))
    }

    @Test
    fun validarCabecalho_recusaPlanilhaIncompletaOuForaDeOrdem() {
        assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupLegado.validarCabecalho(listOf("Nome", "FotoUrl", "DataNascimento"))
        }
        val trocada = BackupLegado.COLUNAS_BASE.toMutableList().apply { add(0, removeAt(3)) }
        assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupLegado.validarCabecalho(trocada)
        }
    }
}
