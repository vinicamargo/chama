package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.YearMonth
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.chama.ui.components.financeiro.DialogMotivoCancelamento
import com.example.chama.domain.financeiro.ResumoTransferencia
import com.example.chama.domain.financeiro.resumirTransferencia
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.RifasViewModel
import com.example.chama.ui.components.financeiro.CardCaixasFinanceiro
import com.example.chama.ui.components.financeiro.CardSaldoFinanceiro
import com.example.chama.ui.components.financeiro.SheetLancamento
import com.example.chama.domain.financeiro.agruparPorMes
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.financeiro.rotuloMes
import com.example.chama.domain.financeiro.saldoPorCaixa
import com.example.chama.domain.financeiro.saldoPorCaixaEConta
import com.example.chama.domain.financeiro.saldoPorConta
import com.example.chama.domain.financeiro.totaisFinanceiros
import com.example.chama.domain.financeiro.validas
import com.example.chama.ui.components.painel.CardAlerta
import com.example.chama.ui.components.painel.CardResumoRifasPainel
import com.example.chama.ui.components.painel.LinhaAlertaPainel
import com.example.chama.ui.components.painel.TextoSemDadosPainel
import com.example.chama.domain.painel.resumoRifasPainel
import com.example.chama.domain.painel.textoAlertaDevolucao
import com.example.chama.domain.rifas.FiltroDevolucao
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.utils.diaMes
import com.example.chama.utils.diaMesAno
import com.example.chama.ui.theme.sucesso
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/** Abas do Financeiro; arrastar para o lado também troca. */
enum class VisaoFinanceiro(val rotulo: String) {
    MOVIMENTACOES("Movimentações"),
    RIFAS("Rifas")
}

/**
 * Área do financeiro: saldos, caixas e o histórico de lançamentos (com o formulário para lançar,
 * editar e cancelar), e o resumo das rifas, que leva à tela de gestão dos blocos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaFinanceiro(
    viewModel: FinanceiroViewModel,
    rifasViewModel: RifasViewModel,
    onIrParaRifas: (StatusBloco?, FiltroDevolucao?) -> Unit,
    onIrParaCadastros: () -> Unit,
    onAbrirCaixa: (Long) -> Unit,
    onVoltar: () -> Unit
) {
    val movimentacoes by viewModel.movimentacoes.collectAsStateWithLifecycle()
    val contas by viewModel.contas.collectAsStateWithLifecycle()
    val caixas by viewModel.caixas.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val listaRifas by rifasViewModel.listaRifas.collectAsStateWithLifecycle()
    val blocosDevolvidos by rifasViewModel.blocosDevolvidos.collectAsStateWithLifecycle()
    val hoje = rifasViewModel.dataDeHoje

    val saldosPorConta = remember(movimentacoes) { saldoPorConta(movimentacoes) }
    val saldosPorCaixa = remember(movimentacoes) { saldoPorCaixa(movimentacoes) }
    val saldosPorCaixaEConta = remember(movimentacoes) { saldoPorCaixaEConta(movimentacoes) }
    val totais = remember(movimentacoes) { totaisFinanceiros(movimentacoes) }
    val resumoRifas = remember(listaRifas, blocosDevolvidos) { resumoRifasPainel(listaRifas, blocosDevolvidos) }

    val pagerState = rememberPagerState { VisaoFinanceiro.entries.size }
    val scope = rememberCoroutineScope()

    // Formulário aberto para um lançamento novo ou para editar um existente
    var emEdicao by remember { mutableStateOf<Movimentacao?>(null) }
    var novo by remember { mutableStateOf(false) }
    var transferenciaAberta by remember { mutableStateOf<List<Movimentacao>?>(null) }
    var menuAberto by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Financeiro", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { menuAberto = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                        DropdownMenuItem(
                            text = { Text("Caixas e contas") },
                            onClick = {
                                menuAberto = false
                                onIrParaCadastros()
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // Lançar só faz sentido na aba de movimentações
            if (pagerState.targetPage == VisaoFinanceiro.MOVIMENTACOES.ordinal) {
                ExtendedFloatingActionButton(
                    onClick = { novo = true },
                    // O Material esconde o texto do botão dos leitores de tela; o nome vai no ícone
                    icon = { Icon(Icons.Default.Add, contentDescription = "Lançar") },
                    text = { Text("Lançar") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = pagerState.targetPage) {
                VisaoFinanceiro.entries.forEach { opcao ->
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
                when (VisaoFinanceiro.entries[pagina]) {
                    VisaoFinanceiro.MOVIMENTACOES -> AbaMovimentacoes(
                        movimentacoes = movimentacoes,
                        nomeConta = remember(contas) { contas.associate { it.contaId to it.nome } },
                        nomeCaixa = remember(caixas) { caixas.associate { it.caixaId to it.nome } },
                        nomeCategoria = remember(categorias) { categorias.associate { it.categoriaId to it.nome } },
                        cabecalho = {
                            CardSaldoFinanceiro(contas = contas, saldos = saldosPorConta, totais = totais)
                            CardCaixasFinanceiro(
                                caixas = caixas,
                                saldos = saldosPorCaixa,
                                onAbrirCaixa = onAbrirCaixa
                            )
                        },
                        onEditar = { emEdicao = it },
                        onAbrirTransferencia = { transferenciaAberta = it }
                    )

                    VisaoFinanceiro.RIFAS -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CardAlerta(
                            linhas = listOfNotNull(
                                textoAlertaDevolucao(resumoRifas.blocosADevolver)?.let { texto ->
                                    LinhaAlertaPainel(texto) { onIrParaRifas(null, FiltroDevolucao.A_DEVOLVER) }
                                }
                            )
                        )
                        if (resumoRifas.totalBlocos == 0) {
                            // Sem blocos o resumo some: a tela de rifas é onde eles são criados
                            TextoSemDadosPainel("Nenhum bloco de rifa cadastrado.")
                            Button(onClick = { onIrParaRifas(null, null) }) { Text("Abrir rifas") }
                        }
                        CardResumoRifasPainel(resumo = resumoRifas, onAbrirRifas = onIrParaRifas)
                    }
                }
            }
        }
    }

    transferenciaAberta?.let { grupo ->
        DialogTransferencia(
            grupo = grupo,
            nomeConta = contas.associate { it.contaId to it.nome },
            nomeCaixa = caixas.associate { it.caixaId to it.nome },
            onCancelar = { motivo ->
                viewModel.cancelarMovimentacao(grupo.first().movimentacaoId, motivo)
                transferenciaAberta = null
            },
            onFechar = { transferenciaAberta = null }
        )
    }

    if (novo || emEdicao != null) {
        val original = emEdicao
        SheetLancamento(
            original = original,
            hoje = hoje,
            contas = contas,
            caixas = caixas,
            categorias = categorias,
            saldos = saldosPorCaixaEConta,
            onSalvar = {
                viewModel.salvarMovimentacao(it)
                novo = false
                emEdicao = null
            },
            onSalvarTransferencia = {
                viewModel.salvarTransferencia(it, hoje)
                novo = false
            },
            onAdicionarCategoria = viewModel::adicionarCategoria,
            onCancelarLancamento = { motivo ->
                original?.let { viewModel.cancelarMovimentacao(it.movimentacaoId, motivo) }
                emEdicao = null
            },
            onFechar = {
                novo = false
                emEdicao = null
            }
        )
    }
}

@Composable
private fun DialogTransferencia(
    grupo: List<Movimentacao>,
    nomeConta: Map<Long, String>,
    nomeCaixa: Map<Long, String>,
    onCancelar: (motivo: String) -> Unit,
    onFechar: () -> Unit
) {
    val resumo = resumirTransferencia(grupo, nomeConta, nomeCaixa)
    val primeira = grupo.minBy { it.movimentacaoId }
    var pedindoMotivo by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(resumo.titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatarReais(resumo.valorCentavos), style = MaterialTheme.typography.titleLarge)
                Text(resumo.trajeto)
                Text(diaMesAno(primeira.data))
                primeira.observacao?.let { Text(it) }
                if (primeira.cancelada) {
                    Text("Excluída: ${primeira.motivoCancelamento.orEmpty()}", color = MaterialTheme.colorScheme.error)
                } else {
                    Text(
                        "Transferência não é editada: para corrigir, exclua e lance de novo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onFechar) { Text("Fechar") } },
        dismissButton = if (primeira.cancelada) null else {
            { TextButton(onClick = { pedindoMotivo = true }) { Text("Excluir") } }
        }
    )
    if (pedindoMotivo) {
        DialogMotivoCancelamento(
            onConfirmar = { motivo ->
                pedindoMotivo = false
                onCancelar(motivo)
            },
            onFechar = { pedindoMotivo = false }
        )
    }
}

@Composable
private fun AbaMovimentacoes(
    movimentacoes: List<Movimentacao>,
    nomeConta: Map<Long, String>,
    nomeCaixa: Map<Long, String>,
    nomeCategoria: Map<Long, String>,
    cabecalho: @Composable () -> Unit,
    onEditar: (Movimentacao) -> Unit,
    onAbrirTransferencia: (List<Movimentacao>) -> Unit
) {
    // Transferência aparece uma vez só, na linha da primeira movimentação do grupo
    val grupos = remember(movimentacoes) {
        movimentacoes.filter { it.transferenciaId != null }.groupBy { it.transferenciaId!! }
    }
    val meses = remember(movimentacoes, grupos) {
        agruparPorMes(movimentacoes.filter { m ->
            m.transferenciaId == null || grupos.getValue(m.transferenciaId).minOf { it.movimentacaoId } == m.movimentacaoId
        })
    }
    // Um mês por vez; abre no mais recente com lançamento. Guardado como texto (yyyy-MM) para sobreviver à rotação.
    var mesSelecionado by rememberSaveable { mutableStateOf<String?>(null) }
    val mesExibido = meses.firstOrNull { it.first.toString() == mesSelecionado } ?: meses.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item(key = "cabecalho") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) { cabecalho() }
        }
        if (movimentacoes.isEmpty()) {
            item {
                Text(
                    "Nenhum lançamento ainda. Toque em Lançar para registrar a primeira entrada ou saída.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
        }
        mesExibido?.let { (mes, lista) ->
            item(key = "filtro-mes") {
                FiltroMes(
                    meses = meses.map { it.first },
                    selecionado = mes,
                    onSelecionar = { mesSelecionado = it.toString() }
                )
            }
            item(key = "mes-$mes") {
                CabecalhoMes("Resultado do mês", lista)
            }
            items(lista, key = { it.movimentacaoId }) { m ->
                val grupo = m.transferenciaId?.let { grupos[it] }
                if (grupo != null) {
                    LinhaTransferencia(
                        m = m,
                        resumo = resumirTransferencia(grupo, nomeConta, nomeCaixa),
                        onClick = { onAbrirTransferencia(grupo) }
                    )
                    return@items
                }
                LinhaLancamento(
                    m = m,
                    titulo = m.categoriaId?.let { nomeCategoria[it] } ?: m.descricao ?: m.tipo.rotulo,
                    detalhe = listOfNotNull(
                        diaMes(m.data),
                        nomeConta[m.contaId],
                        m.caixaId?.let { nomeCaixa[it] }
                    ).joinToString(" · "),
                    onClick = { onEditar(m) }
                )
            }
        }
    }
}

/** Só os meses que têm lançamento, do mais recente ao mais antigo, com setas para o vizinho. */
@Composable
private fun FiltroMes(meses: List<YearMonth>, selecionado: YearMonth, onSelecionar: (YearMonth) -> Unit) {
    val i = meses.indexOf(selecionado)
    var aberto by remember { mutableStateOf(false) }
    // Setas e o mês no meio, sem borda; tocar no mês abre a lista dos meses com lançamento
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onSelecionar(meses[i + 1]) }, enabled = i < meses.lastIndex) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mês anterior")
        }
        Box {
            TextButton(onClick = { aberto = true }) {
                Text(rotuloMes(selecionado), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Escolher mês")
            }
            DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                meses.forEach { mes ->
                    DropdownMenuItem(
                        text = { Text(rotuloMes(mes)) },
                        onClick = {
                            aberto = false
                            onSelecionar(mes)
                        }
                    )
                }
            }
        }
        IconButton(onClick = { onSelecionar(meses[i - 1]) }, enabled = i > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo mês")
        }
    }
}

@Composable
private fun CabecalhoMes(rotulo: String, lista: List<Movimentacao>) {
    val resultado = lista.validas().filter { it.transferenciaId == null }.sumOf {
        if (it.tipo == TipoMovimentacao.ENTRADA) it.valorCentavos else -it.valorCentavos
    }
    ListItem(
        headlineContent = {
            Text(rotulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        },
        trailingContent = {
            Text(
                (if (resultado > 0) "+" else "") + formatarReais(resultado),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
    HorizontalDivider()
}

@Composable
private fun LinhaTransferencia(m: Movimentacao, resumo: ResumoTransferencia, onClick: () -> Unit) {
    val decoracao = if (m.cancelada) TextDecoration.LineThrough else null
    ListItem(
        leadingContent = { Icon(Icons.Default.SwapHoriz, contentDescription = "Transferência") },
        headlineContent = { Text(resumo.titulo, textDecoration = decoracao) },
        supportingContent = {
            Text(
                if (m.cancelada) "Excluída: ${m.motivoCancelamento.orEmpty()}"
                else diaMes(m.data) + " · " + resumo.trajeto,
                color = if (m.cancelada) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Text(
                formatarReais(resumo.valorCentavos),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = decoracao
            )
        },
        modifier = Modifier.clickable(onClickLabel = "Ver transferência", onClick = onClick)
    )
}

@Composable
private fun LinhaLancamento(m: Movimentacao, titulo: String, detalhe: String, onClick: () -> Unit) {
    val entrada = m.tipo == TipoMovimentacao.ENTRADA
    val decoracao = if (m.cancelada) TextDecoration.LineThrough else null
    val corValor = when {
        m.cancelada -> MaterialTheme.colorScheme.onSurfaceVariant
        entrada -> MaterialTheme.colorScheme.sucesso
        else -> MaterialTheme.colorScheme.error
    }
    ListItem(
        headlineContent = { Text(titulo, textDecoration = decoracao) },
        supportingContent = {
            Text(
                if (m.cancelada) "Excluído: ${m.motivoCancelamento.orEmpty()}" else detalhe,
                color = if (m.cancelada) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Text(
                (if (entrada) "+ " else "− ") + formatarReais(m.valorCentavos),
                fontWeight = FontWeight.SemiBold,
                color = corValor,
                textDecoration = decoracao
            )
        },
        modifier = Modifier.clickable(onClickLabel = "Editar lançamento", onClick = onClick)
    )
}
