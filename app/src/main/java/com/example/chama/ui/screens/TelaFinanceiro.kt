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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.financeiro.CardCaixasFinanceiro
import com.example.chama.ui.components.financeiro.CardSaldoFinanceiro
import com.example.chama.ui.components.financeiro.SheetLancamento
import com.example.chama.ui.components.financeiro.agruparPorMes
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.ui.components.financeiro.rotuloMes
import com.example.chama.ui.components.financeiro.saldoPorCaixa
import com.example.chama.ui.components.financeiro.saldoPorConta
import com.example.chama.ui.components.financeiro.totaisFinanceiros
import com.example.chama.ui.components.financeiro.validas
import com.example.chama.ui.components.painel.CardAlerta
import com.example.chama.ui.components.painel.CardResumoRifasPainel
import com.example.chama.ui.components.painel.LinhaAlertaPainel
import com.example.chama.ui.components.painel.TextoSemDadosPainel
import com.example.chama.ui.components.painel.resumoRifasPainel
import com.example.chama.ui.components.painel.textoAlertaDevolucao
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM")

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
    mainViewModel: MainViewModel,
    onIrParaRifas: (StatusBloco?, FiltroDevolucao?) -> Unit,
    onIrParaCadastros: () -> Unit,
    onVoltar: () -> Unit
) {
    val movimentacoes by viewModel.movimentacoes.collectAsState()
    val contas by viewModel.contas.collectAsState()
    val caixas by viewModel.caixas.collectAsState()
    val categorias by viewModel.categorias.collectAsState()
    val listaRifas by mainViewModel.listaRifas.collectAsState()
    val blocosDevolvidos by mainViewModel.blocosDevolvidos.collectAsState()
    val hoje = mainViewModel.dataDeHoje

    val saldosPorConta = remember(movimentacoes) { saldoPorConta(movimentacoes) }
    val saldosPorCaixa = remember(movimentacoes) { saldoPorCaixa(movimentacoes) }
    val totais = remember(movimentacoes) { totaisFinanceiros(movimentacoes) }
    val resumoRifas = remember(listaRifas, blocosDevolvidos) { resumoRifasPainel(listaRifas, blocosDevolvidos) }

    val pagerState = rememberPagerState { VisaoFinanceiro.entries.size }
    val scope = rememberCoroutineScope()

    // Formulário aberto para um lançamento novo ou para editar um existente
    var emEdicao by remember { mutableStateOf<Movimentacao?>(null) }
    var novo by remember { mutableStateOf(false) }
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
                            text = { Text("Caixas, categorias e contas") },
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
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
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
                            CardCaixasFinanceiro(caixas = caixas, saldos = saldosPorCaixa, onGerenciar = onIrParaCadastros)
                        },
                        onEditar = { emEdicao = it }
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

    if (novo || emEdicao != null) {
        val original = emEdicao
        SheetLancamento(
            original = original,
            hoje = hoje,
            contas = contas,
            caixas = caixas,
            categorias = categorias,
            onSalvar = {
                viewModel.salvarMovimentacao(it)
                novo = false
                emEdicao = null
            },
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
private fun AbaMovimentacoes(
    movimentacoes: List<Movimentacao>,
    nomeConta: Map<Long, String>,
    nomeCaixa: Map<Long, String>,
    nomeCategoria: Map<Long, String>,
    cabecalho: @Composable () -> Unit,
    onEditar: (Movimentacao) -> Unit
) {
    val meses = remember(movimentacoes) { agruparPorMes(movimentacoes) }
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
        meses.forEach { (mes, lista) ->
            item(key = "mes-$mes") {
                CabecalhoMes(rotuloMes(mes), lista)
            }
            items(lista, key = { it.movimentacaoId }) { m ->
                LinhaLancamento(
                    m = m,
                    titulo = m.categoriaId?.let { nomeCategoria[it] } ?: m.descricao ?: m.tipo.rotulo,
                    detalhe = listOfNotNull(
                        LocalDate.parse(m.data).format(FORMATO_DIA),
                        nomeConta[m.contaId],
                        m.caixaId?.let { nomeCaixa[it] },
                        m.descricao.takeIf { m.categoriaId != null },
                        m.observacao
                    ).joinToString(" · "),
                    onClick = { onEditar(m) }
                )
            }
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
private fun LinhaLancamento(m: Movimentacao, titulo: String, detalhe: String, onClick: () -> Unit) {
    val entrada = m.tipo == TipoMovimentacao.ENTRADA
    val decoracao = if (m.cancelada) TextDecoration.LineThrough else null
    val corValor = when {
        m.cancelada -> MaterialTheme.colorScheme.onSurfaceVariant
        entrada -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    ListItem(
        headlineContent = { Text(titulo, textDecoration = decoracao) },
        supportingContent = {
            Text(
                if (m.cancelada) "Cancelado: ${m.motivoCancelamento.orEmpty()}" else detalhe,
                color = if (m.cancelada) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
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
