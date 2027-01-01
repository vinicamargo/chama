package com.example.chama.data

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.chama.data.entity.CATEGORIAS_INICIAIS
import com.example.chama.data.entity.CONTAS_INICIAIS
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MigracoesTest {

    private fun cursorCom(linhas: List<Pair<Long, String?>>): Cursor {
        val cursor = mockk<Cursor>(relaxed = true)
        var posicao = -1
        every { cursor.moveToNext() } answers { posicao++; posicao < linhas.size }
        every { cursor.getLong(0) } answers { linhas[posicao].first }
        every { cursor.getString(1) } answers { linhas[posicao].second }
        return cursor
    }

    @Test
    fun migracao11Para12_versoes() {
        assertEquals(11, MIGRATION_11_12.startVersion)
        assertEquals(12, MIGRATION_11_12.endVersion)
    }

    @Test
    fun migracao11Para12_recriaVendedoresPreservandoDados() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query(any<String>()) } returns cursorCom(emptyList())

        MIGRATION_11_12.migrate(db)

        verifyOrder {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `colaboradores`") })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `vendedores_novo`") && "ON DELETE CASCADE" in it })
            db.execSQL(match { it.startsWith("INSERT INTO `vendedores_novo`") && "FROM `vendedores`" in it })
            db.execSQL("DROP TABLE `vendedores`")
            db.execSQL("ALTER TABLE `vendedores_novo` RENAME TO `vendedores`")
            db.execSQL(match { it.startsWith("CREATE UNIQUE INDEX IF NOT EXISTS `index_vendedores_colaboradorId`") })
        }
        verify(exactly = 0) { db.execSQL(any(), any()) }
    }

    @Test
    fun migracao11Para12_criaColaboradorParaCadaVendedorColaborador() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query(any<String>()) } returns cursorCom(listOf(123456789L to "Ana Souza", 987L to "  "))

        MIGRATION_11_12.migrate(db)

        verifyOrder {
            db.execSQL("INSERT INTO `colaboradores` (`nome`) VALUES (?)", match<Array<Any?>> { it.contentEquals(arrayOf("Ana Souza")) })
            db.execSQL(match { it.startsWith("UPDATE `vendedores` SET `colaboradorId` = last_insert_rowid()") }, match<Array<Any?>> { it.contentEquals(arrayOf(123456789L)) })
            // Nome em branco vira "Colaborador"
            db.execSQL("INSERT INTO `colaboradores` (`nome`) VALUES (?)", match<Array<Any?>> { it.contentEquals(arrayOf("Colaborador")) })
            db.execSQL(match { it.startsWith("UPDATE `vendedores`") }, match<Array<Any?>> { it.contentEquals(arrayOf(987L)) })
        }
    }

    @Test
    fun migracao12Para13_criaTabelaDePresencasDosColaboradores() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_12_13.migrate(db)

        assertEquals(12, MIGRATION_12_13.startVersion)
        assertEquals(13, MIGRATION_12_13.endVersion)
        verify(exactly = 1) {
            db.execSQL(match {
                it.startsWith("CREATE TABLE IF NOT EXISTS `presencas_colaboradores`") &&
                    "PRIMARY KEY(`colaboradorId`, `data`)" in it && "ON DELETE CASCADE" in it
            })
        }
    }

    @Test
    fun migracao13Para14_adicionaCelularAoVendedorExterno() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_13_14.migrate(db)

        assertEquals(13, MIGRATION_13_14.startVersion)
        assertEquals(14, MIGRATION_13_14.endVersion)
        verify(exactly = 1) { db.execSQL("ALTER TABLE `vendedores` ADD COLUMN `celularExterno` TEXT") }
    }

    @Test
    fun migracao14Para15_criaTabelaDeDevolucoesDosBlocos() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_14_15.migrate(db)

        assertEquals(14, MIGRATION_14_15.startVersion)
        assertEquals(15, MIGRATION_14_15.endVersion)
        verify(exactly = 1) {
            db.execSQL(match {
                it.startsWith("CREATE TABLE IF NOT EXISTS `devolucoes_bloco`") && "PRIMARY KEY(`bloco`)" in it
            })
        }
    }

    @Test
    fun migracao15Para16_criaTabelasDoFinanceiroComContasECategoriasIniciais() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_15_16.migrate(db)

        assertEquals(15, MIGRATION_15_16.startVersion)
        assertEquals(16, MIGRATION_15_16.endVersion)
        verifyOrder {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `contas_financeiras`") })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `caixas`") })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `categorias_financeiras`") && "ON DELETE SET NULL" in it })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `movimentacoes`") && "ON DELETE RESTRICT" in it })
        }
        verify(exactly = CONTAS_INICIAIS.size) { db.execSQL(match { it.startsWith("INSERT INTO `contas_financeiras`") }, any()) }
        verify(exactly = CATEGORIAS_INICIAIS.size) { db.execSQL(match { it.startsWith("INSERT INTO `categorias_financeiras`") }, any()) }
        verify {
            db.execSQL(
                match { it.startsWith("INSERT INTO `categorias_financeiras`") },
                match<Array<Any?>> { it.contentEquals(arrayOf("Venda doces", "ENTRADA")) }
            )
        }
    }

    @Test
    fun migracoes_cobremDa11AteAVersaoAtualSemBuracos() {
        // Esquecer uma migração não apaga mais o banco (o Room lança erro): este teste pega antes
        val caminho = MIGRACOES.sortedBy { it.startVersion }.map { it.startVersion to it.endVersion }
        assertEquals((11 until VERSAO_BANCO).map { it to it + 1 }, caminho)
    }

    @Test
    fun recriacaoDestrutiva_soNasVersoesAnterioresAs11() {
        assertEquals((1..10).toList(), VERSOES_SEM_MIGRACAO.toList())
        // O Room recusa versão destrutiva que também seja início ou fim de uma migração
        val versoesComMigracao = MIGRACOES.flatMap { listOf(it.startVersion, it.endVersion) }.toSet()
        assertTrue(VERSOES_SEM_MIGRACAO.none { it in versoesComMigracao })
    }
}
