package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import kotlinx.coroutines.flow.Flow

@Dao
interface PresencaDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun gerarListaPresenca(presencas: List<Presenca>)

    @Query("SELECT * FROM presencas")
    fun buscarTodasAsPresencas(): Flow<List<Presenca>>

    @Query("SELECT * FROM presencas WHERE data = :data")
    fun buscarPresencasPorData(data: String): Flow<List<Presenca>>

    @Query("SELECT status FROM presencas WHERE crismandoId = :crismandoId AND data = :data")
    fun buscarPresencaDoDiaPorCrismando(crismandoId: Long, data: String): StatusPresenca?

    @Query("SELECT * FROM presencas")
    fun buscarTodasAsPresencasStatic(): List<Presenca>

    @Query("SELECT DISTINCT data FROM presencas")
    fun buscarDiasComPresencas(): Flow<List<String>>

    @Query("UPDATE presencas SET status = :status WHERE crismandoId = :crismandoId AND data = :data")
    fun atualizarPresenca(crismandoId: Long, data: String, status: StatusPresenca)

    @Query("DELETE FROM presencas WHERE crismandoId = :crismandoId")
    fun deletarPresencasPorCrismando(crismandoId: Long)

    @Query("DELETE FROM presencas")
    fun deleteAllPresencas()

    @Query("UPDATE presencas SET status = :novoStatus WHERE crismandoId = :crismandoId AND data < :dataLimite AND status = :statusAtual")
    fun atualizarStatusRetroativo(
        crismandoId: Long,
        dataLimite: String,
        novoStatus: StatusPresenca,
        statusAtual: StatusPresenca = StatusPresenca.FALTA
    )
}