package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.chama.data.entity.Colaborador
import kotlinx.coroutines.flow.Flow

@Dao
interface ColaboradorDao {

    @Query("SELECT * FROM colaboradores ORDER BY nome COLLATE NOCASE")
    fun getAllColaboradores(): Flow<List<Colaborador>>

    @Query("SELECT * FROM colaboradores ORDER BY nome COLLATE NOCASE")
    fun buscarTodosStatic(): List<Colaborador>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun inserir(colaborador: Colaborador): Long

    @Update
    fun atualizar(colaborador: Colaborador)

    /** O vendedor ligado é apagado em cascata, e as rifas dele ficam sem vendedor. */
    @Query("DELETE FROM colaboradores WHERE colaboradorId = :colaboradorId")
    fun deletar(colaboradorId: Long)

    @Query("DELETE FROM colaboradores")
    fun deletarTodos()
}
