package com.example.chama.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.backup.DadosEventos
import com.example.chama.data.backup.DadosFinanceiros
import com.example.chama.data.backup.inscricoesPreservadas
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

    @Query("SELECT * FROM eventos")
    abstract fun eventos(): List<Evento>

    @Query("SELECT * FROM externos")
    abstract fun externos(): List<Externo>

    @Query("SELECT * FROM inscricoes")
    abstract fun inscricoes(): List<Inscricao>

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
        ),
        eventos = DadosEventos(
            eventos = eventos(),
            externos = externos(),
            inscricoes = inscricoes()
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

    @Query("DELETE FROM inscricoes")
    protected abstract fun apagarInscricoes()

    @Query("DELETE FROM externos")
    protected abstract fun apagarExternos()

    @Query("DELETE FROM eventos")
    protected abstract fun apagarEventos()

    @Query("UPDATE eventos SET caixaId = :caixaId WHERE eventoId = :eventoId")
    protected abstract fun ligarCaixaAoEvento(eventoId: Long, caixaId: Long)

    @Query("UPDATE movimentacoes SET inscricaoId = :inscricaoId WHERE movimentacaoId = :movimentacaoId")
    protected abstract fun ligarInscricaoAoLancamento(movimentacaoId: Long, inscricaoId: Long)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirEventos(lista: List<Evento>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirExternos(lista: List<Externo>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun inserirInscricoes(lista: List<Inscricao>)

    /**
     * Apaga tudo e grava o backup numa única transação: se qualquer passo falhar,
     * o banco volta exatamente ao estado anterior.
     *
     * A ordem segue as chaves estrangeiras: as inscrições dependem de pessoas e eventos, os eventos
     * dos caixas, e os lançamentos das inscrições (por isso são os últimos a entrar).
     */
    @Transaction
    open fun substituirTudo(dados: DadosBackup) {
        val financeiro = dados.financeiro
        val eventos = dados.eventos
        // Sem eventos na origem, guarda o que as exclusões abaixo desfazem em cascata
        val antes = if (eventos != null) null else lerTudo()

        if (financeiro != null) apagarMovimentacoes()
        if (eventos != null) {
            apagarInscricoes()
            apagarExternos()
            apagarEventos()
        }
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
        if (financeiro != null) {
            apagarCategoriasFinanceiras()
            apagarCaixas()
            apagarContasFinanceiras()
            inserirContasFinanceiras(financeiro.contas)
            inserirCaixas(financeiro.caixas)
            inserirCategoriasFinanceiras(financeiro.categorias)
        }

        val preservadas = if (antes == null) emptyList() else {
            inscricoesPreservadas(antes.eventos?.inscricoes.orEmpty(), antes, dados)
        }
        if (eventos != null) {
            val idsCaixas = caixas().map { it.caixaId }.toSet()
            inserirEventos(eventos.eventos.map { e -> e.copy(caixaId = e.caixaId?.takeIf { it in idsCaixas }) })
            inserirExternos(eventos.externos)
            inserirInscricoes(eventos.inscricoes)
        } else {
            inserirInscricoes(preservadas)
            // Trocar os caixas soltou os eventos deles: religa quando o caixa (id e nome) continua lá
            if (financeiro != null) {
                val nomesAntes = antes?.financeiro?.caixas.orEmpty().associate { it.caixaId to it.nome }
                val nomesDepois = financeiro.caixas.associate { it.caixaId to it.nome }
                antes?.eventos?.eventos.orEmpty().forEach { e ->
                    val caixaId = e.caixaId ?: return@forEach
                    if (nomesDepois[caixaId] != null && nomesDepois[caixaId] == nomesAntes[caixaId]) {
                        ligarCaixaAoEvento(e.eventoId, caixaId)
                    }
                }
            }
        }

        if (financeiro != null) {
            val idsInscricoes = inscricoes().map { it.inscricaoId }.toSet()
            inserirMovimentacoes(
                financeiro.movimentacoes.map { m -> m.copy(inscricaoId = m.inscricaoId?.takeIf { it in idsInscricoes }) }
            )
        } else if (antes != null) {
            // Os lançamentos atuais continuam: religa os das inscrições preservadas
            val idsPreservadas = preservadas.map { it.inscricaoId }.toSet()
            antes.financeiro?.movimentacoes.orEmpty().forEach { m ->
                val inscricaoId = m.inscricaoId ?: return@forEach
                if (inscricaoId in idsPreservadas) ligarInscricaoAoLancamento(m.movimentacaoId, inscricaoId)
            }
        }
    }
}
