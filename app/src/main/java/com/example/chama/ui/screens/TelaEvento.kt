package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.EventosViewModel
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.eventos.FiltroInscritos
import com.example.chama.ui.components.eventos.FormularioFicha
import com.example.chama.ui.components.eventos.Participante
import com.example.chama.ui.components.eventos.SEM_ONIBUS
import com.example.chama.ui.components.eventos.SecaoPagamento
import com.example.chama.ui.components.eventos.SituacaoPagamento
import com.example.chama.ui.components.eventos.pagamentosDaInscricao
import com.example.chama.ui.components.eventos.situacoesDePagamento
import com.example.chama.ui.components.eventos.SheetEvento
import com.example.chama.ui.components.eventos.SheetInscrever
import com.example.chama.ui.components.eventos.SheetInscricao
import com.example.chama.ui.components.eventos.filtrarParticipantes
import com.example.chama.ui.components.eventos.ocupacaoOnibus
import com.example.chama.ui.components.eventos.onibusDe
import com.example.chama.ui.components.eventos.participantesDoEvento
import com.example.chama.ui.components.eventos.periodoEvento
import com.example.chama.ui.components.eventos.pessoasNaoInscritas
import com.example.chama.ui.components.eventos.rotulo
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Abas de um evento; arrastar para o lado também troca. */
enum class VisaoEvento(val rotulo: String) {
    INSCRITOS("Inscritos"),
    RESUMO("Resumo")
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
    val eventos by viewModel.eventos.collectAsState()
    val todasInscricoes by viewModel.inscricoes.collectAsState()
    val externos by viewModel.externos.collectAsState()
    val pagamentos by viewModel.pagamentos.collectAsState()
    val contas by viewModel.contas.collectAsState()
    val caixas by viewModel.caixas.collectAsState()
    val crismandos by mainViewModel.listaCrismandosOriginal.collectAsState()
    val colaboradores by mainViewModel.listaColaboradores.collectAsState()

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
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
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
                        text = { Text(opcao.rotulo) }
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
                        filtro = filtro,
                        onFiltrar = { filtro = it },
                        onAbrir = { detalheId = it.inscricao.inscricaoId }
                    )
                    VisaoEvento.RESUMO -> AbaResumo(evento, participantes)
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
    onAbrir: (Participante) -> Unit
) {
    val quantidadeOnibus = evento.quantidadeOnibus
    val cobra = evento.valorCentavos != null
    val pendentes = if (cobra) situacoes.filterValues { it.pendente }.keys else null
    val lista = filtrarParticipantes(participantes, filtro, quantidadeOnibus, pendentes)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        item(key = "filtros") {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                OutlinedTextField(
                    value = filtro.busca,
                    onValueChange = { onFiltrar(filtro.copy(busca = it)) },
                    placeholder = { Text("Buscar por nome") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    FilterChip(
                        selected = filtro.comRestricao,
                        onClick = { onFiltrar(filtro.copy(comRestricao = !filtro.comRestricao)) },
                        label = { Text("Com restrição") }
                    )
                    if (cobra) {
                        FilterChip(
                            selected = filtro.pagamentoPendente,
                            onClick = { onFiltrar(filtro.copy(pagamentoPendente = !filtro.pagamentoPendente)) },
                            label = { Text("Pagamento pendente") }
                        )
                    }
                    if (quantidadeOnibus > 0) {
                        ((1..quantidadeOnibus).toList() + SEM_ONIBUS).forEach { numero ->
                            FilterChip(
                                selected = filtro.onibus == numero,
                                onClick = { onFiltrar(filtro.copy(onibus = numero.takeIf { filtro.onibus != it })) },
                                label = { Text(if (numero == SEM_ONIBUS) "Sem ônibus" else "Ônibus $numero") }
                            )
                        }
                    }
                    FilterChip(
                        selected = filtro.desistentes,
                        onClick = { onFiltrar(filtro.copy(desistentes = !filtro.desistentes)) },
                        label = { Text("Desistentes") }
                    )
                }
                Text(
                    if (lista.size == 1) "1 pessoa" else "${lista.size} pessoas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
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
                trailingContent = if (participante.temRestricao) {
                    {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = "Tem restrição ou necessidade especial",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else null,
                modifier = Modifier.clickable { onAbrir(participante) }
            )
        }
    }
}

/** Contagens de quem vai. */
@Composable
private fun AbaResumo(evento: Evento, participantes: List<Participante>) {
    val vao = participantes.filter { !it.inscricao.desistiu }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            listOfNotNull(evento.tipo.rotulo, periodoEvento(evento), evento.local).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CardContagem(
            titulo = "Inscritos: ${vao.size}",
            linhas = TipoParticipante.entries.map { tipo ->
                tipo.rotulo to vao.count { it.inscricao.tipo == tipo }.toString()
            } + listOf(
                "Com restrição" to vao.count { it.temRestricao }.toString(),
                "Desistentes" to (participantes.size - vao.size).toString()
            )
        )
        if (evento.quantidadeOnibus > 0) {
            CardContagem(
                titulo = "Ônibus",
                linhas = ocupacaoOnibus(vao.map { it.inscricao }, evento.quantidadeOnibus).map { (numero, ocupados) ->
                    "Ônibus $numero" to listOfNotNull(ocupados, evento.lugaresPorOnibus).joinToString("/")
                } + ("Sem ônibus" to vao.count { onibusDe(it.inscricao, evento.quantidadeOnibus) == null }.toString())
            )
        }
    }
}

@Composable
private fun CardContagem(titulo: String, linhas: List<Pair<String, String>>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            linhas.forEach { (rotulo, valor) ->
                Row {
                    Text(rotulo, modifier = Modifier.weight(1f))
                    Text(valor, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
