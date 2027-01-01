package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Movimentacao
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceiroDao {

    // region Contas, caixas e categorias

    @Query("SELECT * FROM contas_financeiras ORDER BY contaId")
    fun getContas(): Flow<List<ContaFinanceira>>

    @Insert
    fun inserirConta(conta: ContaFinanceira): Long

    @Update
    fun atualizarConta(conta: ContaFinanceira)

    @Query("SELECT * FROM caixas ORDER BY encerrado, nome COLLATE NOCASE")
    fun getCaixas(): Flow<List<Caixa>>

    @Insert
    fun inserirCaixa(caixa: Caixa): Long

    @Update
    fun atualizarCaixa(caixa: Caixa)

    @Query("SELECT * FROM categorias_financeiras ORDER BY nome COLLATE NOCASE")
    fun getCategorias(): Flow<List<CategoriaFinanceira>>

    @Insert
    fun inserirCategoria(categoria: CategoriaFinanceira): Long

    @Update
    fun atualizarCategoria(categoria: CategoriaFinanceira)

    // endregion

    // region Movimentações

    @Query("SELECT * FROM movimentacoes ORDER BY data DESC, movimentacaoId DESC")
    fun getMovimentacoes(): Flow<List<Movimentacao>>

    @Query("SELECT * FROM movimentacoes WHERE caixaId = :caixaId")
    fun movimentacoesDoCaixa(caixaId: Long): List<Movimentacao>

    @Insert
    fun inserirMovimentacoes(movimentacoes: List<Movimentacao>): List<Long>

    @Update
    fun atualizarMovimentacao(movimentacao: Movimentacao)

    /** Cancela em vez de apagar: o lançamento continua no histórico. Cancela junto o par da transferência. */
    @Query("""
        UPDATE movimentacoes
        SET canceladaEm = :agora, motivoCancelamento = :motivo, atualizadaEm = :agora
        WHERE canceladaEm IS NULL AND (
            movimentacaoId = :movimentacaoId OR transferenciaId = (
                SELECT transferenciaId FROM movimentacoes WHERE movimentacaoId = :movimentacaoId
            )
        )
    """)
    fun cancelarMovimentacao(movimentacaoId: Long, motivo: String, agora: String)

    // endregion
}
