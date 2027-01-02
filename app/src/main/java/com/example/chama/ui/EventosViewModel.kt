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
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.components.eventos.CATEGORIA_INSCRICOES
import com.example.chama.ui.components.eventos.FormularioEvento
import com.example.chama.ui.components.eventos.nomeDoCaixaDoEvento
import com.example.chama.ui.components.financeiro.validas
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Eventos, externos e inscrições. O financeiro entra no caixa do evento e nos pagamentos. */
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

    /** Lançamentos válidos ligados a alguma inscrição. */
    val pagamentos: StateFlow<List<Movimentacao>> = financeiroDao.getMovimentacoes()
        .map { lista -> lista.validas().filter { it.inscricaoId != null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contas: StateFlow<List<ContaFinanceira>> = financeiroDao.getContas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val caixas: StateFlow<List<Caixa>> = financeiroDao.getCaixas()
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

    /** Quem desiste deixa de constar como presente. */
    fun atualizarInscricao(inscricao: Inscricao) = emSegundoPlano {
        dao.atualizarInscricao(if (inscricao.desistiu) inscricao.copy(presente = false) else inscricao)
    }

    fun marcarPresenca(inscricaoId: Long, presente: Boolean) =
        emSegundoPlano { dao.marcarPresenca(inscricaoId, presente) }

    /** Só para inscrição feita por engano; quem desiste é marcado, não excluído. */
    fun excluirInscricao(inscricaoId: Long) = emSegundoPlano { dao.excluirInscricao(inscricaoId) }

    /** Cria o externo e devolve o id, para já deixá-lo marcado na inscrição. */
    suspend fun adicionarExterno(externo: Externo): Long =
        withContext(ioDispatcher) { dao.inserirExterno(externo) }

    fun atualizarExterno(externo: Externo) = emSegundoPlano { dao.atualizarExterno(externo) }

    /**
     * Entrada no caixa do evento, na origem "Inscrições" (criada se faltar). Evento sem caixa
     * não recebe pagamento.
     */
    fun registrarPagamento(
        inscricao: Inscricao,
        evento: Evento,
        nomePessoa: String,
        valorCentavos: Long,
        data: LocalDate,
        contaId: Long,
        observacao: String
    ) {
        val caixaId = evento.caixaId ?: return
        if (valorCentavos <= 0) return
        viewModelScope.launch(ioDispatcher) {
            val categoriaId = financeiroDao.getCategorias().first()
                .find {
                    it.caixaId == caixaId && it.tipo == TipoMovimentacao.ENTRADA &&
                        it.nome.trim().equals(CATEGORIA_INSCRICOES, ignoreCase = true)
                }?.categoriaId
                ?: financeiroDao.inserirCategoria(
                    CategoriaFinanceira(nome = CATEGORIA_INSCRICOES, tipo = TipoMovimentacao.ENTRADA, caixaId = caixaId)
                )
            financeiroDao.inserirMovimentacoes(
                listOf(
                    Movimentacao(
                        data = data.toString(),
                        tipo = TipoMovimentacao.ENTRADA,
                        valorCentavos = valorCentavos,
                        contaId = contaId,
                        caixaId = caixaId,
                        categoriaId = categoriaId,
                        descricao = "Inscrição – $nomePessoa",
                        observacao = observacao.trim().ifEmpty { null },
                        atualizadaEm = agora(),
                        inscricaoId = inscricao.inscricaoId
                    )
                )
            )
        }
    }

    /** O mesmo "excluir" do financeiro: o lançamento fica no histórico, cancelado, com o motivo. */
    fun excluirPagamento(movimentacaoId: Long, motivo: String) =
        emSegundoPlano { financeiroDao.cancelarMovimentacao(movimentacaoId, motivo.trim(), agora()) }

    private fun emSegundoPlano(bloco: () -> Unit) {
        viewModelScope.launch(ioDispatcher) { bloco() }
    }
}

fun eventosViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { EventosViewModel(database.eventoDao(), database.financeiroDao()) }
}
