package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.chama.data.entity.PresencaColaborador
import kotlinx.coroutines.flow.Flow

@Dao
interface PresencaColaboradorDao {

    @Query("SELECT * FROM presencas_colaboradores WHERE data = :data")
    fun buscarPorData(data: String): Flow<List<PresencaColaborador>>

    @Query("SELECT * FROM presencas_colaboradores")
    fun buscarTodas(): Flow<List<PresencaColaborador>>

    @Query("SELECT * FROM presencas_colaboradores")
    fun buscarTodasStatic(): List<PresencaColaborador>

    /** Cria ou substitui o registro do colaborador naquela data. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun definir(presenca: PresencaColaborador)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun definirTodas(presencas: List<PresencaColaborador>)
}
