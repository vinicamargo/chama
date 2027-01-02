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
            db.execSQL("INSERT INTO `colaboradores` (`nome`) VALUES (?)", match<Array<Any?>> { it.contentEquals(arrayOf<Any?>("Ana Souza")) })
            db.execSQL(match { it.startsWith("UPDATE `vendedores` SET `colaboradorId` = last_insert_rowid()") }, match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(123456789L)) })
            // Nome em branco vira "Colaborador"
            db.execSQL("INSERT INTO `colaboradores` (`nome`) VALUES (?)", match<Array<Any?>> { it.contentEquals(arrayOf<Any?>("Colaborador")) })
            db.execSQL(match { it.startsWith("UPDATE `vendedores`") }, match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(987L)) })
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
                match<Array<Any?>> { it.contentEquals(arrayOf<Any?>("Venda doces", "ENTRADA")) }
            )
        }
    }

    /** Cursor com linhas de valores por coluna (Long, String, Int ou nulo). */
    private fun cursorDeLinhas(vararg linhas: List<Any?>): Cursor {
        val cursor = mockk<Cursor>(relaxed = true)
        var posicao = -1
        every { cursor.moveToNext() } answers { posicao++; posicao < linhas.size }
        every { cursor.isNull(any()) } answers { linhas[posicao][firstArg<Int>()] == null }
        every { cursor.getLong(any()) } answers { (linhas[posicao][firstArg<Int>()] as Number).toLong() }
        every { cursor.getInt(any()) } answers { (linhas[posicao][firstArg<Int>()] as Number).toInt() }
        every { cursor.getString(any()) } answers { linhas[posicao][firstArg<Int>()] as String? }
        return cursor
    }

    @Test
    fun migracao16Para17_recriaCategoriasPorCaixaEAjustaOsLancamentos() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query(match<String> { "FROM `categorias_financeiras`" in it }) } returns cursorDeLinhas(
            listOf(1L, "Venda doces", null, null, 1),
            listOf(2L, "Ônibus", "SAIDA", 7L, 0)
        )
        // "Venda doces" usada em dois caixas: o segundo ganha id novo (3)
        every { db.query(match<String> { "FROM `movimentacoes`" in it }) } returns cursorDeLinhas(
            listOf(10L, 1L, "ENTRADA", 5L),
            listOf(11L, 1L, "ENTRADA", 6L)
        )

        MIGRATION_16_17.migrate(db)

        assertEquals(16, MIGRATION_16_17.startVersion)
        assertEquals(17, MIGRATION_16_17.endVersion)
        verifyOrder {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `categorias_financeiras_novo`") && "ON DELETE CASCADE" in it })
            db.execSQL(match { it.startsWith("INSERT INTO `categorias_financeiras_novo`") },
                match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(1L, "Venda doces", "ENTRADA", 5L, 1)) })
            db.execSQL(match { it.startsWith("INSERT INTO `categorias_financeiras_novo`") },
                match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(3L, "Venda doces", "ENTRADA", 6L, 1)) })
            db.execSQL(match { it.startsWith("INSERT INTO `categorias_financeiras_novo`") },
                match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(2L, "Ônibus", "SAIDA", 7L, 0)) })
            db.execSQL("DROP TABLE `categorias_financeiras`")
            db.execSQL("ALTER TABLE `categorias_financeiras_novo` RENAME TO `categorias_financeiras`")
            db.execSQL(match { it.startsWith("CREATE INDEX IF NOT EXISTS `index_categorias_financeiras_caixaId`") })
            db.execSQL(match { it.startsWith("UPDATE `movimentacoes`") }, match<Array<Any?>> { it.contentEquals(arrayOf<Any?>(3L, 11L)) })
        }
        verify(exactly = 1) { db.execSQL(match { it.startsWith("UPDATE `movimentacoes`") }, any()) }
    }

    @Test
    fun migracao17Para18_criaEventosERecriaMovimentacoesSemPerderLancamentos() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_17_18.migrate(db)

        assertEquals(17, MIGRATION_17_18.startVersion)
        assertEquals(18, MIGRATION_17_18.endVersion)
        verifyOrder {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `eventos`") && "ON DELETE SET NULL" in it })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `externos`") })
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `inscricoes`") && "ON DELETE CASCADE" in it })
            db.execSQL("ALTER TABLE `crismandos` ADD COLUMN `rg` TEXT")
            db.execSQL("ALTER TABLE `colaboradores` ADD COLUMN `contatoEmergenciaCelular` TEXT")
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `movimentacoes_novo`") && "`inscricaoId` INTEGER" in it })
            db.execSQL(match { it.startsWith("INSERT INTO `movimentacoes_novo`") && "FROM `movimentacoes`" in it })
            db.execSQL("DROP TABLE `movimentacoes`")
            db.execSQL("ALTER TABLE `movimentacoes_novo` RENAME TO `movimentacoes`")
            db.execSQL(match { it.startsWith("CREATE INDEX IF NOT EXISTS `index_movimentacoes_inscricaoId`") })
        }
        // Só movimentacoes é recriada: as outras tabelas existentes apenas ganham colunas
        verify(exactly = 1) { db.execSQL(match { it.startsWith("DROP TABLE") }) }
        verify(exactly = 8) { db.execSQL(match { it.startsWith("ALTER TABLE") && "ADD COLUMN" in it }) }
    }

    @Test
    fun migracao18Para19_adicionaPresencaNasInscricoes() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        MIGRATION_18_19.migrate(db)

        assertEquals(18, MIGRATION_18_19.startVersion)
        assertEquals(19, MIGRATION_18_19.endVersion)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE `inscricoes` ADD COLUMN `presente` INTEGER NOT NULL DEFAULT 0")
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
