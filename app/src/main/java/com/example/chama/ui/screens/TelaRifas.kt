package com.example.chama.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.chama.utils.removerAcentos
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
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
    val rifaSelecionada by viewModel.rifaSelecionada

    var fabExpandido by remember { mutableStateOf(false) }

    var showNovoVendedorDialog by remember { mutableStateOf(false) }
    var nomeNovoVendedor by remember { mutableStateOf("") }
    var expandedTipoVendedor by remember { mutableStateOf(false) }
    var tipoSelecionado by remember { mutableStateOf(TipoVendedor.COLABORADOR) }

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
    var buscaBloco by rememberSaveable { mutableStateOf("") }

    val contagemPorStatus = remember(blocos) {
        blocos.groupingBy { statusDoBloco(it.second) }.eachCount()
    }
    val blocosFiltrados = remember(blocos, filtroStatus, buscaBloco, mapaNomeVendedores) {
        blocos.filter { (numBloco, rifas) ->
            (filtroStatus == null || statusDoBloco(rifas) == filtroStatus) &&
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
        topBar = { TopAppBar(title = { Text("Gestão de Rifas") }) },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (fabExpandido) {
                    SmallFloatingActionButton(
                        onClick = {
                            fabExpandido = false
                            showDialogInserirBlocos = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.offset(x = (-4).dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Gerar blocos")
                        }
                    }

                    if (totalBlocos > 0) {
                        SmallFloatingActionButton(
                            onClick = {
                                fabExpandido = false
                                showDialogExcluirBlocos = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.offset(x = (-4).dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text("Remover blocos")
                            }
                        }
                    }

                    SmallFloatingActionButton(
                        onClick = {
                            fabExpandido = false
                            showNovoVendedorDialog = true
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
                            Text("Novo vendedor")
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
                    // O espaçamento extra no bottom (88.dp) impede que o FAB tampe os últimos itens ao rolar
                    contentPadding = PaddingValues(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 88.dp),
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
                            total = blocos.size,
                            contagem = contagemPorStatus,
                            filtroStatus = filtroStatus,
                            onFiltroStatus = { filtroStatus = it },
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
            AlertDialog(
                onDismissRequest = {
                    showNovoVendedorDialog = false
                    nomeNovoVendedor = ""
                },
                title = { Text(text = "Novo Vendedor") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Digite o nome do novo vendedor que deseja cadastrar:")
                        OutlinedTextField(
                            value = nomeNovoVendedor,
                            onValueChange = { nomeNovoVendedor = it },
                            label = { Text("Nome completo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenuBox(
                            expanded = expandedTipoVendedor,
                            onExpandedChange = { expandedTipoVendedor = !expandedTipoVendedor },
                        ) {
                            OutlinedTextField(
                                value = tipoSelecionado.name,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Tipo") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTipoVendedor) },
                                modifier = Modifier
                                    .menuAnchor(
                                        type = MenuAnchorType.PrimaryNotEditable,
                                        enabled = true
                                    )
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = expandedTipoVendedor,
                                onDismissRequest = { expandedTipoVendedor = false }
                            ) {
                                TipoVendedor.entries.forEach { opcao ->
                                    if (opcao != TipoVendedor.CRISMANDO) {
                                        DropdownMenuItem(
                                            text = { Text(opcao.name) },
                                            onClick = {
                                                tipoSelecionado = opcao
                                                expandedTipoVendedor = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (nomeNovoVendedor.isNotBlank()) {
                                viewModel.registrarVendedor(nomeNovoVendedor, tipoSelecionado)
                                showNovoVendedorDialog = false
                                nomeNovoVendedor = ""
                            }
                        }
                    ) {
                        Text("Salvar", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showNovoVendedorDialog = false
                        nomeNovoVendedor = ""
                    }) {
                        Text("Cancelar")
                    }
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
                                        viewModel.vincularVendedorAoBloco(v, rifa.bloco)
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
private fun coresDoStatus(status: StatusBloco): Pair<Color, Color> = when (status) {
    StatusBloco.PAGO -> VerdePago to Color.White
    StatusBloco.PARCIAL -> VerdeParcial to Color.White
    StatusBloco.PENDENTE -> MelPendente to Color.White
    StatusBloco.LIVRE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

private fun rotuloDoStatus(status: StatusBloco): String = when (status) {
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

private fun rotuloPlural(status: StatusBloco?): String = when (status) {
    null -> "Todos"
    StatusBloco.LIVRE -> "Livres"
    StatusBloco.PENDENTE -> "Pendentes"
    StatusBloco.PARCIAL -> "Parciais"
    StatusBloco.PAGO -> "Pagos"
}

/** Campo com a moldura do OutlinedTextField, mas com 44dp de altura (o padrão tem 56dp). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoCompacto(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    readOnly: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val shape = RoundedCornerShape(12.dp)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        interactionSource = interactionSource,
        modifier = modifier.height(44.dp)
    ) { innerTextField ->
        OutlinedTextFieldDefaults.DecorationBox(
            value = value,
            innerTextField = innerTextField,
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            placeholder = placeholder?.let {
                {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            colors = colors,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = false,
                    interactionSource = interactionSource,
                    colors = colors,
                    shape = shape
                )
            }
        )
    }
}

/** Busca + dropdown de status na mesma linha. O menu mostra cor e contagem (legenda). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltrosRifas(
    total: Int,
    contagem: Map<StatusBloco, Int>,
    filtroStatus: StatusBloco?,
    onFiltroStatus: (StatusBloco?) -> Unit,
    busca: String,
    onBusca: (String) -> Unit
) {
    var menuAberto by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CampoCompacto(
            value = busca,
            onValueChange = onBusca,
            placeholder = "Filtrar",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
            trailingIcon = if (busca.isNotEmpty()) {
                {
                    IconButton(onClick = { onBusca("") }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpar busca", modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            modifier = Modifier.weight(1f)
        )

        ExposedDropdownMenuBox(
            expanded = menuAberto,
            onExpandedChange = { menuAberto = it }
        ) {
            val formato = RoundedCornerShape(12.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .height(44.dp)
                    .clip(formato)
                    .border(1.dp, MaterialTheme.colorScheme.outline, formato)
                    .padding(start = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = rotuloPlural(filtroStatus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuAberto)
            }

            ExposedDropdownMenu(
                expanded = menuAberto,
                onDismissRequest = { menuAberto = false },
                matchTextFieldWidth = false
            ) {
                listOf<StatusBloco?>(null, StatusBloco.LIVRE, StatusBloco.PENDENTE, StatusBloco.PARCIAL, StatusBloco.PAGO)
                    .forEach { status ->
                        val qtd = status?.let { contagem[it] ?: 0 } ?: total
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${rotuloPlural(status)} ($qtd)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (status == filtroStatus) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onFiltroStatus(status)
                                menuAberto = false
                            }
                        )
                    }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlocoGridItem(
    blocoNum: Int,
    rifas: List<Rifa>,
    nomeVendedor: String?,
    isSelecionado: Boolean,
    onClick: () -> Unit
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