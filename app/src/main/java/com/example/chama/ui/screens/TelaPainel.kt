package com.example.chama.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.PreferenciasApp
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Genero
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.common.detalhescrismando.DetalhesCrismandoContainer
import com.example.chama.ui.components.painel.calcularFaltasPorCrismando
import com.example.chama.ui.components.painel.calcularMetricasGerais
import com.example.chama.ui.components.painel.encontrosAteHoje
import com.example.chama.ui.components.painel.proximosAniversariantes
import com.example.chama.ui.components.painel.CardCrismandosPorFaltas
import com.example.chama.ui.components.painel.CardPerfilTurma
import com.example.chama.ui.components.painel.CardFrequenciaGeral
import com.example.chama.ui.components.painel.CardGraficoSacramentos
import androidx.compose.material3.MaterialTheme
import com.example.chama.ui.components.painel.CardProximosAniversarios
import com.example.chama.ui.components.painel.CardAlertasPainel
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.components.financeiro.CardCaixasFinanceiro
import com.example.chama.ui.components.financeiro.CardSaldoFinanceiro
import com.example.chama.ui.components.financeiro.saldoPorCaixa
import com.example.chama.ui.components.financeiro.saldoPorConta
import com.example.chama.ui.components.financeiro.totaisFinanceiros
import com.example.chama.ui.components.painel.CardAlerta
import com.example.chama.ui.components.painel.LinhaAlertaPainel
import com.example.chama.ui.components.painel.textoAlertaDevolucao
import com.example.chama.ui.components.painel.CardFrequenciaEquipe
import com.example.chama.ui.components.painel.CardPresencaEquipePorEncontro
import com.example.chama.ui.components.painel.CardResumoRifasPainel
import com.example.chama.ui.components.painel.calcularAlertas
import com.example.chama.ui.components.painel.calcularFrequenciaEquipe
import com.example.chama.ui.components.painel.resumoRifasPainel
import com.example.chama.ui.components.colaboradores.DetalhesColaboradorContainer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Alignment
import com.example.chama.ui.components.painel.TextoSemDadosPainel

data class CrismandoFaltasInfo(
    val crismando: Crismando,
    val totalFaltas: Int,
    val totalPresentes: Int,
    val porcentagemPresenca: Float
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TelaPainelGerencial(
    viewModel: MainViewModel,
    financeiroViewModel: FinanceiroViewModel,
    crismandoIdInicial: Long? = null,
    limiteFaltasAlerta: Int = PreferenciasApp.LIMITE_FALTAS_PADRAO,
    onIrParaRifas: (StatusBloco?, FiltroDevolucao?) -> Unit = { _, _ -> },
    onIrParaLancamentos: () -> Unit = {},
    onIrParaCadastrosFinanceiros: () -> Unit = {},
    onVoltar: () -> Unit = {}
) {
    val crismandos by viewModel.listaCrismandosOriginal.collectAsState()
    val todasPresencas by viewModel.todasPresencas.collectAsState()
    val diasComChamada by viewModel.diasComChamada.collectAsState()
    val listaRifas by viewModel.listaRifas.collectAsState()
    val blocosDevolvidos by viewModel.blocosDevolvidos.collectAsState()
    val colaboradores by viewModel.listaColaboradores.collectAsState()
    val presencasColaboradores by viewModel.todasPresencasColaboradores.collectAsState()
    val contasFinanceiras by financeiroViewModel.contas.collectAsState()
    val caixas by financeiroViewModel.caixas.collectAsState()
    val movimentacoes by financeiroViewModel.movimentacoes.collectAsState()

    var crismandoDetalhes by remember { mutableStateOf<Crismando?>(null) }
    var colaboradorDetalhesId by remember { mutableStateOf<Long?>(null) }

    // Visão ativa: troca pelas abas ou arrastando para o lado. Cada aba guarda a própria rolagem.
    val pagerState = rememberPagerState { VisaoPainel.entries.size }
    val visao = VisaoPainel.entries[pagerState.currentPage]
    val rolagemCrismandos = rememberScrollState()
    val rolagemEquipe = rememberScrollState()
    val rolagemFinanceiro = rememberScrollState()

    // Atalhos do alerta: rolam até o card e aplicam o filtro correspondente
    val scope = rememberCoroutineScope()
    val requesterFaltas = remember { BringIntoViewRequester() }
    val requesterSacramentos = remember { BringIntoViewRequester() }
    var pedidoFiltroFaltas by remember { mutableIntStateOf(0) }
    var pedidoCertidoes by remember { mutableIntStateOf(0) }

    // Abre os detalhes automaticamente se um ID inicial vier da notificação
    LaunchedEffect(crismandos, crismandoIdInicial) {
        if (crismandoIdInicial != null && crismandoDetalhes == null) {
            crismandos.find { it.crismandoId == crismandoIdInicial }?.let {
                crismandoDetalhes = it
            }
        }
    }

    BackHandler(enabled = crismandoDetalhes != null || colaboradorDetalhesId != null) {
        if (crismandoDetalhes != null) crismandoDetalhes = null else colaboradorDetalhesId = null
    }

    val totalCrismandos = crismandos.size
    val dataDeHoje = viewModel.dataDeHoje

    val datasAteHoje = remember(diasComChamada, dataDeHoje) {
        encontrosAteHoje(diasComChamada, dataDeHoje)
    }
    val metricasGerais = remember(todasPresencas, datasAteHoje, totalCrismandos) {
        calcularMetricasGerais(totalCrismandos, todasPresencas, datasAteHoje)
    }
    val listaCrismandosComFaltas = remember(crismandos, todasPresencas, datasAteHoje) {
        calcularFaltasPorCrismando(crismandos, todasPresencas, datasAteHoje)
    }
    val totalMeninos = remember(crismandos) { crismandos.count { it.genero == Genero.MASCULINO } }
    val totalMeninas = remember(crismandos) { crismandos.count { it.genero == Genero.FEMININO } }
    val aniversariantes = remember(crismandos, dataDeHoje) {
        proximosAniversariantes(crismandos, dataDeHoje)
    }
    val alertas = remember(listaCrismandosComFaltas, crismandos, limiteFaltasAlerta) {
        calcularAlertas(listaCrismandosComFaltas, crismandos, limiteFaltasAlerta)
    }
    val resumoRifas = remember(listaRifas, blocosDevolvidos) {
        resumoRifasPainel(listaRifas, blocosDevolvidos)
    }
    val saldosPorConta = remember(movimentacoes) { saldoPorConta(movimentacoes) }
    val saldosPorCaixa = remember(movimentacoes) { saldoPorCaixa(movimentacoes) }
    val totaisFinanceiros = remember(movimentacoes) { totaisFinanceiros(movimentacoes) }
    val frequenciaEquipe = remember(colaboradores, presencasColaboradores, datasAteHoje) {
        calcularFrequenciaEquipe(colaboradores, presencasColaboradores, datasAteHoje)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Painel Gerencial", fontWeight = FontWeight.Bold)
                        // Resumo discreto só na visão de crismandos
                        if (visao == VisaoPainel.CRISMANDOS) {
                            Text(
                                text = resumoTituloPainel(totalCrismandos, metricasGerais.encontros),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // O indicador acompanha o arraste (targetPage) em vez de esperar o fim da animação
                PrimaryTabRow(selectedTabIndex = pagerState.targetPage) {
                    VisaoPainel.entries.forEach { opcao ->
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
                    val visaoDaPagina = VisaoPainel.entries[pagina]
                    val rolagem = when (visaoDaPagina) {
                        VisaoPainel.CRISMANDOS -> rolagemCrismandos
                        VisaoPainel.EQUIPE -> rolagemEquipe
                        VisaoPainel.FINANCEIRO -> rolagemFinanceiro
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rolagem)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (visaoDaPagina) {
                            VisaoPainel.CRISMANDOS -> {
                                CardAlertasPainel(
                                    alertas = alertas,
                                    onVerFaltas = {
                                        pedidoFiltroFaltas++
                                        scope.launch { requesterFaltas.bringIntoView() }
                                    },
                                    onVerCertidoes = {
                                        pedidoCertidoes++
                                        scope.launch { requesterSacramentos.bringIntoView() }
                                    }
                                )

                                CardFrequenciaGeral(
                                    porcentagemGeral = metricasGerais.porcentagemPresenca,
                                    mediaFaltasPorEncontro = metricasGerais.mediaFaltasPorEncontro,
                                    encontrosDisponiveis = datasAteHoje,
                                    todasPresencas = todasPresencas,
                                    totalCrismandos = totalCrismandos
                                )

                                CardCrismandosPorFaltas(
                                    lista = listaCrismandosComFaltas,
                                    onCrismandoClick = { crismandoDetalhes = it },
                                    modifier = Modifier.bringIntoViewRequester(requesterFaltas),
                                    pedidoFiltroAlerta = pedidoFiltroFaltas,
                                    limiteFaltasAlerta = limiteFaltasAlerta
                                )

                                CardPerfilTurma(
                                    crismandos = crismandos,
                                    hoje = dataDeHoje,
                                    totalMeninos = totalMeninos,
                                    totalMeninas = totalMeninas,
                                    onCrismandoClick = { crismandoDetalhes = it }
                                )

                                CardGraficoSacramentos(
                                    crismandos = crismandos,
                                    modifier = Modifier.bringIntoViewRequester(requesterSacramentos),
                                    corDestaque = Color(0xFF9B8800),
                                    onCrismandoClick = { crismandoDetalhes = it },
                                    pedidoCertidoesPendentes = pedidoCertidoes
                                )

                                CardProximosAniversarios(
                                    lista = aniversariantes,
                                    onCrismandoClick = { crismandoDetalhes = it }
                                )
                            }

                            VisaoPainel.EQUIPE -> {
                                if (frequenciaEquipe.pessoas.isEmpty()) {
                                    TextoSemDadosPainel("Nenhum colaborador cadastrado.")
                                }
                                CardFrequenciaEquipe(
                                    frequencia = frequenciaEquipe,
                                    onColaboradorClick = { colaboradorDetalhesId = it.colaboradorId }
                                )

                                CardPresencaEquipePorEncontro(
                                    totalColaboradores = colaboradores.size,
                                    presencas = presencasColaboradores,
                                    encontros = datasAteHoje
                                )
                            }

                            VisaoPainel.FINANCEIRO -> {
                                CardAlerta(
                                    linhas = listOfNotNull(
                                        textoAlertaDevolucao(resumoRifas.blocosADevolver)?.let { texto ->
                                            LinhaAlertaPainel(texto) { onIrParaRifas(null, FiltroDevolucao.A_DEVOLVER) }
                                        }
                                    )
                                )
                                CardSaldoFinanceiro(
                                    contas = contasFinanceiras,
                                    saldos = saldosPorConta,
                                    totais = totaisFinanceiros,
                                    onAbrirLancamentos = onIrParaLancamentos
                                )
                                CardCaixasFinanceiro(
                                    caixas = caixas,
                                    saldos = saldosPorCaixa,
                                    onGerenciar = onIrParaCadastrosFinanceiros
                                )
                                if (resumoRifas.totalBlocos == 0) {
                                    TextoSemDadosPainel("Nenhum bloco de rifa cadastrado.")
                                }
                                CardResumoRifasPainel(
                                    resumo = resumoRifas,
                                    onAbrirRifas = onIrParaRifas
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = colaboradorDetalhesId != null,
                enter = scaleIn(initialScale = 0.85f) + fadeIn(),
                exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                colaboradorDetalhesId?.let { id ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        DetalhesColaboradorContainer(
                            colaboradorId = id,
                            viewModel = viewModel,
                            onFechar = { colaboradorDetalhesId = null }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = crismandoDetalhes != null,
                enter = scaleIn(initialScale = 0.85f) + fadeIn(),
                exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                crismandoDetalhes?.let { crismando ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        DetalhesCrismandoContainer(
                            crismando = crismando,
                            viewModel = viewModel,
                            onFechar = { crismandoDetalhes = null }
                        )
                    }
                }
            }
        }
    }
}

/** Visões do Painel; Financeiro reúne saldos, caixas e rifas. */
enum class VisaoPainel(val rotulo: String) {
    CRISMANDOS("Crismandos"),
    EQUIPE("Equipe"),
    FINANCEIRO("Financeiro")
}

/** "32 crismandos · 8 encontros" (singular quando for 1). */
internal fun resumoTituloPainel(crismandos: Int, encontros: Int): String {
    val c = if (crismandos == 1) "1 crismando" else "$crismandos crismandos"
    val e = if (encontros == 1) "1 encontro" else "$encontros encontros"
    return "$c · $e"
}
