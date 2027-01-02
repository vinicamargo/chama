package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.chama.ui.components.common.TituloFiltro
import com.example.chama.ui.components.common.DropdownFiltroCompacto
import com.example.chama.ui.components.common.CampoBuscaCompacto
import com.example.chama.ui.components.common.BotaoExpandirFiltros
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.EventosViewModel
import com.example.chama.ui.MainViewModel
import com.example.chama.domain.eventos.FiltroInscritos
import com.example.chama.domain.eventos.FiltroPresencaEvento
import com.example.chama.domain.eventos.FormularioFicha
import com.example.chama.ui.components.eventos.ResumoEvento
import com.example.chama.domain.eventos.resumoFinanceiroEvento
import com.example.chama.domain.eventos.Participante
import com.example.chama.domain.eventos.SEM_ONIBUS
import com.example.chama.ui.components.eventos.SecaoPagamento
import com.example.chama.domain.eventos.SituacaoPagamento
import com.example.chama.domain.eventos.pagamentosDaInscricao
import com.example.chama.domain.eventos.situacoesDePagamento
import com.example.chama.ui.components.eventos.SheetEvento
import com.example.chama.ui.components.eventos.SheetInscrever
import com.example.chama.ui.components.eventos.SheetInscricao
import com.example.chama.domain.eventos.filtrarParticipantes
import com.example.chama.domain.eventos.onibusDe
import com.example.chama.domain.eventos.participantesDoEvento
import com.example.chama.domain.eventos.pessoasNaoInscritas
import com.example.chama.domain.eventos.rotuloInscritos
import com.example.chama.domain.eventos.temCozinha
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Abas de um evento; arrastar para o lado também troca. */
enum class VisaoEvento {
    INSCRITOS,
    RESUMO
}

/** Um evento: quem está inscrito (com a ficha de cada um) e os números. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaEvento(
    viewModel: EventosViewModel,
    mainViewModel: MainViewModel,
    eventoId: Long,
    hoje: LocalDate,
    onVoltar: () -> Unit
) {
    val eventos by viewModel.eventos.collectAsStateWithLifecycle()
    val todasInscricoes by viewModel.inscricoes.collectAsStateWithLifecycle()
    val externos by viewModel.externos.collectAsStateWithLifecycle()
    val pagamentos by viewModel.pagamentos.collectAsStateWithLifecycle()
    val contas by viewModel.contas.collectAsStateWithLifecycle()
    val caixas by viewModel.caixas.collectAsStateWithLifecycle()
    val crismandos by mainViewModel.listaCrismandosOriginal.collectAsStateWithLifecycle()
    val colaboradores by mainViewModel.listaColaboradores.collectAsStateWithLifecycle()

    val evento = eventos.find { it.eventoId == eventoId }
    val inscricoes = remember(todasInscricoes, eventoId) { todasInscricoes.filter { it.eventoId == eventoId } }
    val participantes = remember(inscricoes, crismandos, colaboradores, externos) {
        participantesDoEvento(inscricoes, crismandos, colaboradores, externos)
    }

    val situacoes = remember(evento, inscricoes, pagamentos) {
        evento?.let { situacoesDePagamento(it, inscricoes, pagamentos) }.orEmpty()
    }

    var editando by rememberSaveable { mutableStateOf(false) }
    var inscrevendo by rememberSaveable { mutableStateOf(false) }
    var detalheId by rememberSaveable { mutableStateOf<Long?>(null) }
    var menuAberto by remember { mutableStateOf(false) }
    var confirmandoEncerrar by remember { mutableStateOf(false) }
    var filtro by remember { mutableStateOf(FiltroInscritos()) }
    val pagerState = rememberPagerState { VisaoEvento.entries.size }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(evento?.nome.orEmpty(), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    if (evento != null) {
                        IconButton(onClick = { editando = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar evento")
                        }
                        IconButton(onClick = { menuAberto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                        }
                        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                            DropdownMenuItem(
                                text = { Text(if (evento.encerrado) "Reabrir evento" else "Encerrar evento") },
                                onClick = {
                                    menuAberto = false
                                    if (evento.encerrado) viewModel.reabrirEvento(evento)
                                    else confirmandoEncerrar = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (evento != null && pagerState.targetPage == VisaoEvento.INSCRITOS.ordinal) {
                ExtendedFloatingActionButton(
                    onClick = { inscrevendo = true },
                    // O Material esconde o texto do botão dos leitores de tela; o nome vai no ícone
                    icon = { Icon(Icons.Default.Add, contentDescription = "Inscrever") },
                    text = { Text("Inscrever") }
                )
            }
        }
    ) { innerPadding ->
        if (evento == null) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = pagerState.targetPage) {
                VisaoEvento.entries.forEach { opcao ->
                    Tab(
                        selected = pagerState.targetPage == opcao.ordinal,
                        onClick = { scope.launch { pagerState.animateScrollToPage(opcao.ordinal) } },
                        text = {
                            Text(
                                when (opcao) {
                                    VisaoEvento.INSCRITOS -> rotuloInscritos(evento.tipo)
                                    VisaoEvento.RESUMO -> "Resumo"
                                }
                            )
                        }
                    )
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top
            ) { pagina ->
                when (VisaoEvento.entries[pagina]) {
                    VisaoEvento.INSCRITOS -> AbaInscritos(
                        evento = evento,
                        participantes = participantes,
                        situacoes = situacoes,
                        // O evento pode virar romaria com o filtro de restrição ligado
                        filtro = if (temCozinha(evento.tipo)) filtro else filtro.copy(comRestricao = false),
                        onFiltrar = { filtro = it },
                        onAbrir = { detalheId = it.inscricao.inscricaoId },
                        onMarcarPresenca = { participante, presente ->
                            viewModel.marcarPresenca(participante.inscricao.inscricaoId, presente)
                        }
                    )
                    VisaoEvento.RESUMO -> ResumoEvento(
                        evento = evento,
                        participantes = participantes,
                        situacoes = situacoes,
                        financeiro = if (evento.valorCentavos == null) null
                        else resumoFinanceiroEvento(evento, inscricoes, pagamentos)
                    )
                }
            }
        }
    }

    if (evento == null) return

    if (editando) {
        SheetEvento(
            original = evento,
            hoje = hoje,
            onSalvar = {
                viewModel.salvarEvento(it, evento)
                editando = false
            },
            onFechar = { editando = false }
        )
    }

    if (confirmandoEncerrar) {
        AlertDialog(
            onDismissRequest = { confirmandoEncerrar = false },
            title = { Text("Encerrar evento?") },
            text = { Text("Ele sai da lista de próximos. As inscrições e o caixa continuam como estão.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.encerrarEvento(evento)
                    confirmandoEncerrar = false
                }) { Text("Encerrar") }
            },
            dismissButton = { TextButton(onClick = { confirmandoEncerrar = false }) { Text("Voltar") } }
        )
    }

    if (inscrevendo) {
        SheetInscrever(
            evento = evento,
            inscricoes = inscricoes,
            disponiveis = remember(inscricoes, crismandos, colaboradores, externos) {
                pessoasNaoInscritas(inscricoes, crismandos, colaboradores, externos)
            },
            nomesExternos = externos.map { it.nome },
            onAdicionarExterno = viewModel::adicionarExterno,
            onInscrever = { pessoas, onibus ->
                viewModel.inscrever(eventoId, pessoas, onibus)
                inscrevendo = false
            },
            onFechar = { inscrevendo = false }
        )
    }

    participantes.find { it.inscricao.inscricaoId == detalheId }?.let { participante ->
        SheetInscricao(
            participante = participante,
            evento = evento,
            inscricoes = inscricoes,
            onSalvar = { ficha, inscricao ->
                // A ficha é da pessoa: grava no cadastro dela, mantendo o resto
                if (ficha != null) salvarFicha(ficha, participante, viewModel, mainViewModel)
                inscricao?.let(viewModel::atualizarInscricao)
                detalheId = null
            },
            onRemover = {
                viewModel.excluirInscricao(participante.inscricao.inscricaoId)
                detalheId = null
            },
            onFechar = { detalheId = null },
            pagamento = {
                val inscricao = participante.inscricao
                SecaoPagamento(
                    situacao = situacoes[inscricao.inscricaoId] ?: SituacaoPagamento(null, 0),
                    pagamentos = pagamentosDaInscricao(pagamentos, inscricao.inscricaoId),
                    contas = contas,
                    hoje = hoje,
                    impedimento = when {
                        evento.caixaId == null -> "Defina o valor da inscrição para controlar pagamentos."
                        caixas.any { it.caixaId == evento.caixaId && it.encerrado } ->
                            "O caixa do evento está encerrado. Reabra-o no Financeiro para registrar pagamentos."
                        else -> null
                    },
                    onRegistrar = { valor, data, contaId, observacao ->
                        viewModel.registrarPagamento(
                            inscricao, evento, participante.nome, valor, data, contaId, observacao
                        )
                    },
                    onExcluir = viewModel::excluirPagamento
                )
            }
        )
    }
}

private fun salvarFicha(
    ficha: FormularioFicha,
    participante: Participante,
    viewModel: EventosViewModel,
    mainViewModel: MainViewModel
) {
    val inscricao = participante.inscricao
    when (inscricao.tipo) {
        TipoParticipante.CRISMANDO -> mainViewModel.listaCrismandosOriginal.value
            .find { it.crismandoId == inscricao.crismandoId }
            ?.let { mainViewModel.atualizarCrismando(ficha.aplicar(it)) }
        TipoParticipante.COLABORADOR -> mainViewModel.listaColaboradores.value
            .find { it.colaboradorId == inscricao.colaboradorId }
            ?.let { mainViewModel.salvarColaborador(ficha.aplicar(it)) }
        TipoParticipante.EXTERNO -> viewModel.externos.value
            .find { it.externoId == inscricao.externoId }
            ?.let { viewModel.atualizarExterno(ficha.aplicar(it)) }
    }
}

@Composable
private fun AbaInscritos(
    evento: Evento,
    participantes: List<Participante>,
    situacoes: Map<Long, SituacaoPagamento>,
    filtro: FiltroInscritos,
    onFiltrar: (FiltroInscritos) -> Unit,
    onAbrir: (Participante) -> Unit,
    onMarcarPresenca: (Participante, Boolean) -> Unit
) {
    val quantidadeOnibus = evento.quantidadeOnibus
    val cobra = evento.valorCentavos != null
    val pendentes = if (cobra) situacoes.filterValues { it.pendente }.keys else null
    val lista = filtrarParticipantes(participantes, filtro, quantidadeOnibus, pendentes)
    fun contar(f: FiltroInscritos) = filtrarParticipantes(participantes, f, quantidadeOnibus, pendentes).size
    var filtrosAbertos by rememberSaveable { mutableStateOf(false) }

    // Cada dropdown: opções (rótulo, filtro resultante); a primeira é "sem filtro"
    val dropdowns = buildList {
        add(
            FiltroDropdown(
                "Situação",
                listOf(
                    rotuloInscritos(evento.tipo) to filtro.copy(desistentes = false),
                    "Desistentes" to filtro.copy(desistentes = true)
                ),
                if (filtro.desistentes) 1 else 0
            )
        )
        if (!filtro.desistentes) {
            add(
                FiltroDropdown(
                    "Presença",
                    listOf(
                        "Todos" to filtro.copy(presenca = FiltroPresencaEvento.TODOS),
                        "Presentes" to filtro.copy(presenca = FiltroPresencaEvento.PRESENTES),
                        "Ausentes" to filtro.copy(presenca = FiltroPresencaEvento.AUSENTES)
                    ),
                    filtro.presenca.ordinal
                )
            )
        }
        if (cobra) {
            add(
                FiltroDropdown(
                    "Pagamento",
                    listOf("Todos" to filtro.copy(pagamentoPendente = false), "Pendente" to filtro.copy(pagamentoPendente = true)),
                    if (filtro.pagamentoPendente) 1 else 0
                )
            )
        }
        if (quantidadeOnibus > 0) {
            val numeros = listOf<Int?>(null) + (1..quantidadeOnibus) + SEM_ONIBUS
            add(
                FiltroDropdown(
                    "Ônibus",
                    numeros.map { n ->
                        when (n) {
                            null -> "Todos"
                            SEM_ONIBUS -> "Sem ônibus"
                            else -> "Ônibus $n"
                        } to filtro.copy(onibus = n)
                    },
                    numeros.indexOf(filtro.onibus).coerceAtLeast(0)
                )
            )
        }
        if (temCozinha(evento.tipo)) {
            add(
                FiltroDropdown(
                    "Cuidados",
                    listOf("Todos" to filtro.copy(comRestricao = false), "Com restrição" to filtro.copy(comRestricao = true)),
                    if (filtro.comRestricao) 1 else 0
                )
            )
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        item(key = "filtros") {
            // Mesmo padrão de Presenças: busca sempre visível e a seta abre os filtros em dropdowns
            // Embaixo menos que em cima: o ListItem já tem 8dp de respiro no topo
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CampoBuscaCompacto(
                        busca = filtro.busca,
                        onBusca = { onFiltrar(filtro.copy(busca = it)) },
                        placeholder = "Filtrar por nome",
                        modifier = Modifier.weight(1f)
                    )
                    BotaoExpandirFiltros(
                        aberto = filtrosAbertos,
                        filtroAtivo = dropdowns.any { it.selecionado != 0 },
                        onClick = { filtrosAbertos = !filtrosAbertos }
                    )
                }
                AnimatedVisibility(visible = filtrosAbertos) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dropdowns.chunked(2).forEach { par ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                par.forEach { dropdown ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        TituloFiltro(dropdown.titulo)
                                        DropdownFiltroCompacto(
                                            opcoes = dropdown.opcoes.indices.toList(),
                                            selecionado = dropdown.selecionado,
                                            rotulo = { dropdown.opcoes[it].first },
                                            contagem = { contar(dropdown.opcoes[it].second) },
                                            onSelecionar = { onFiltrar(dropdown.opcoes[it].second) },
                                            modifier = Modifier.fillMaxWidth(),
                                            preencherLargura = true
                                        )
                                    }
                                }
                                if (par.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        items(lista, key = { it.inscricao.inscricaoId }) { participante ->
            val onibus = onibusDe(participante.inscricao, quantidadeOnibus)
            ListItem(
                headlineContent = { Text(participante.nome) },
                supportingContent = {
                    val pagamento = situacoes[participante.inscricao.inscricaoId]?.rotulo
                    Text(
                        listOfNotNull(participante.tipoRotulo, onibus?.let { "Ônibus $it" }, pagamento)
                            .joinToString(" · ")
                    )
                },
                // Ícone de restrição e, na ponta, o checkbox de presença (desistente não tem)
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (participante.temRestricao) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = "Tem restrição ou necessidade especial",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        if (!participante.inscricao.desistiu) {
                            Checkbox(
                                checked = participante.inscricao.presente,
                                onCheckedChange = { onMarcarPresenca(participante, it) },
                                modifier = Modifier.semantics { contentDescription = "Presente: ${participante.nome}" }
                            )
                        }
                    }
                },
                modifier = Modifier.clickable { onAbrir(participante) }
            )
        }
    }
}

/** Um dropdown de filtro da aba de inscritos: cada opção leva ao filtro resultante. */
private class FiltroDropdown(
    val titulo: String,
    val opcoes: List<Pair<String, FiltroInscritos>>,
    val selecionado: Int
)
