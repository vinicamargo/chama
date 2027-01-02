package com.example.chama.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chama.data.AppDatabase
import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.chama.ui.components.financeiro.FormularioTransferencia
import com.example.chama.ui.components.financeiro.movimentacoesDeEncerramento
import java.time.LocalDate
import java.util.UUID
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Financeiro: contas, caixas, categorias e lançamentos. Separado do [MainViewModel], que já cuida da turma. */
class FinanceiroViewModel(
    private val dao: FinanceiroDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val agora: () -> String = { LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString() },
    private val novoIdTransferencia: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    val contas: StateFlow<List<ContaFinanceira>> = dao.getContas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val caixas: StateFlow<List<Caixa>> = dao.getCaixas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categorias: StateFlow<List<CategoriaFinanceira>> = dao.getCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movimentacoes: StateFlow<List<Movimentacao>> = dao.getMovimentacoes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Novo (id 0) ou edição. Marca a hora da alteração, que decide o que vai para a planilha. */
    fun salvarMovimentacao(movimentacao: Movimentacao) = emSegundoPlano {
        val carimbada = movimentacao.copy(atualizadaEm = agora())
        if (carimbada.movimentacaoId == 0L) dao.inserirMovimentacoes(listOf(carimbada))
        else dao.atualizarMovimentacao(carimbada)
    }

    /** Transferência pronta no formulário: saída e entrada gravadas juntas, com o mesmo id. */
    fun salvarTransferencia(formulario: FormularioTransferencia, hoje: LocalDate) = emSegundoPlano {
        val movimentacoes = formulario.paraMovimentacoes(hoje, novoIdTransferencia()) ?: return@emSegundoPlano
        val carimbo = agora()
        dao.inserirMovimentacoes(movimentacoes.map { it.copy(atualizadaEm = carimbo) })
    }

    /**
     * Encerra o caixa. Com [caixaDestinoId], antes leva o saldo que sobrou para ele, conta por conta,
     * como uma transferência datada de [hoje].
     */
    fun encerrarCaixa(caixa: Caixa, caixaDestinoId: Long?, hoje: LocalDate) = emSegundoPlano {
        if (caixaDestinoId != null) {
            val carimbo = agora()
            val transferencia = movimentacoesDeEncerramento(
                movimentacoesDoCaixa = dao.movimentacoesDoCaixa(caixa.caixaId),
                caixaOrigemId = caixa.caixaId,
                caixaDestinoId = caixaDestinoId,
                data = hoje,
                transferenciaId = novoIdTransferencia(),
                descricao = "Encerramento de ${caixa.nome.trim()}"
            ).map { it.copy(atualizadaEm = carimbo) }
            if (transferencia.isNotEmpty()) dao.inserirMovimentacoes(transferencia)
        }
        dao.atualizarCaixa(caixa.copy(nome = caixa.nome.trim(), encerrado = true))
    }

    fun cancelarMovimentacao(movimentacaoId: Long, motivo: String) = emSegundoPlano {
        dao.cancelarMovimentacao(movimentacaoId, motivo.trim(), agora())
    }

    fun salvarConta(conta: ContaFinanceira) = emSegundoPlano {
        val limpa = conta.copy(nome = conta.nome.trim())
        if (limpa.contaId == 0L) dao.inserirConta(limpa) else dao.atualizarConta(limpa)
    }

    fun salvarCaixa(caixa: Caixa) = emSegundoPlano {
        val limpo = caixa.copy(nome = caixa.nome.trim())
        if (limpo.caixaId == 0L) dao.inserirCaixa(limpo) else dao.atualizarCaixa(limpo)
    }

    fun salvarCategoria(categoria: CategoriaFinanceira) = emSegundoPlano {
        val limpa = categoria.copy(nome = categoria.nome.trim())
        if (limpa.categoriaId == 0L) dao.inserirCategoria(limpa) else dao.atualizarCategoria(limpa)
    }

    /** Cria uma origem/destino no caixa e devolve o id (usado no formulário de lançamento). */
    suspend fun adicionarCategoria(nome: String, tipo: TipoMovimentacao, caixaId: Long): Long =
        withContext(ioDispatcher) {
            dao.inserirCategoria(CategoriaFinanceira(nome = nome.trim(), tipo = tipo, caixaId = caixaId))
        }

    private fun emSegundoPlano(bloco: () -> Unit) {
        viewModelScope.launch(ioDispatcher) { bloco() }
    }
}

fun financeiroViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { FinanceiroViewModel(database.financeiroDao()) }
}
