package com.example.chama.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 11 → 12: cria a tabela de colaboradores e liga cada vendedor do tipo COLABORADOR a um
 * colaborador novo, com o mesmo nome. O vendedorId antigo é mantido, então os blocos de
 * rifa continuam com o mesmo dono.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `colaboradores` (" +
                "`colaboradorId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`nome` TEXT NOT NULL, `celular` TEXT, `email` TEXT)"
        )

        // SQLite não adiciona chave estrangeira em tabela existente: recria vendedores.
        // As chaves estrangeiras ficam desligadas durante a migração (o Room só as liga no
        // onOpen), então o DROP não apaga o vínculo das rifas com os vendedores.
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vendedores_novo` (" +
                "`vendedorId` INTEGER NOT NULL, `tipo` TEXT NOT NULL, `nomeExterno` TEXT, " +
                "`colaboradorId` INTEGER, PRIMARY KEY(`vendedorId`), " +
                "FOREIGN KEY(`colaboradorId`) REFERENCES `colaboradores`(`colaboradorId`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `vendedores_novo` (`vendedorId`, `tipo`, `nomeExterno`) " +
                "SELECT `vendedorId`, `tipo`, `nomeExterno` FROM `vendedores`"
        )
        db.execSQL("DROP TABLE `vendedores`")
        db.execSQL("ALTER TABLE `vendedores_novo` RENAME TO `vendedores`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_vendedores_colaboradorId` " +
                "ON `vendedores` (`colaboradorId`)"
        )

        val colaboradoresAntigos = mutableListOf<Pair<Long, String>>()
        db.query("SELECT `vendedorId`, `nomeExterno` FROM `vendedores` WHERE `tipo` = 'COLABORADOR'").use { cursor ->
            while (cursor.moveToNext()) {
                val nome = cursor.getString(1)?.trim().orEmpty().ifBlank { "Colaborador" }
                colaboradoresAntigos += cursor.getLong(0) to nome
            }
        }

        colaboradoresAntigos.forEach { (vendedorId, nome) ->
            db.execSQL("INSERT INTO `colaboradores` (`nome`) VALUES (?)", arrayOf<Any?>(nome))
            db.execSQL(
                "UPDATE `vendedores` SET `colaboradorId` = last_insert_rowid(), `nomeExterno` = NULL " +
                    "WHERE `vendedorId` = ?",
                arrayOf<Any?>(vendedorId)
            )
        }
    }
}

/** 12 → 13: presenças dos colaboradores (tabela nova, nenhum dado existente muda). */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `presencas_colaboradores` (" +
                "`colaboradorId` INTEGER NOT NULL, `data` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                "PRIMARY KEY(`colaboradorId`, `data`), " +
                "FOREIGN KEY(`colaboradorId`) REFERENCES `colaboradores`(`colaboradorId`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}

/** v14: vendedor externo passa a ter celular (opcional). */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vendedores` ADD COLUMN `celularExterno` TEXT")
    }
}

/** v15: devolução física dos blocos de rifa (tabela nova, nenhum dado existente muda). */
val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `devolucoes_bloco` (" +
                "`bloco` INTEGER NOT NULL, `vendedorId` INTEGER NOT NULL, `data` TEXT NOT NULL, " +
                "PRIMARY KEY(`bloco`))"
        )
    }
}
