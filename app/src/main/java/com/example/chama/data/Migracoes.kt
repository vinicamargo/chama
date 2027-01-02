package com.example.chama.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.chama.data.entity.CATEGORIAS_INICIAIS
import com.example.chama.data.entity.CONTAS_INICIAIS
import com.example.chama.data.entity.CategoriaAntiga
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.UsoCategoria
import com.example.chama.data.entity.reorganizarCategoriasPorCaixa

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

/** v16: financeiro (contas, caixas, categorias e movimentações), já com as contas e categorias iniciais. */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `contas_financeiras` (" +
                "`contaId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, `ativa` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `caixas` (" +
                "`caixaId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, " +
                "`metaCentavos` INTEGER, `encerrado` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categorias_financeiras` (" +
                "`categoriaId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, " +
                "`tipoPadrao` TEXT, `caixaPadraoId` INTEGER, `ativa` INTEGER NOT NULL, " +
                "FOREIGN KEY(`caixaPadraoId`) REFERENCES `caixas`(`caixaId`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_categorias_financeiras_caixaPadraoId` " +
                "ON `categorias_financeiras` (`caixaPadraoId`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `movimentacoes` (" +
                "`movimentacaoId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `data` TEXT NOT NULL, " +
                "`tipo` TEXT NOT NULL, `valorCentavos` INTEGER NOT NULL, `contaId` INTEGER NOT NULL, " +
                "`caixaId` INTEGER, `categoriaId` INTEGER, `descricao` TEXT, `observacao` TEXT, " +
                "`transferenciaId` TEXT, `canceladaEm` TEXT, `motivoCancelamento` TEXT, `atualizadaEm` TEXT NOT NULL, " +
                "FOREIGN KEY(`contaId`) REFERENCES `contas_financeiras`(`contaId`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`caixaId`) REFERENCES `caixas`(`caixaId`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`categoriaId`) REFERENCES `categorias_financeiras`(`categoriaId`) ON UPDATE NO ACTION ON DELETE RESTRICT )"
        )
        listOf("contaId", "caixaId", "categoriaId", "data").forEach { coluna ->
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimentacoes_$coluna` ON `movimentacoes` (`$coluna`)")
        }
        inserirContasIniciais(db)
        // Categorias no formato da v16 (soltas); a migração 16 → 17 as passa para os caixas
        CATEGORIAS_INICIAIS.forEach { (nome, tipo) ->
            db.execSQL(
                "INSERT INTO `categorias_financeiras` (`nome`, `tipoPadrao`, `ativa`) VALUES (?, ?, 1)",
                arrayOf<Any?>(nome, tipo?.name)
            )
        }
    }
}

/** Contas iniciais. Roda na migração para a v16 e na criação de um banco novo. */
fun inserirContasIniciais(db: SupportSQLiteDatabase) {
    CONTAS_INICIAIS.forEach { nome ->
        db.execSQL("INSERT INTO `contas_financeiras` (`nome`, `ativa`) VALUES (?, 1)", arrayOf<Any?>(nome))
    }
}

/**
 * v17: origem/destino passa a pertencer a um caixa. Cada categoria é dividida pelos caixas (e tipos)
 * em que foi usada; ver [reorganizarCategoriasPorCaixa]. Nenhum lançamento é apagado.
 */
val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        fun tipo(nome: String?) = TipoMovimentacao.entries.firstOrNull { it.name == nome }

        val antigas = mutableListOf<CategoriaAntiga>()
        db.query("SELECT `categoriaId`, `nome`, `tipoPadrao`, `caixaPadraoId`, `ativa` FROM `categorias_financeiras`").use { c ->
            while (c.moveToNext()) {
                antigas += CategoriaAntiga(
                    categoriaId = c.getLong(0),
                    nome = c.getString(1),
                    tipoPadrao = if (c.isNull(2)) null else tipo(c.getString(2)),
                    caixaPadraoId = if (c.isNull(3)) null else c.getLong(3),
                    ativa = c.getInt(4) != 0
                )
            }
        }
        val usos = mutableListOf<UsoCategoria>()
        db.query(
            "SELECT `movimentacaoId`, `categoriaId`, `tipo`, `caixaId` FROM `movimentacoes` WHERE `categoriaId` IS NOT NULL"
        ).use { c ->
            while (c.moveToNext()) {
                val tipoUso = tipo(c.getString(2)) ?: continue
                usos += UsoCategoria(c.getLong(0), c.getLong(1), tipoUso, if (c.isNull(3)) null else c.getLong(3))
            }
        }
        val reorganizacao = reorganizarCategoriasPorCaixa(antigas, usos)

        // SQLite não troca colunas de tabela existente: recria (chaves estrangeiras desligadas na migração)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categorias_financeiras_novo` (" +
                "`categoriaId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, " +
                "`tipo` TEXT NOT NULL, `caixaId` INTEGER NOT NULL, `ativa` INTEGER NOT NULL, " +
                "FOREIGN KEY(`caixaId`) REFERENCES `caixas`(`caixaId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        reorganizacao.categorias.forEach { c ->
            db.execSQL(
                "INSERT INTO `categorias_financeiras_novo` (`categoriaId`, `nome`, `tipo`, `caixaId`, `ativa`) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any?>(c.categoriaId, c.nome, c.tipo.name, c.caixaId, if (c.ativa) 1 else 0)
            )
        }
        db.execSQL("DROP TABLE `categorias_financeiras`")
        db.execSQL("ALTER TABLE `categorias_financeiras_novo` RENAME TO `categorias_financeiras`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_categorias_financeiras_caixaId` ON `categorias_financeiras` (`caixaId`)")
        reorganizacao.categoriaDoLancamento.forEach { (movimentacaoId, categoriaId) ->
            db.execSQL(
                "UPDATE `movimentacoes` SET `categoriaId` = ? WHERE `movimentacaoId` = ?",
                arrayOf<Any?>(categoriaId, movimentacaoId)
            )
        }
    }
}

/**
 * v18: eventos, externos e inscrições; documento, restrição alimentar e necessidades especiais das
 * pessoas; e o vínculo do lançamento com a inscrição. Nenhum dado existente é apagado.
 */
val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `eventos` (" +
                "`eventoId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, `tipo` TEXT NOT NULL, " +
                "`dataInicio` TEXT NOT NULL, `dataFim` TEXT, `local` TEXT, `valorCentavos` INTEGER, `caixaId` INTEGER, " +
                "`quantidadeOnibus` INTEGER NOT NULL, `lugaresPorOnibus` INTEGER, `encerrado` INTEGER NOT NULL, " +
                "FOREIGN KEY(`caixaId`) REFERENCES `caixas`(`caixaId`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_eventos_caixaId` ON `eventos` (`caixaId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `externos` (" +
                "`externoId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nome` TEXT NOT NULL, `celular` TEXT, " +
                "`rg` TEXT, `contatoEmergenciaNome` TEXT, `contatoEmergenciaCelular` TEXT, " +
                "`restricaoAlimentar` TEXT, `necessidadesEspeciais` TEXT)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `inscricoes` (" +
                "`inscricaoId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventoId` INTEGER NOT NULL, " +
                "`tipo` TEXT NOT NULL, `crismandoId` INTEGER, `colaboradorId` INTEGER, `externoId` INTEGER, " +
                "`onibus` INTEGER, `valorCombinadoCentavos` INTEGER, `desistiu` INTEGER NOT NULL, " +
                "`observacao` TEXT, `inscritoEm` TEXT NOT NULL, " +
                "FOREIGN KEY(`eventoId`) REFERENCES `eventos`(`eventoId`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`crismandoId`) REFERENCES `crismandos`(`crismandoId`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`colaboradorId`) REFERENCES `colaboradores`(`colaboradorId`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`externoId`) REFERENCES `externos`(`externoId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        listOf("eventoId", "crismandoId", "colaboradorId", "externoId").forEach { coluna ->
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_inscricoes_$coluna` ON `inscricoes` (`$coluna`)")
        }
        listOf("crismandoId", "colaboradorId", "externoId").forEach { coluna ->
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_inscricoes_eventoId_$coluna` " +
                    "ON `inscricoes` (`eventoId`, `$coluna`)"
            )
        }

        listOf("rg", "restricaoAlimentar", "necessidadesEspeciais").forEach { coluna ->
            db.execSQL("ALTER TABLE `crismandos` ADD COLUMN `$coluna` TEXT")
            db.execSQL("ALTER TABLE `colaboradores` ADD COLUMN `$coluna` TEXT")
        }
        listOf("contatoEmergenciaNome", "contatoEmergenciaCelular").forEach { coluna ->
            db.execSQL("ALTER TABLE `colaboradores` ADD COLUMN `$coluna` TEXT")
        }

        // Coluna com chave estrangeira: recria movimentacoes (chaves estrangeiras desligadas na migração)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `movimentacoes_novo` (" +
                "`movimentacaoId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `data` TEXT NOT NULL, " +
                "`tipo` TEXT NOT NULL, `valorCentavos` INTEGER NOT NULL, `contaId` INTEGER NOT NULL, " +
                "`caixaId` INTEGER, `categoriaId` INTEGER, `descricao` TEXT, `observacao` TEXT, " +
                "`transferenciaId` TEXT, `canceladaEm` TEXT, `motivoCancelamento` TEXT, `atualizadaEm` TEXT NOT NULL, " +
                "`inscricaoId` INTEGER, " +
                "FOREIGN KEY(`contaId`) REFERENCES `contas_financeiras`(`contaId`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`caixaId`) REFERENCES `caixas`(`caixaId`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`categoriaId`) REFERENCES `categorias_financeiras`(`categoriaId`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`inscricaoId`) REFERENCES `inscricoes`(`inscricaoId`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        val colunas = "`movimentacaoId`, `data`, `tipo`, `valorCentavos`, `contaId`, `caixaId`, `categoriaId`, " +
            "`descricao`, `observacao`, `transferenciaId`, `canceladaEm`, `motivoCancelamento`, `atualizadaEm`"
        db.execSQL("INSERT INTO `movimentacoes_novo` ($colunas) SELECT $colunas FROM `movimentacoes`")
        db.execSQL("DROP TABLE `movimentacoes`")
        db.execSQL("ALTER TABLE `movimentacoes_novo` RENAME TO `movimentacoes`")
        listOf("contaId", "caixaId", "categoriaId", "data", "inscricaoId").forEach { coluna ->
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimentacoes_$coluna` ON `movimentacoes` (`$coluna`)")
        }
    }
}

/** 18 → 19: presença de cada inscrito no evento. */
val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `inscricoes` ADD COLUMN `presente` INTEGER NOT NULL DEFAULT 0")
    }
}
