package com.example.chama.ui.screens

import android.widget.Toast
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Rifa
import com.example.chama.ui.RifasViewModel
import com.example.chama.ui.components.rifas.DialogConfirmarExclusaoBlocosEmUso
import com.example.chama.ui.components.rifas.DialogExcluirUltimosBlocos
import com.example.chama.ui.components.rifas.DialogInserirBlocosEmLote
import com.example.chama.ui.components.rifas.DialogPagamentoBloco
import com.example.chama.ui.components.rifas.sheet.ListaVendedoresSheet
import com.example.chama.ui.components.rifas.sheet.MenuSheet
import com.example.chama.domain.rifas.FiltroDevolucao
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.domain.rifas.blocoAtendeDevolucao
import com.example.chama.domain.rifas.blocoCorrespondeBusca
import com.example.chama.domain.rifas.mensagemFalhaVinculo
import com.example.chama.domain.rifas.statusDoBloco
import com.example.chama.ui.components.rifas.BlocoGridItem
import com.example.chama.ui.components.rifas.DialogNovoVendedorExterno
import com.example.chama.ui.components.rifas.EstadoVazioRifas
import com.example.chama.ui.components.rifas.FiltrosRifas
import com.example.chama.ui.components.rifas.ResumoRifas
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.chama.pdf.PdfAcertoRifasGenerator
import com.example.chama.pdf.compartilharPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TipoConteudoSheet { ACOES, SELECAO_VENDEDOR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaRifas(
    viewModel: RifasViewModel,
    // Vindos do Painel: abre a grade já filtrada
    filtroStatusInicial: StatusBloco? = null,
    filtroDevolucaoInicial: FiltroDevolucao? = null
) {
    val listaRifas by viewModel.listaRifas.collectAsStateWithLifecycle()
    val mapaNomeVendedores by viewModel.mapaNomeVendedores.collectAsStateWithLifecycle()
    val blocosDevolvidos by viewModel.blocosDevolvidos.collectAsStateWithLifecycle()
    val rifaSelecionada by viewModel.rifaSelecionada

    val context = LocalContext.current
    var menuExpandido by remember { mutableStateOf(false) }

    var showNovoVendedorDialog by remember { mutableStateOf(false) }

    var showAcoesSheet by remember { mutableStateOf(false) }
    var conteudoSheet by remember { mutableStateOf(TipoConteudoSheet.ACOES) }

    var shouldShowRemovalDialog by remember { mutableStateOf(false) }
    var shouldShowAlternarPagamentoDialog by remember { mutableStateOf(false) }

    var showDialogInserirBlocos by remember { mutableStateOf(false) }
    var showDialogExcluirBlocos by remember { mutableStateOf(false) }
    var alertaRifasEmUso by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val totalBlocos = remember(listaRifas) { listaRifas.distinctBy { it.bloco }.size }
    val blocos = remember(listaRifas) {
        listaRifas.groupBy { it.bloco }.toList().sortedBy { it.first }
    }

    var filtroStatus by rememberSaveable { mutableStateOf(filtroStatusInicial) }
    var filtroDevolucao by rememberSaveable { mutableStateOf(filtroDevolucaoInicial) }
    var buscaBloco by rememberSaveable { mutableStateOf("") }

    // Cada contagem já considera o outro filtro, para bater com o que a grade mostra
    val contagemPorStatus = remember(blocos, blocosDevolvidos, filtroDevolucao) {
        blocos.filter { (numBloco, rifas) -> blocoAtendeDevolucao(filtroDevolucao, rifas, numBloco in blocosDevolvidos) }
            .groupingBy { statusDoBloco(it.second) }.eachCount()
    }
    val totalNaDevolucao = remember(blocos, blocosDevolvidos, filtroDevolucao) {
        blocos.count { (numBloco, rifas) -> blocoAtendeDevolucao(filtroDevolucao, rifas, numBloco in blocosDevolvidos) }
    }
    val totalNoStatus = remember(blocos, filtroStatus) {
        blocos.count { (_, rifas) -> filtroStatus == null || statusDoBloco(rifas) == filtroStatus }
    }
    val contagemPorDevolucao = remember(blocos, blocosDevolvidos, filtroStatus) {
        FiltroDevolucao.entries.associateWith { filtro ->
            blocos.count { (numBloco, rifas) ->
                (filtroStatus == null || statusDoBloco(rifas) == filtroStatus) &&
                    blocoAtendeDevolucao(filtro, rifas, numBloco in blocosDevolvidos)
            }
        }
    }
    val blocosFiltrados = remember(blocos, filtroStatus, filtroDevolucao, buscaBloco, mapaNomeVendedores, blocosDevolvidos) {
        blocos.filter { (numBloco, rifas) ->
            (filtroStatus == null || statusDoBloco(rifas) == filtroStatus) &&
                blocoAtendeDevolucao(filtroDevolucao, rifas, numBloco in blocosDevolvidos) &&
                blocoCorrespondeBusca(
                    bloco = numBloco,
                    nomeVendedor = rifas.firstOrNull()?.vendedorId?.let { mapaNomeVendedores[it] },
                    busca = buscaBloco
                )
        }
    }

    val sheetState = androidx.compose.material3.rememberBottomSheetState(
        initialValue = androidx.compose.material3.SheetValue.Hidden,
        enabledValues = setOf(
            androidx.compose.material3.SheetValue.Hidden,
            androidx.compose.material3.SheetValue.Expanded
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestão de Rifas") },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpandido = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                        }
                        DropdownMenu(
                            expanded = menuExpandido,
                            onDismissRequest = { menuExpandido = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Novo vendedor externo") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                onClick = {
                                    menuExpandido = false
                                    showNovoVendedorDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Gerar blocos") },
                                leadingIcon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null) },
                                onClick = {
                                    menuExpandido = false
                                    showDialogInserirBlocos = true
                                }
                            )
                            if (totalBlocos > 0) {
                                DropdownMenuItem(
                                    text = { Text("Devolução de blocos (PDF)") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        menuExpandido = false
                                        exportarAcertoRifas(viewModel, context)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Remover blocos", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpandido = false
                                        showDialogExcluirBlocos = true
                                    }
                                )
                            }
                        }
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
            if (listaRifas.isEmpty()) {
                EstadoVazioRifas(
                    onGerarPrimeirasRifas = { showDialogInserirBlocos = true }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "resumo", span = { GridItemSpan(maxLineSpan) }) {
                        ResumoRifas(
                            totalBlocos = blocos.size,
                            totalRifas = listaRifas.size,
                            rifasPagas = listaRifas.count { it.estaPaga },
                            rifasAReceber = listaRifas.count { it.vendedorId != null && !it.estaPaga }
                        )
                    }

                    item(key = "filtros", span = { GridItemSpan(maxLineSpan) }) {
                        FiltrosRifas(
                            total = totalNaDevolucao,
                            contagem = contagemPorStatus,
                            filtroStatus = filtroStatus,
                            onFiltroStatus = { filtroStatus = it },
                            totalDevolucao = totalNoStatus,
                            contagemDevolucao = contagemPorDevolucao,
                            filtroDevolucao = filtroDevolucao,
                            onFiltroDevolucao = { filtroDevolucao = it },
                            busca = buscaBloco,
                            onBusca = { buscaBloco = it }
                        )
                    }

                    if (blocosFiltrados.isEmpty()) {
                        item(key = "vazio", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Nenhum bloco encontrado com esse filtro.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    }

                    items(blocosFiltrados, key = { it.first }) { item: Pair<Int, List<Rifa>> ->
                        val rifasDoBloco = item.second
                        val primeiraRifa = rifasDoBloco.first()
                        val isSelecionado = rifaSelecionada?.bloco == primeiraRifa.bloco

                        BlocoGridItem(
                            blocoNum = primeiraRifa.bloco,
                            rifas = rifasDoBloco,
                            nomeVendedor = primeiraRifa.vendedorId?.let { mapaNomeVendedores[it] },
                            devolvido = primeiraRifa.bloco in blocosDevolvidos,
                            isSelecionado = isSelecionado,
                            onClick = {
                                viewModel.selecionarRifa(primeiraRifa)
                                showAcoesSheet = true
                            }
                        )
                    }
                }
            }
        }

        if (showDialogInserirBlocos) {
            DialogInserirBlocosEmLote(
                onDismiss = { showDialogInserirBlocos = false },
                onConfirmar = { qtdBlocos ->
                    viewModel.gerarBlocosEmLote(qtdBlocos)
                }
            )
        }

        if (showDialogExcluirBlocos) {
            DialogExcluirUltimosBlocos(
                totalBlocosExistentes = totalBlocos,
                onDismiss = { showDialogExcluirBlocos = false },
                onConfirmar = { qtdBlocos ->
                    viewModel.excluirUltimosBlocos(
                        quantidadeBlocos = qtdBlocos,
                        forcar = false
                    ) { sucesso, emUso ->
                        if (!sucesso) {
                            alertaRifasEmUso = Pair(qtdBlocos, emUso)
                        }
                    }
                }
            )
        }

        alertaRifasEmUso?.let { (qtdBlocos, emUso) ->
            DialogConfirmarExclusaoBlocosEmUso(
                quantidadeBlocos = qtdBlocos,
                quantidadeRifasEmUso = emUso,
                onDismiss = { alertaRifasEmUso = null },
                onConfirmarForcar = {
                    viewModel.excluirUltimosBlocos(
                        quantidadeBlocos = qtdBlocos,
                        forcar = true
                    )
                }
            )
        }

        if (showNovoVendedorDialog) {
            DialogNovoVendedorExterno(
                onDismiss = { showNovoVendedorDialog = false },
                onSalvar = { nome, celular ->
                    viewModel.registrarVendedorExterno(nome, celular)
                    showNovoVendedorDialog = false
                }
            )
        }

        if (showAcoesSheet) {
            ModalBottomSheet(onDismissRequest = {
                showAcoesSheet = false
                conteudoSheet = TipoConteudoSheet.ACOES
                viewModel.alterarBuscaVendedor("")
                viewModel.selecionarRifa(null)
            }) {
                when (conteudoSheet) {
                    TipoConteudoSheet.ACOES -> {
                        rifaSelecionada?.let { rifa ->
                            MenuSheet(
                                viewModel = viewModel,
                                onAlterarVendedor = { conteudoSheet = TipoConteudoSheet.SELECAO_VENDEDOR },
                                onRemoverVendedor = { shouldShowRemovalDialog = true },
                                onAlternarIsPago = { shouldShowAlternarPagamentoDialog = true },
                                rifaSelecionada = rifa,
                                devolvidoEm = blocosDevolvidos[rifa.bloco]?.data,
                                onAlternarDevolucao = {
                                    viewModel.marcarDevolucaoBloco(rifa.bloco, devolvido = rifa.bloco !in blocosDevolvidos)
                                    showAcoesSheet = false
                                    viewModel.selecionarRifa(null)
                                },
                                rifasPagas = listaRifas.count { it.bloco == rifa.bloco && it.estaPaga },
                                totalRifas = listaRifas.count { it.bloco == rifa.bloco }
                            )
                        }
                    }
                    TipoConteudoSheet.SELECAO_VENDEDOR -> {
                        rifaSelecionada?.let { rifa ->
                            ListaVendedoresSheet(
                                viewModel = viewModel,
                                bloco = rifa.bloco,
                                onVendedorSelecionado = { v ->
                                    v?.let {
                                        viewModel.trocarVendedorDoBloco(rifa.bloco, v) { resultado ->
                                            mensagemFalhaVinculo(resultado)?.let { mensagem ->
                                                Toast.makeText(context, mensagem, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    } ?: run {
                                        viewModel.desvincularVendedorDoBloco(rifa.bloco)
                                    }
                                    viewModel.selecionarRifa(null)
                                    conteudoSheet = TipoConteudoSheet.ACOES
                                    showAcoesSheet = false
                                    viewModel.alterarBuscaVendedor("")
                                }
                            )
                        }
                    }
                }
            }
        }

        if (shouldShowRemovalDialog) {
            AlertDialog(
                onDismissRequest = { shouldShowRemovalDialog = false },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.desvincularVendedorDoBloco(rifaSelecionada?.bloco ?: 0)
                        shouldShowRemovalDialog = false
                        showAcoesSheet = false
                        viewModel.selecionarRifa(null)
                    }) {
                        Text("Confirmar", color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { shouldShowRemovalDialog = false }) {
                        Text("Cancelar")
                    }
                },
                title = { Text("Confirmar remoção de vendedor") },
                text = { Text("Deseja remover o vendedor vinculado ao bloco?") }
            )
        }

        if (shouldShowAlternarPagamentoDialog) {
            rifaSelecionada?.let { rifa ->
                DialogPagamentoBloco(
                    bloco = rifa.bloco,
                    rifas = listaRifas.filter { it.bloco == rifa.bloco },
                    onDismiss = { shouldShowAlternarPagamentoDialog = false },
                    onConfirmar = { numerosPagos ->
                        viewModel.salvarPagamentosBloco(rifa.bloco, numerosPagos)
                        shouldShowAlternarPagamentoDialog = false
                        showAcoesSheet = false
                        viewModel.selecionarRifa(null)
                    }
                )
            }
        }
    }
}

/** Gera a planilha de acerto das rifas (PDF com caixas de marcação) e abre o compartilhamento. */
private fun exportarAcertoRifas(viewModel: RifasViewModel, context: Context) {
    viewModel.viewModelScope.launch(Dispatchers.IO) {
        val pdf = PdfAcertoRifasGenerator.gerarPdf(context, viewModel.obterAcertoRifas(), viewModel.dataDeHoje)
        withContext(Dispatchers.Main) { compartilharPdf(context, "Compartilhar devolução de blocos", pdf) }
    }
}
