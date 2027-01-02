package com.example.chama.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/** Linhas de um banco, por tabela: cada linha é um mapa de coluna para valor. */
typealias Linhas = Map<String, List<Map<String, Any?>>>

/**
 * Cria em disco um banco SQLite de uma versão antiga, a partir do esquema salvo em app/schemas,
 * para abrir depois com o Room e rodar as migrações de verdade.
 */
class BancoAntigo(context: Context, nome: String, versao: Int) {

    private val banco: SQLiteDatabase

    init {
        context.deleteDatabase(nome)
        val arquivo = context.getDatabasePath(nome).apply { parentFile?.mkdirs() }
        banco = SQLiteDatabase.openOrCreateDatabase(arquivo, null)
        comandosDeCriacao(versao).forEach(banco::execSQL)
        banco.version = versao
    }

    /** Insere só as tabelas e colunas que existem nesta versão. Devolve o que gravou. */
    fun inserir(linhas: Linhas): Linhas {
        tabelas(banco).forEach { tabela ->
            val colunas = colunas(banco, tabela)
            linhas[tabela].orEmpty().forEach { linha ->
                val valores = ContentValues()
                linha.filterKeys { it in colunas }.forEach { (coluna, valor) ->
                    when (valor) {
                        null -> valores.putNull(coluna)
                        is Number -> valores.put(coluna, valor.toLong())
                        else -> valores.put(coluna, valor.toString())
                    }
                }
                banco.insertOrThrow(tabela, null, valores)
            }
        }
        return lerTudo(banco)
    }

    fun fechar() = banco.close()

    companion object {
        private const val PASTA = "schemas/com.example.chama.data.AppDatabase"

        private fun comandosDeCriacao(versao: Int): List<String> {
            // A v11 é anterior aos esquemas salvos: é a v12 sem colaboradores e sem o vínculo no vendedor
            if (versao == 11) {
                return comandosDeCriacao(12).filterNot { "colaborador" in it } +
                    "CREATE TABLE `vendedores` (`vendedorId` INTEGER NOT NULL, `tipo` TEXT NOT NULL, `nomeExterno` TEXT, PRIMARY KEY(`vendedorId`))"
            }
            val esquema = Json.parseToJsonElement(File(PASTA, "$versao.json").readText())
            return esquema.jsonObject.getValue("database").jsonObject.getValue("entities").jsonArray.flatMap { item ->
                val entidade = item.jsonObject
                val tabela = entidade.getValue("tableName").jsonPrimitive.content
                val indices = entidade["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(entidade) + indices).map {
                    it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", tabela)
                }
            }
        }

        fun lerTudo(banco: SQLiteDatabase): Linhas = tabelas(banco).associateWith { tabela ->
            banco.rawQuery("SELECT * FROM `$tabela`", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add((0 until c.columnCount).associate { c.getColumnName(it) to valor(c, it) })
                    }
                }
            }
        }

        private fun valor(c: Cursor, i: Int): Any? = when (c.getType(i)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
            else -> c.getString(i)
        }

        private fun tabelas(banco: SQLiteDatabase): List<String> = banco.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('android_metadata', 'room_master_table')",
            null
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

        private fun colunas(banco: SQLiteDatabase, tabela: String): Set<String> =
            banco.rawQuery("SELECT * FROM `$tabela` LIMIT 0", null).use { it.columnNames.toSet() }
    }
}
