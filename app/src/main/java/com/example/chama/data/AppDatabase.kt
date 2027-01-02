package com.example.chama.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.chama.BuildConfig
import com.example.chama.data.dao.BackupDao
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.EventoDao
import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.PresencaConverters
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor

/** Versão atual do banco; também vai no manifest.json do backup. */
const val VERSAO_BANCO = 19

/** Versões do banco anteriores às migrações (MIGRATION_11_12 em diante): só elas podem ser recriadas do zero. */
val VERSOES_SEM_MIGRACAO: IntArray = (1..10).toList().toIntArray()

/** Migrações registradas no banco, da 11 até [VERSAO_BANCO]. Ao subir a versão, inclua a nova aqui. */
val MIGRACOES: Array<Migration> = arrayOf(MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19)

@Database(
    entities = [Crismando::class, Presenca::class, Vendedor::class, Rifa::class, Colaborador::class, PresencaColaborador::class, DevolucaoBloco::class,
        ContaFinanceira::class, Caixa::class, CategoriaFinanceira::class, Movimentacao::class,
        Evento::class, Externo::class, Inscricao::class],
    version = VERSAO_BANCO,
    exportSchema = true
)
@TypeConverters(PresencaConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun crismandoDao(): CrismandoDao
    abstract fun presencaDao(): PresencaDao
    abstract fun vendedorDao(): VendedorDao
    abstract fun rifaDao(): RifaDao
    abstract fun colaboradorDao(): ColaboradorDao
    abstract fun presencaColaboradorDao(): PresencaColaboradorDao
    abstract fun backupDao(): BackupDao
    abstract fun financeiroDao(): FinanceiroDao
    abstract fun eventoDao(): EventoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val dbName = if (BuildConfig.FLAVOR == "dev") "chama_dev.db" else "chama.db"

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    dbName
                )
                    .addMigrations(*MIGRACOES)
                    // Recria o banco só nas versões antigas sem migração (anteriores à 11).
                    // Da 11 em diante, faltar uma migração faz o Room lançar erro em vez de apagar os dados.
                    .fallbackToDestructiveMigrationFrom(dropAllTables = false, *VERSOES_SEM_MIGRACAO)
                    // Banco novo já nasce com as contas iniciais (a migração 15 → 16 faz o mesmo)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) = inserirContasIniciais(db)
                    })
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}