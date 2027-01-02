package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import kotlinx.coroutines.flow.Flow

/** Eventos, externos e inscrições. Desistência é uma marca na inscrição, não uma exclusão. */
@Dao
interface EventoDao {

    @Query("SELECT * FROM eventos ORDER BY dataInicio DESC, eventoId DESC")
    fun getEventos(): Flow<List<Evento>>

    @Query("SELECT * FROM externos ORDER BY nome COLLATE NOCASE")
    fun getExternos(): Flow<List<Externo>>

    @Query("SELECT * FROM inscricoes WHERE eventoId = :eventoId")
    fun getInscricoes(eventoId: Long): Flow<List<Inscricao>>

    @Query("SELECT * FROM inscricoes")
    fun getTodasInscricoes(): Flow<List<Inscricao>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun inserirEvento(evento: Evento): Long

    @Update
    fun atualizarEvento(evento: Evento)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun inserirExterno(externo: Externo): Long

    @Update
    fun atualizarExterno(externo: Externo)

    /** ABORT: pessoa já inscrita no evento lança SQLiteConstraintException. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun inserirInscricao(inscricao: Inscricao): Long

    /** Quem já está inscrito é ignorado (id -1 na posição correspondente). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun inscreverVarias(inscricoes: List<Inscricao>): List<Long>

    @Update
    fun atualizarInscricao(inscricao: Inscricao)

    @Query("UPDATE inscricoes SET presente = :presente WHERE inscricaoId = :inscricaoId")
    fun marcarPresenca(inscricaoId: Long, presente: Boolean)

    /** Só para inscrição feita por engano; os pagamentos ligados continuam no financeiro, sem o vínculo. */
    @Query("DELETE FROM inscricoes WHERE inscricaoId = :inscricaoId")
    fun excluirInscricao(inscricaoId: Long)
}
