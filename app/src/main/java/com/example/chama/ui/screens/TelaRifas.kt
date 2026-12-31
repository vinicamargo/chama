package com.example.chama.ui.screens

import android.widget.Toast
import com.example.chama.ui.VinculoBlocoResult
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.chama.utils.removerAcentos
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.AssignmentReturned
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.draw.rotate
import com.example.chama.ui.components.common.AlturaFiltroCompacto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chama.data.entity.Rifa
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.common.CampoBuscaCompacto
import com.example.chama.ui.components.common.DropdownFiltroCompacto
import com.example.chama.ui.components.rifas.DialogConfirmarExclusaoBlocosEmUso
import com.example.chama.ui.components.rifas.DialogExcluirUltimosBlocos
import com.example.chama.ui.components.rifas.DialogInserirBlocosEmLote
import com.example.chama.ui.components.rifas.DialogPagamentoBloco
import com.example.chama.ui.components.rifas.PRECO_RIFA
import com.example.chama.ui.components.rifas.RIFAS_POR_BLOCO
import com.example.chama.ui.components.rifas.formatarReais
import com.example.chama.ui.components.rifas.sheet.ListaVendedoresSheet
import com.example.chama.ui.components.rifas.sheet.MenuSheet
import com.example.chama.utils.TipoVendedor

enum class TipoConteudoSheet { ACOES, SELECAO_VENDEDOR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaRifas(
    viewModel: MainViewModel
) {
    val listaRifas by viewModel.listaRifas.collectAsState()
    val mapaNomeVendedores by viewModel.mapaNomeVendedores.collectAsState()
    val blocosDevolvidos by viewModel.blocosDevolvidos.collectAsState()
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

    var filtroStatus by rememberSaveable { mutableStateOf<StatusBloco?>(null) }
    var filtroDevolucao by rememberSaveable { mutableStateOf<FiltroDevolucao?>(null) }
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

    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true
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
                                        viewModel.exportarAcertoRifasPdf(context)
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
                    viewModel.registrarVendedor(nome, TipoVendedor.EXTERNO, celular)
                    showNovoVendedorDialog = false
                }
            )
        }

        if (showAcoesSheet) {
            ModalBottomSheet(onDismissRequest = {
                showAcoesSheet = false
                conteudoSheet = TipoConteudoSheet.ACOES
                viewModel.alterarFiltroNome("")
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
                                    viewModel.alterarFiltroNome("")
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

enum class StatusBloco { LIVRE, PENDENTE, PARCIAL, PAGO }

/**
 * Filtro de devolução física, separado do filtro de pagamento ([StatusBloco]) e combinado com ele:
 * um bloco pode ser "Pago" e estar "A devolver" ao mesmo tempo.
 */
enum class FiltroDevolucao(val rotulo: String) {
    A_DEVOLVER("A devolver"),
    DEVOLVIDOS("Devolvidos")
}

/** Bloco livre (sem vendedor) não entra em nenhum filtro de devolução. */
fun blocoAtendeDevolucao(filtro: FiltroDevolucao?, rifas: List<Rifa>, devolvido: Boolean): Boolean {
    val comVendedor = rifas.any { it.vendedorId != null }
    return when (filtro) {
        null -> true
        FiltroDevolucao.A_DEVOLVER -> comVendedor && !devolvido
        FiltroDevolucao.DEVOLVIDOS -> comVendedor && devolvido
    }
}

private fun rotuloPlural(status: StatusBloco?): String = when (status) {
    null -> "Todos"
    StatusBloco.LIVRE -> "Livres"
    StatusBloco.PENDENTE -> "Pendentes"
    StatusBloco.PARCIAL -> "Parciais"
    StatusBloco.PAGO -> "Pagos"
}

/** Texto do aviso quando a troca de vendedor do bloco falha; null quando deu certo. */
internal fun mensagemFalhaVinculo(resultado: VinculoBlocoResult): String? = when (resultado) {
    VinculoBlocoResult.Sucesso -> null
    is VinculoBlocoResult.BlocoOcupado -> "Bloco em posse de ${resultado.nomeResponsavel}"
    is VinculoBlocoResult.BlocoInexistente -> "Bloco inexistente (último bloco: ${resultado.ultimoBloco})"
    is VinculoBlocoResult.ErroGenerico -> "Não foi possível alterar o vendedor: ${resultado.mensagem}"
}

fun statusDoBloco(rifas: List<Rifa>): StatusBloco {
    val pagas = rifas.count { it.estaPaga }
    return when {
        rifas.isNotEmpty() && pagas == rifas.size -> StatusBloco.PAGO
        pagas > 0 -> StatusBloco.PARCIAL
        rifas.any { it.vendedorId != null } -> StatusBloco.PENDENTE
        else -> StatusBloco.LIVRE
    }
}

private val VerdePago = Color(0xFF2E7D32)
// Mel âmbar: escuro o bastante para texto branco em negrito (contraste ~3,9:1)
private val MelPendente = Color(0x72B07414)

/** Âmbar para texto solto: claro no tema escuro, escuro no tema claro (contraste). */
@Composable
private fun corTextoPendente(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFE6B04F) else Color(0xFF9A6B00)

// Verde mais claro: parte do bloco já foi paga
private val VerdeParcial = Color(0x8C2E7D32)

/** Cores de fundo e de conteúdo de cada status (o livre é o mais discreto). */
@Composable
internal fun coresDoStatus(status: StatusBloco): Pair<Color, Color> = when (status) {
    StatusBloco.PAGO -> VerdePago to Color.White
    StatusBloco.PARCIAL -> VerdeParcial to Color.White
    StatusBloco.PENDENTE -> MelPendente to Color.White
    StatusBloco.LIVRE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun rotuloDoStatus(status: StatusBloco): String = when (status) {
    StatusBloco.PAGO -> "pago"
    StatusBloco.PARCIAL -> "parcial"
    StatusBloco.PENDENTE -> "pendente"
    StatusBloco.LIVRE -> "livre"
}

/** Totais + progresso de pagamento + valores (calculados por rifa, aceitando pagamento parcial). */
@Composable
fun ResumoRifas(totalBlocos: Int, totalRifas: Int, rifasPagas: Int, rifasAReceber: Int) {
    val total = totalBlocos
    val progresso = if (totalRifas > 0) rifasPagas.toFloat() / totalRifas else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "$total blocos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${(progresso * 100).roundToInt()}% pagos",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { progresso },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = VerdePago,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {}
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatarReais(rifasPagas * PRECO_RIFA)} arrecadados",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = VerdePago
            )
            Text(
                text = "${formatarReais(rifasAReceber * PRECO_RIFA)} a receber",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = corTextoPendente()
            )
        }

    }
}

/** Busca por nome do vendedor (sem acentos), número do bloco ou número de uma rifa do bloco. */
fun blocoCorrespondeBusca(bloco: Int, nomeVendedor: String?, busca: String): Boolean {
    val termo = busca.trim()
    if (termo.isEmpty()) return true

    termo.toIntOrNull()?.let { numero ->
        val inicio = (bloco - 1) * RIFAS_POR_BLOCO + 1
        return numero == bloco || numero in inicio until inicio + RIFAS_POR_BLOCO
    }

    return nomeVendedor?.removerAcentos()?.contains(termo.removerAcentos(), ignoreCase = true) == true
}

/**
 * Só a busca fica sempre visível; a seta abre os filtros de pagamento e de devolução,
 * lado a lado. Os dois são independentes e se combinam.
 */
@Composable
fun FiltrosRifas(
    total: Int,
    contagem: Map<StatusBloco, Int>,
    filtroStatus: StatusBloco?,
    onFiltroStatus: (StatusBloco?) -> Unit,
    totalDevolucao: Int,
    contagemDevolucao: Map<FiltroDevolucao, Int>,
    filtroDevolucao: FiltroDevolucao?,
    onFiltroDevolucao: (FiltroDevolucao?) -> Unit,
    busca: String,
    onBusca: (String) -> Unit
) {
    var filtrosAbertos by rememberSaveable { mutableStateOf(false) }
    val rotacaoSeta by animateFloatAsState(if (filtrosAbertos) 180f else 0f, label = "seta filtros")
    // Filtro ativo com o painel fechado: a seta fica destacada para não esconder o filtro
    val filtroEscondido = (filtroStatus != null || filtroDevolucao != null) && !filtrosAbertos

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CampoBuscaCompacto(busca = busca, onBusca = onBusca, modifier = Modifier.weight(1f))

            IconButton(
                onClick = { filtrosAbertos = !filtrosAbertos },
                modifier = Modifier.size(AlturaFiltroCompacto)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = when {
                        filtrosAbertos -> "Ocultar filtros"
                        filtroEscondido -> "Mostrar filtros (há filtro ativo)"
                        else -> "Mostrar filtros"
                    },
                    tint = if (filtroEscondido) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotacaoSeta)
                )
            }
        }

        AnimatedVisibility(visible = filtrosAbertos) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    TituloFiltro("Pagamento")
                    DropdownFiltroCompacto(
                        opcoes = listOf(null, StatusBloco.LIVRE, StatusBloco.PENDENTE, StatusBloco.PARCIAL, StatusBloco.PAGO),
                        selecionado = filtroStatus,
                        rotulo = ::rotuloPlural,
                        contagem = { status -> status?.let { contagem[it] ?: 0 } ?: total },
                        onSelecionar = onFiltroStatus,
                        modifier = Modifier.fillMaxWidth(),
                        preencherLargura = true
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    TituloFiltro("Devolução")
                    DropdownFiltroCompacto(
                        opcoes = listOf(null) + FiltroDevolucao.entries,
                        selecionado = filtroDevolucao,
                        rotulo = { it?.rotulo ?: "Todos" },
                        contagem = { filtro -> filtro?.let { contagemDevolucao[it] ?: 0 } ?: totalDevolucao },
                        onSelecionar = onFiltroDevolucao,
                        modifier = Modifier.fillMaxWidth(),
                        preencherLargura = true
                    )
                }
            }
        }
    }
}

@Composable
private fun TituloFiltro(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlocoGridItem(
    blocoNum: Int,
    rifas: List<Rifa>,
    nomeVendedor: String?,
    isSelecionado: Boolean,
    onClick: () -> Unit,
    devolvido: Boolean = false
) {
    val status = statusDoBloco(rifas)
    val (containerColor, contentColor) = coresDoStatus(status)
    val primeiroNome = nomeVendedor?.trim()?.substringBefore(" ")?.ifBlank { null }

    val inicio = (blocoNum - 1) * 10 + 1
    val fim = inicio + 9

    val descricao = buildString {
        append("Bloco $blocoNum, rifas $inicio a $fim, ${rotuloDoStatus(status)}")
        if (status == StatusBloco.PARCIAL) append(", ${rifas.count { it.estaPaga }} de ${rifas.size} pagas")
        nomeVendedor?.let { append(", vendedor $it") }
        if (devolvido) append(", devolvido")
    }

    Card(
        modifier = Modifier
            .aspectRatio(1.1f)
            .combinedClickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = when {
            isSelecionado -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
            status == StatusBloco.LIVRE -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> null
        },
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (status == StatusBloco.LIVRE) 0.dp else 2.dp
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (devolvido) {
                Icon(
                    imageVector = Icons.Default.AssignmentReturned,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(12.dp)
                )
            }
            if (status == StatusBloco.PARCIAL) {
                Text(
                    text = "${rifas.count { it.estaPaga }}/${rifas.size}",
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                )
            }
            if (status == StatusBloco.PAGO) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$blocoNum",
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = "$inicio-$fim",
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                if (primeiroNome != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = primeiroNome,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun EstadoVazioRifas(onGerarPrimeirasRifas: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ConfirmationNumber,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Nenhuma rifa cadastrada",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Você pode gerar os primeiros blocos de rifas para a turma agora.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onGerarPrimeirasRifas,
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Gerar Rifas Iniciais")
        }
    }
}

/**
 * Cadastro de vendedor externo (quem não é crismando nem colaborador): nome e celular opcional.
 * Crismandos e colaboradores já viram vendedores automaticamente.
 */
@Composable
private fun DialogNovoVendedorExterno(
    onDismiss: () -> Unit,
    onSalvar: (nome: String, celular: String?) -> Unit
) {
    var nome by remember { mutableStateOf("") }
    var celular by remember { mutableStateOf("") }
    val celularInvalido = celular.isNotEmpty() && celular.length !in 10..11
    val podeSalvar = nome.isNotBlank() && !celularInvalido

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo vendedor externo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Para quem não é crismando nem colaborador (esses já aparecem como vendedores).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome completo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = celular,
                    onValueChange = { celular = it.filter(Char::isDigit).take(11) },
                    label = { Text("Celular (opcional)") },
                    placeholder = { Text("DDD + número") },
                    singleLine = true,
                    isError = celularInvalido,
                    supportingText = if (celularInvalido) {
                        { Text("Informe DDD + número (10 ou 11 dígitos)") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSalvar(nome.trim(), celular.ifBlank { null }) },
                enabled = podeSalvar
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
