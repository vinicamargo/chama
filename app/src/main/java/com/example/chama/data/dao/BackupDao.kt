package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.backup.DadosFinanceiros
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor

/** Leitura e restauração do banco inteiro, usadas pelo backup normalizado. */
@Dao
abstract class BackupDao {

    @Query("SELECT * FROM crismandos")
    abstract fun crismandos(): List<Crismando>

    @Query("SELECT * FROM presencas")
    abstract fun presencas(): List<Presenca>

    @Query("SELECT * FROM colaboradores")
    abstract fun colaboradores(): List<Colaborador>

    @Query("SELECT * FROM presencas_colaboradores")
    abstract fun presencasColaboradores(): List<PresencaColaborador>

    @Query("SELECT * FROM vendedores")
    abstract fun vendedores(): List<Vendedor>

    @Query("SELECT * FROM rifas")
    abstract fun rifas(): List<Rifa>

    @Query("SELECT * FROM devolucoes_bloco")
    abstract fun devolucoesBloco(): List<DevolucaoBloco>

    @Query("SELECT * FROM contas_financeiras")
    abstract fun contasFinanceiras(): List<ContaFinanceira>

    @Query("SELECT * FROM caixas")
    abstract fun caixas(): List<Caixa>

    @Query("SELECT * FROM categorias_financeiras")
    abstract fun categoriasFinanceiras(): List<CategoriaFinanceira>

    @Query("SELECT * FROM movimentacoes")
    abstract fun movimentacoes(): List<Movimentacao>

    @Transaction
    open fun lerTudo(): DadosBackup = DadosBackup(
        crismandos = crismandos(),
        presencas = presencas(),
        colaboradores = colaboradores(),
        presencasColaboradores = presencasColaboradores(),
        vendedores = vendedores(),
        rifas = rifas(),
        devolucoesBloco = devolucoesBloco(),
        financeiro = DadosFinanceiros(
            contas = contasFinanceiras(),
            caixas = caixas(),
            categorias = categoriasFinanceiras(),
            movimentacoes = movimentacoes()
        )
    )

    @Query("DELETE FROM movimentacoes")
    protected abstract fun apagarMovimentacoes()

    @Query("DELETE FROM categorias_financeiras")
    protected abstract fun apagarCategoriasFinanceiras()

    @Query("DELETE FROM caixas")
    protected abstract fun apagarCaixas()

    @Query("DELETE FROM contas_financeiras")
    protected abstract fun apagarContasFinanceiras()

    @Query("DELETE FROM devolucoes_bloco")
    protected abstract fun apagarDevolucoesBloco()

    @Query("DELETE FROM presencas_colaboradores")
    protected abstract fun apagarPresencasColaboradores()

    @Query("DELETE FROM presencas")
    protected abstract fun apagarPresencas()

    @Query("DELETE FROM rifas")
    protected abstract fun apagarRifas()

    @Query("DELETE FROM vendedores")
    protected abstract fun apagarVendedores()

    @Query("DELETE FROM colaboradores")
    protected abstract fun apagarColaboradores()

    @Query("DELETE FROM crismandos")
    protected abstract fun apagarCrismandos()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirCrismandos(lista: List<Crismando>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirPresencas(lista: List<Presenca>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirColaboradores(lista: List<Colaborador>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirPresencasColaboradores(lista: List<PresencaColaborador>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirVendedores(lista: List<Vendedor>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirRifas(lista: List<Rifa>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirDevolucoesBloco(lista: List<DevolucaoBloco>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirContasFinanceiras(lista: List<ContaFinanceira>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirCaixas(lista: List<Caixa>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirCategoriasFinanceiras(lista: List<CategoriaFinanceira>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirMovimentacoes(lista: List<Movimentacao>)

    /**
     * Apaga tudo e grava o backup numa única transação: se qualquer passo falhar,
     * o banco volta exatamente ao estado anterior.
     */
    @Transaction
    open fun substituirTudo(dados: DadosBackup) {
        apagarDevolucoesBloco()
        apagarPresencasColaboradores()
        apagarPresencas()
        apagarRifas()
        apagarVendedores()
        apagarColaboradores()
        apagarCrismandos()

        inserirCrismandos(dados.crismandos)
        inserirColaboradores(dados.colaboradores)
        inserirVendedores(dados.vendedores)
        inserirPresencas(dados.presencas)
        inserirPresencasColaboradores(dados.presencasColaboradores)
        inserirRifas(dados.rifas)
        inserirDevolucoesBloco(dados.devolucoesBloco)

        // Sem financeiro na origem (backup antigo, planilha), o financeiro atual fica como está
        dados.financeiro?.let { financeiro ->
            apagarMovimentacoes()
            apagarCategoriasFinanceiras()
            apagarCaixas()
            apagarContasFinanceiras()
            inserirContasFinanceiras(financeiro.contas)
            inserirCaixas(financeiro.caixas)
            inserirCategoriasFinanceiras(financeiro.categorias)
            inserirMovimentacoes(financeiro.movimentacoes)
        }
    }
}
