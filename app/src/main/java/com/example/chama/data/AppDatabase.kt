package com.example.chama.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.chama.BuildConfig
import com.example.chama.data.dao.BackupDao
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.PresencaConverters
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor

/** Versão atual do banco; também vai no manifest.json do backup. */
const val VERSAO_BANCO = 15

@Database(
    entities = [Crismando::class, Presenca::class, Vendedor::class, Rifa::class, Colaborador::class, PresencaColaborador::class, DevolucaoBloco::class],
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
                    .addMigrations(MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
                    // Só para versões antigas sem migração (anteriores à 11)
                    .fallbackToDestructiveMigration()
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}