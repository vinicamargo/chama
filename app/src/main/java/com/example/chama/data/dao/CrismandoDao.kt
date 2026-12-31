package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.chama.data.entity.Crismando
import kotlinx.coroutines.flow.Flow

@Dao
interface CrismandoDao {

    @Query("SELECT * FROM crismandos ORDER BY nome COLLATE LOCALIZED ASC ")
    fun getAllCrismandos(): Flow<List<Crismando>>

    @Query("SELECT * FROM crismandos ORDER BY nome COLLATE LOCALIZED ASC ")
    fun getAllCrismandosStatic(): List<Crismando>

    /** ABORT: CPF repetido lança SQLiteConstraintException em vez de apagar o crismando existente. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun inserir(crismando: Crismando): Long

    @Query("SELECT * FROM crismandos WHERE cpf = :cpf LIMIT 1")
    fun buscarPorCpf(cpf: String): Crismando?

    @Update
    fun atualizar(crismando: Crismando)

    @Query("DELETE FROM crismandos WHERE crismandoId = :crismandoId")
    fun deletarCrismando(crismandoId: Long)

    @Query("DELETE FROM crismandos")
    fun deleteAllCrismandos()
}