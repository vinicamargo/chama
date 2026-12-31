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
import com.example.chama.ui.components.painel.CardFrequenciaEquipe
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
    crismandoIdInicial: Long? = null,
    onIrParaRifas: (StatusBloco?, FiltroDevolucao?) -> Unit = { _, _ -> },
    onVoltar: () -> Unit = {}
) {
    val crismandos by viewModel.listaCrismandosOriginal.collectAsState()
    val todasPresencas by viewModel.todasPresencas.collectAsState()
    val diasComChamada by viewModel.diasComChamada.collectAsState()
    val listaRifas by viewModel.listaRifas.collectAsState()
    val blocosDevolvidos by viewModel.blocosDevolvidos.collectAsState()
    val colaboradores by viewModel.listaColaboradores.collectAsState()
    val presencasColaboradores by viewModel.todasPresencasColaboradores.collectAsState()

    var crismandoDetalhes by remember { mutableStateOf<Crismando?>(null) }
    var colaboradorDetalhesId by remember { mutableStateOf<Long?>(null) }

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
    val alertas = remember(listaCrismandosComFaltas, crismandos) {
        calcularAlertas(listaCrismandosComFaltas, crismandos)
    }
    val resumoRifas = remember(listaRifas, blocosDevolvidos) {
        resumoRifasPainel(listaRifas, blocosDevolvidos)
    }
    val frequenciaEquipe = remember(colaboradores, presencasColaboradores, datasAteHoje) {
        calcularFrequenciaEquipe(colaboradores, presencasColaboradores, datasAteHoje)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Painel Gerencial", fontWeight = FontWeight.Bold)
                        // Resumo discreto (substitui o antigo card de cabeçalho)
                        Text(
                            text = resumoTituloPainel(totalCrismandos, metricasGerais.encontros),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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
                    pedidoFiltroAlerta = pedidoFiltroFaltas
                )

                CardFrequenciaEquipe(
                    frequencia = frequenciaEquipe,
                    onColaboradorClick = { colaboradorDetalhesId = it.colaboradorId }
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

                CardResumoRifasPainel(
                    resumo = resumoRifas,
                    onAbrirRifas = onIrParaRifas
                )

                CardProximosAniversarios(
                    lista = aniversariantes,
                    onCrismandoClick = { crismandoDetalhes = it }
                )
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

/** "32 crismandos · 8 encontros" (singular quando for 1). */
internal fun resumoTituloPainel(crismandos: Int, encontros: Int): String {
    val c = if (crismandos == 1) "1 crismando" else "$crismandos crismandos"
    val e = if (encontros == 1) "1 encontro" else "$encontros encontros"
    return "$c · $e"
}
