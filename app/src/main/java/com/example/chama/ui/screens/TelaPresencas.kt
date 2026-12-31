package com.example.chama.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.chama.FiltroPresenca
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import com.example.chama.data.entity.Colaborador
import com.example.chama.ui.components.colaboradores.DetalhesColaboradorContainer
import com.example.chama.ui.components.colaboradores.DialogColaborador
import com.example.chama.ui.components.presencas.CardPresencaPessoa
import com.example.chama.utils.ModoPresenca
import kotlinx.coroutines.launch
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.common.detalhescrismando.DetalhesCrismandoContainer
import com.example.chama.ui.components.presencas.sheet.BottomSheetAlternaPresenca
import com.example.chama.ui.components.presencas.CardPresencaCrismando
import com.example.chama.ui.components.presencas.dialog.DialogNovoCrismando
import com.example.chama.ui.components.presencas.FilterSelecaoData
import com.example.chama.ui.components.presencas.FilterPresencaAndExport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaListasPresencas(viewModel: MainViewModel) {
    val listaCrismandosFiltrada by viewModel.listaCrismandosFiltrada.collectAsState()
    val presencas by viewModel.presencasDoDia.collectAsState()
    val textoBusca by viewModel.filtroNomeSelecionado
    val crismandoSelecionado by viewModel.crismandoSelecionado
    val dataFiltrada by viewModel.diaSelecionado.collectAsState()
    val modoPresenca by viewModel.modoPresenca
    val listaColaboradoresFiltrada by viewModel.listaColaboradoresFiltrada.collectAsState()
    val presencasColaboradores by viewModel.presencasColaboradoresDoDia.collectAsState()
    val totalCrismandos = viewModel.listaCrismandosOriginal.collectAsState().value.size
    val totalColaboradores = viewModel.listaColaboradores.collectAsState().value.size
    val modoColaboradores = modoPresenca == ModoPresenca.COLABORADORES

    var fabExpandido by remember { mutableStateOf(false) }

    var showNovoCrismandoDialog by remember { mutableStateOf(false) }

    var lastPresenteState by remember { mutableStateOf(false) }
    var lastNameState by remember { mutableStateOf<String?>(null) }

    val currentCrismando = crismandoSelecionado
    if (currentCrismando != null) {
        lastPresenteState = presencas.find {
            it.crismandoId == currentCrismando.crismandoId
        }?.status == StatusPresenca.PRESENTE
        lastNameState = currentCrismando.nome
    }

    val statusCrismandoSelecionado = remember(currentCrismando, presencas) {
        presencas.find { it.crismandoId == currentCrismando?.crismandoId }?.status
            ?: StatusPresenca.FALTA
    }

    var crismandoDetalhes by remember { mutableStateOf<Crismando?>(null) }

    // Colaboradores: seleção (sheet de status), detalhes e cadastro
    var colaboradorSelecionado by remember { mutableStateOf<Colaborador?>(null) }
    var colaboradorDetalhesId by remember { mutableStateOf<Long?>(null) }
    var showNovoColaboradorDialog by remember { mutableStateOf(false) }
    val statusPorColaborador = remember(presencasColaboradores) {
        presencasColaboradores.associate { it.colaboradorId to it.status }
    }

    val algumDetalheAberto = crismandoDetalhes != null || colaboradorDetalhesId != null
    val algumaSelecao = crismandoSelecionado != null || colaboradorSelecionado != null

    BackHandler(enabled = algumDetalheAberto || algumaSelecao) {
        when {
            crismandoDetalhes != null -> crismandoDetalhes = null
            colaboradorDetalhesId != null -> colaboradorDetalhesId = null
            crismandoSelecionado != null -> viewModel.selecionarCrismando(null)
            colaboradorSelecionado != null -> colaboradorSelecionado = null
        }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Toque único: alterna entre Presente e Falta, com opção de desfazer.
    // Status especiais (Justificado / Não Inscrito) não são sobrescritos por um toque:
    // nesses casos abre o sheet com as opções completas.
    fun alternarPresencaRapida(
        nome: String,
        statusAtual: StatusPresenca,
        definir: (data: String, status: StatusPresenca) -> Unit,
        abrirOpcoes: () -> Unit
    ) {
        val novoStatus = when (statusAtual) {
            StatusPresenca.PRESENTE -> StatusPresenca.FALTA
            StatusPresenca.FALTA -> StatusPresenca.PRESENTE
            StatusPresenca.JUSTIFICADO,
            StatusPresenca.NAO_INSCRITO -> {
                abrirOpcoes()
                return
            }
        }
        val data = dataFiltrada
        definir(data, novoStatus)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        // Limpa a busca para já digitar o próximo nome (o teclado continua aberto)
        if (textoBusca.isNotEmpty()) viewModel.alterarFiltroNome("")

        scope.launch {
            // Descarta a snackbar anterior para não enfileirar durante a chamada
            snackbarHostState.currentSnackbarData?.dismiss()
            val resultado = snackbarHostState.showSnackbar(
                message = "$nome: ${novoStatus.descricao}",
                actionLabel = "Desfazer",
                duration = SnackbarDuration.Short
            )
            if (resultado == SnackbarResult.ActionPerformed) {
                definir(data, statusAtual)
            }
        }
    }

    fun alternarPresencaRapida(crismando: Crismando, statusAtual: StatusPresenca) = alternarPresencaRapida(
        nome = crismando.nome,
        statusAtual = statusAtual,
        definir = { data, status -> viewModel.definirStatusPresenca(crismando.crismandoId, data, status) },
        abrirOpcoes = { viewModel.selecionarCrismando(crismando) }
    )

    val importCrismandoLauncher = rememberLauncherForActivityResult (
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.importarNovoCrismandoCsv(
                context = context,
                uri = it,
                onSucesso = { },
                onError = { e ->
                    Toast.makeText(context, e.message ?: "Não foi possível importar o crismando", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Presenças")
                        Text(
                            text = if (modoColaboradores) "Colaboradores ($totalColaboradores)"
                            else "Crismandos ($totalCrismandos)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    BotaoAlternarModoPresenca(
                        modo = modoPresenca,
                        onAlterar = {
                            fabExpandido = false
                            colaboradorSelecionado = null
                            viewModel.alterarModoPresenca(it)
                        }
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !algumaSelecao && !algumDetalheAberto,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (fabExpandido && modoColaboradores) {
                        SmallFloatingActionButton(
                            onClick = {
                                showNovoColaboradorDialog = true
                                fabExpandido = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.offset(x = (-4).dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text("Novo colaborador")
                            }
                        }
                    }

                    if (fabExpandido && !modoColaboradores) {
                        // 1. Importar Crismando via CSV
                        SmallFloatingActionButton(
                            onClick = {
                                fabExpandido = false
                                importCrismandoLauncher.launch(
                                    arrayOf("text/csv", "text/comma-separated-values", "*/*")
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.offset(x = (-4).dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text("Importar crismando")
                            }
                        }

                        // 2. Criar Manualmente
                        SmallFloatingActionButton(
                            onClick = {
                                showNovoCrismandoDialog = true
                                fabExpandido = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.offset(x = (-4).dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text("Novo crismando")
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = { fabExpandido = !fabExpandido },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = if (fabExpandido) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(52.dp)
                            .offset(x = (-4).dp)
                    ) {
                        Icon(
                            imageVector = if (fabExpandido) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = "Menu"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Camada 1: Conteúdo Principal da Tela
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FilterSelecaoData(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                FilterPresencaAndExport(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                val presencaMap = remember(presencas) {
                    presencas.associate { it.crismandoId to it.status }
                }

                if (modoColaboradores) {
                    if (listaColaboradoresFiltrada.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (totalColaboradores == 0) "Nenhum colaborador cadastrado. Use o botão + para cadastrar."
                                else "Nenhum colaborador encontrado",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            items(items = listaColaboradoresFiltrada, key = { it.colaboradorId }) { colaborador ->
                                val status = statusPorColaborador[colaborador.colaboradorId] ?: StatusPresenca.FALTA
                                CardPresencaPessoa(
                                    nome = colaborador.nome,
                                    fotoUrl = null,
                                    status = status,
                                    selecionado = colaborador.colaboradorId == colaboradorSelecionado?.colaboradorId,
                                    onClick = {
                                        fabExpandido = false
                                        colaboradorSelecionado = null
                                    },
                                    onDoubleClick = {
                                        fabExpandido = false
                                        if (colaboradorSelecionado != null) {
                                            colaboradorSelecionado = null
                                        } else {
                                            alternarPresencaRapida(
                                                nome = colaborador.nome,
                                                statusAtual = status,
                                                definir = { data, novo ->
                                                    viewModel.definirStatusPresencaColaborador(colaborador.colaboradorId, data, novo)
                                                },
                                                abrirOpcoes = { colaboradorSelecionado = colaborador }
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        fabExpandido = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        colaboradorSelecionado = colaborador
                                    },
                                    onInfoClick = {
                                        colaboradorDetalhesId = colaborador.colaboradorId
                                        fabExpandido = false
                                    }
                                )
                            }
                        }
                    }
                } else if (listaCrismandosFiltrada.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhum crismando encontrado",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(
                            items = listaCrismandosFiltrada,
                            key = { it.crismandoId }
                        ) { crismando ->
                            val statusCrismando = presencaMap[crismando.crismandoId] ?: StatusPresenca.FALTA

                            CardPresencaCrismando(
                                crismando = crismando,
                                status = statusCrismando,
                                selecionado = crismando == crismandoSelecionado,
                                // Toque simples não altera presença (evita marcações acidentais
                                // ao rolar a lista); só fecha o sheet/FAB se estiverem abertos.
                                onClick = {
                                    fabExpandido = false
                                    if (crismandoSelecionado != null) viewModel.selecionarCrismando(null)
                                },
                                onDoubleClick = {
                                    fabExpandido = false
                                    if (crismandoSelecionado != null) {
                                        // Com o sheet aberto, o gesto só fecha o sheet
                                        viewModel.selecionarCrismando(null)
                                    } else {
                                        alternarPresencaRapida(crismando, statusCrismando)
                                    }
                                },
                                onLongClick = {
                                    fabExpandido = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.selecionarCrismando(crismando)
                                },
                                onInfoClick = {
                                    crismandoDetalhes = crismando
                                    fabExpandido = false
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = crismandoSelecionado != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                BottomSheetAlternaPresenca(
                    statusAtual = statusCrismandoSelecionado,
                    nome = lastNameState,
                    onEscolherStatus = { novoStatus ->
                        currentCrismando?.let {
                            viewModel.definirStatusPresenca(it.crismandoId, dataFiltrada, novoStatus)
                            viewModel.selecionarCrismando(null)
                            viewModel.alterarFiltroPresenca(FiltroPresenca.TODOS)
                            if (textoBusca.isNotEmpty()) viewModel.alterarFiltroNome("")
                        }
                    },
                    onCancelar = { viewModel.selecionarCrismando(null) }
                )
            }

            AnimatedVisibility(
                visible = colaboradorSelecionado != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                // Guarda o último selecionado para a animação de saída não ficar vazia
                var ultimoColaborador by remember { mutableStateOf<Colaborador?>(null) }
                colaboradorSelecionado?.let { ultimoColaborador = it }
                BottomSheetAlternaPresenca(
                    statusAtual = ultimoColaborador?.let { statusPorColaborador[it.colaboradorId] } ?: StatusPresenca.FALTA,
                    nome = ultimoColaborador?.nome,
                    onEscolherStatus = { novoStatus ->
                        colaboradorSelecionado?.let {
                            viewModel.definirStatusPresencaColaborador(it.colaboradorId, dataFiltrada, novoStatus)
                            colaboradorSelecionado = null
                            viewModel.alterarFiltroPresenca(FiltroPresenca.TODOS)
                            if (textoBusca.isNotEmpty()) viewModel.alterarFiltroNome("")
                        }
                    },
                    onCancelar = { colaboradorSelecionado = null }
                )
            }

            AnimatedVisibility(
                visible = colaboradorDetalhesId != null,
                enter = scaleIn(initialScale = 0.85f) + fadeIn(),
                exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                var ultimoId by remember { mutableStateOf<Long?>(null) }
                colaboradorDetalhesId?.let { ultimoId = it }
                ultimoId?.let { id ->
                    DetalhesColaboradorContainer(
                        colaboradorId = id,
                        viewModel = viewModel,
                        onFechar = { colaboradorDetalhesId = null }
                    )
                }
            }

            AnimatedVisibility(
                visible = crismandoDetalhes != null,
                enter = scaleIn(initialScale = 0.85f) + fadeIn(),
                exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                crismandoDetalhes?.let { crismando ->
                    DetalhesCrismandoContainer(
                        crismando = crismando,
                        listaCrismandos = listaCrismandosFiltrada,
                        viewModel = viewModel,
                        onFechar = { crismandoDetalhes = null }
                    )
                }
            }
        }

        if (showNovoColaboradorDialog) {
            DialogColaborador(
                colaborador = Colaborador(nome = ""),
                onDismiss = { showNovoColaboradorDialog = false },
                onSalvar = {
                    viewModel.salvarColaborador(it)
                    showNovoColaboradorDialog = false
                }
            )
        }

        if (showNovoCrismandoDialog) {
            DialogNovoCrismando(
                crismandoParaEditar = null,
                onSalvar = { novoCrismando, onResultado ->
                    viewModel.registrarCrismando(
                        novoCrismando,
                        onSucesso = { onResultado(null) },
                        onErro = { mensagem -> onResultado(mensagem) }
                    )
                },
                onDismiss = { showNovoCrismandoDialog = false }
            )
        }
    }
}

/**
 * Botão discreto da barra superior que alterna a lista entre crismandos e colaboradores.
 * Mostra o ícone do modo *disponível* (o outro): capelo para crismandos, apresentador
 * para colaboradores.
 */
@Composable
private fun BotaoAlternarModoPresenca(
    modo: ModoPresenca,
    onAlterar: (ModoPresenca) -> Unit
) {
    val proximo = if (modo == ModoPresenca.CRISMANDOS) ModoPresenca.COLABORADORES else ModoPresenca.CRISMANDOS
    IconButton(onClick = { onAlterar(proximo) }) {
        AnimatedContent(targetState = proximo, label = "iconeModoPresenca") { alvo ->
            if (alvo == ModoPresenca.COLABORADORES) {
                Icon(Icons.Default.CoPresent, contentDescription = "Ver presenças dos colaboradores")
            } else {
                Icon(Icons.Default.School, contentDescription = "Ver presenças dos crismandos")
            }
        }
    }
}

