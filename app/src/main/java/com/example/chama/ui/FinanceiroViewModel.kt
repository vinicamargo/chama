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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Financeiro: contas, caixas, categorias e lançamentos. Separado do [MainViewModel], que já cuida da turma. */
class FinanceiroViewModel(
    private val dao: FinanceiroDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val agora: () -> String = { LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString() }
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

    private fun emSegundoPlano(bloco: () -> Unit) {
        viewModelScope.launch(ioDispatcher) { bloco() }
    }
}

fun financeiroViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { FinanceiroViewModel(database.financeiroDao()) }
}
