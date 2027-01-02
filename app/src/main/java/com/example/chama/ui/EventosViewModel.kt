package com.example.chama.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chama.data.AppDatabase
import com.example.chama.data.dao.EventoDao
import com.example.chama.data.dao.FinanceiroDao
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.ui.components.eventos.FormularioEvento
import com.example.chama.ui.components.eventos.nomeDoCaixaDoEvento
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Eventos, externos e inscrições. O financeiro só entra para criar o caixa do evento. */
class EventosViewModel(
    private val dao: EventoDao,
    private val financeiroDao: FinanceiroDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val eventos: StateFlow<List<Evento>> = dao.getEventos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val externos: StateFlow<List<Externo>> = dao.getExternos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** De todos os eventos. */
    val inscricoes: StateFlow<List<Inscricao>> = dao.getTodasInscricoes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Novo ([original] nulo) ou edição. Evento com cobrança e ainda sem caixa ganha um com o nome dele,
     * para receber os pagamentos.
     */
    fun salvarEvento(formulario: FormularioEvento, original: Evento? = null) {
        val evento = formulario.paraEvento(original) ?: return
        viewModelScope.launch(ioDispatcher) {
            val comCaixa = if (evento.valorCentavos != null && evento.caixaId == null) {
                val nomes = financeiroDao.getCaixas().first().map { it.nome }
                val caixaId = financeiroDao.inserirCaixa(Caixa(nome = nomeDoCaixaDoEvento(evento, nomes)))
                evento.copy(caixaId = caixaId)
            } else {
                evento
            }
            if (comCaixa.eventoId == 0L) dao.inserirEvento(comCaixa) else dao.atualizarEvento(comCaixa)
        }
    }

    /** Só marca o evento; o caixa continua como está, para acertos depois. */
    fun encerrarEvento(evento: Evento) = emSegundoPlano { dao.atualizarEvento(evento.copy(encerrado = true)) }

    fun reabrirEvento(evento: Evento) = emSegundoPlano { dao.atualizarEvento(evento.copy(encerrado = false)) }

    private fun emSegundoPlano(bloco: () -> Unit) {
        viewModelScope.launch(ioDispatcher) { bloco() }
    }
}

fun eventosViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { EventosViewModel(database.eventoDao(), database.financeiroDao()) }
}
