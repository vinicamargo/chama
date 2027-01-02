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
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.components.eventos.FormularioEvento
import com.example.chama.ui.components.eventos.nomeDoCaixaDoEvento
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Eventos, externos e inscrições. O financeiro só entra para criar o caixa do evento. */
class EventosViewModel(
    private val dao: EventoDao,
    private val financeiroDao: FinanceiroDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val agora: () -> String = { LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString() }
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

    /** Inscreve um lote no mesmo ônibus; quem já está no evento é ignorado. */
    fun inscrever(eventoId: Long, pessoas: List<Pair<TipoParticipante, Long>>, onibus: Int?) = emSegundoPlano {
        val carimbo = agora()
        val novas = pessoas.map { (tipo, pessoaId) ->
            Inscricao.de(eventoId, tipo, pessoaId, carimbo).copy(onibus = onibus)
        }
        if (novas.isNotEmpty()) dao.inscreverVarias(novas)
    }

    fun atualizarInscricao(inscricao: Inscricao) = emSegundoPlano { dao.atualizarInscricao(inscricao) }

    /** Só para inscrição feita por engano; quem desiste é marcado, não excluído. */
    fun excluirInscricao(inscricaoId: Long) = emSegundoPlano { dao.excluirInscricao(inscricaoId) }

    /** Cria o externo e devolve o id, para já deixá-lo marcado na inscrição. */
    suspend fun adicionarExterno(externo: Externo): Long =
        withContext(ioDispatcher) { dao.inserirExterno(externo) }

    fun atualizarExterno(externo: Externo) = emSegundoPlano { dao.atualizarExterno(externo) }

    private fun emSegundoPlano(bloco: () -> Unit) {
        viewModelScope.launch(ioDispatcher) { bloco() }
    }
}

fun eventosViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { EventosViewModel(database.eventoDao(), database.financeiroDao()) }
}
