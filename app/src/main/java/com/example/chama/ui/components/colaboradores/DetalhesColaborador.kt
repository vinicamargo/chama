package com.example.chama.ui.components.colaboradores

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.RifasViewModel
import com.example.chama.domain.rifas.StatusBlocoRifa
import com.example.chama.domain.rifas.VinculoBlocoResult
import com.example.chama.ui.components.common.AvatarInicial
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.ui.components.common.detalhescrismando.BlocoItemUI
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogAcoesBloco
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogVincularBloco
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoFrequencia
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoRifasVinculadas
import com.example.chama.utils.ContatoUtils
import com.example.chama.domain.pessoas.formatarCelular
import com.example.chama.ui.theme.VerdeWhatsApp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate


/** Liga os detalhes do colaborador ao ViewModel (dados sempre atualizados após editar). */
@Composable
fun DetalhesColaboradorContainer(
    colaboradorId: Long,
    viewModel: MainViewModel,
    rifasViewModel: RifasViewModel,
    onFechar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colaboradores by viewModel.listaColaboradores.collectAsStateWithLifecycle()
    val listaRifas by rifasViewModel.listaRifas.collectAsStateWithLifecycle()
    val diasComChamada by viewModel.diasComChamada.collectAsStateWithLifecycle()
    val todasPresencas by viewModel.todasPresencasColaboradores.collectAsStateWithLifecycle()

    val colaborador = colaboradores.firstOrNull { it.colaboradorId == colaboradorId }
    // Excluído (ou ainda carregando a lista): não há o que mostrar
    if (colaborador == null) {
        if (colaboradores.isNotEmpty()) LaunchedEffect(Unit) { onFechar() }
        return
    }

    val blocos = remember(listaRifas, colaborador) {
        listaRifas
            .filter { it.vendedorId == colaborador.vendedorId }
            .groupBy { it.bloco }
            .map { (bloco, rifas) ->
                BlocoItemUI(
                    numero = bloco,
                    estaPago = rifas.all { it.estaPaga },
                    rifasPagas = rifas.count { it.estaPaga },
                    totalRifas = rifas.size,
                    rifas = rifas.sortedBy { it.numero }
                )
            }
            .sortedBy { it.numero }
    }

    val datasAteHoje = remember(diasComChamada) {
        diasComChamada.filter { runCatching { LocalDate.parse(it) <= viewModel.dataDeHoje }.getOrDefault(false) }.toSet()
    }
    val totalEncontros = datasAteHoje.size
    val totalPresentes = todasPresencas.count {
        it.colaboradorId == colaboradorId && it.data in datasAteHoje && it.status != StatusPresenca.FALTA
    }

    DetalhesColaborador(
        colaborador = colaborador,
        blocosVinculados = blocos,
        totalPresentes = totalPresentes,
        totalEncontrosRealizados = totalEncontros,
        onFechar = onFechar,
        onSalvar = { viewModel.salvarColaborador(it) },
        onExcluir = {
            viewModel.excluirColaborador(colaborador)
            onFechar()
        },
        onVerificarBloco = { bloco -> rifasViewModel.checarStatusBloco(bloco, colaborador.vendedorId) },
        onVincularBloco = { vendedorId, bloco, onErro, onSucesso ->
            rifasViewModel.vincularVendedorAoBloco(vendedorId, bloco) { resultado ->
                when (resultado) {
                    is VinculoBlocoResult.Sucesso -> onSucesso()
                    is VinculoBlocoResult.BlocoOcupado -> onErro("Bloco em posse de ${resultado.nomeResponsavel}")
                    is VinculoBlocoResult.BlocoInexistente -> onErro(
                        if (resultado.ultimoBloco > 0) "Último bloco existente: ${resultado.ultimoBloco}"
                        else "Não há rifas cadastradas"
                    )
                    is VinculoBlocoResult.ErroGenerico -> onErro(resultado.mensagem)
                }
            }
        },
        onDesvincularBloco = { rifasViewModel.desvincularVendedorDoBloco(it) },
        onSalvarPagamentosBloco = { bloco, pagos -> rifasViewModel.salvarPagamentosBloco(bloco, pagos) },
        modifier = modifier
    )
}

@Composable
fun DetalhesColaborador(
    colaborador: Colaborador,
    blocosVinculados: List<BlocoItemUI>,
    totalPresentes: Int,
    totalEncontrosRealizados: Int,
    onFechar: () -> Unit,
    onSalvar: (Colaborador) -> Unit,
    onExcluir: () -> Unit,
    onVerificarBloco: suspend (numeroBloco: Int) -> StatusBlocoRifa,
    onVincularBloco: (vendedorId: Long, numeroBloco: Int, onErro: (String) -> Unit, onSucesso: () -> Unit) -> Unit,
    onDesvincularBloco: (numeroBloco: Int) -> Unit,
    onSalvarPagamentosBloco: (numeroBloco: Int, numerosPagos: Set<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val corDestaque = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    var menuOpcoesAberto by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var expandirFrequencia by remember { mutableStateOf(true) }
    var expandirRifas by remember { mutableStateOf(true) }
    var vincularBloco by remember { mutableStateOf(false) }
    var blocoSelecionado by remember { mutableStateOf<BlocoItemUI?>(null) }

    val totalFaltas = totalEncontrosRealizados - totalPresentes
    val porcentagem = if (totalEncontrosRealizados > 0) totalPresentes * 100f / totalEncontrosRealizados else 100f

    Card(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 80.dp)
            ) {
                // Cabeçalho: excluir fica no menu ⋮, longe do botão principal "Editar"
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Informações do Colaborador",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        IconButton(onClick = { menuOpcoesAberto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                        }
                        DropdownMenu(expanded = menuOpcoesAberto, onDismissRequest = { menuOpcoesAberto = false }) {
                            DropdownMenuItem(
                                text = { Text("Excluir colaborador", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    menuOpcoesAberto = false
                                    confirmarExclusao = true
                                }
                            )
                        }
                    }
                    IconButton(onClick = onFechar) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar detalhes")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarInicial(nome = colaborador.nome, tamanho = 88.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = colaborador.nome,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Colaborador",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Contato: tocar abre o discador ou o e-mail
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ItemContato(
                        icone = Icons.Default.Email,
                        rotulo = "E-mail",
                        valor = colaborador.email,
                        corDestaque = corDestaque,
                        onClick = colaborador.email?.let { email ->
                            { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))) }
                        }
                    )
                    ItemContato(
                        icone = Icons.Default.Phone,
                        rotulo = "Celular",
                        valor = colaborador.celular?.let(::formatarCelular),
                        corDestaque = corDestaque,
                        onClick = colaborador.celular?.let { celular ->
                            { ContatoUtils.ligar(context, celular) }
                        },
                        acao = colaborador.celular?.let { celular ->
                            {
                                FilledTonalIconButton(
                                    onClick = { ContatoUtils.abrirWhatsApp(context, celular) },
                                    modifier = Modifier.size(40.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = VerdeWhatsApp.copy(alpha = 0.15f),
                                        contentColor = VerdeWhatsApp
                                    )
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = "WhatsApp de ${colaborador.nome}",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                SecaoFrequencia(
                    totalPresentes = totalPresentes,
                    totalFaltas = totalFaltas,
                    totalEncontrosRealizados = totalEncontrosRealizados,
                    porcentagemPresenca = porcentagem,
                    corDestaque = corDestaque,
                    isExpandido = expandirFrequencia,
                    onToggleExpandir = { expandirFrequencia = !expandirFrequencia }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                SecaoRifasVinculadas(
                    blocosVinculados = blocosVinculados,
                    corDestaque = corDestaque,
                    isExpandido = expandirRifas,
                    onToggleExpandir = { expandirRifas = !expandirRifas },
                    onAbrirVincular = { vincularBloco = true },
                    onClicarBloco = { blocoSelecionado = it }
                )
            }

            // Barra inferior com a ação principal
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp, top = 20.dp)
            ) {
                BotaoContorno(
                    onClick = { editando = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    corFundo = MaterialTheme.colorScheme.surface
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Editar")
                }
            }
        }
    }

    if (editando) {
        DialogColaborador(
            colaborador = colaborador,
            onDismiss = { editando = false },
            onSalvar = {
                onSalvar(it)
                editando = false
            }
        )
    }

    if (confirmarExclusao) {
        val qtdBlocos = blocosVinculados.size
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir colaborador?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        append("${colaborador.nome} e as presenças dele serão removidos.")
                        if (qtdBlocos > 0) {
                            append(
                                if (qtdBlocos == 1) " O bloco dele volta a ficar livre."
                                else " Os $qtdBlocos blocos dele voltam a ficar livres."
                            )
                            append(" Os pagamentos já registrados são mantidos.")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExclusao = false
                        onExcluir()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") }
            }
        )
    }

    if (vincularBloco) {
        DialogVincularBloco(
            nomeCrismando = colaborador.nome,
            crismandoId = colaborador.vendedorId,
            corDestaque = corDestaque,
            onVerificarBloco = onVerificarBloco,
            onVincularBloco = onVincularBloco,
            onDismiss = { vincularBloco = false }
        )
    }

    blocoSelecionado?.let { bloco ->
        DialogAcoesBloco(
            blocoItem = bloco,
            nomeCrismando = colaborador.nome,
            corDestaque = corDestaque,
            onDismiss = { blocoSelecionado = null },
            onSalvarPagamentos = onSalvarPagamentosBloco,
            onDesvincular = onDesvincularBloco
        )
    }
}

@Composable
private fun ItemContato(
    icone: ImageVector,
    rotulo: String,
    valor: String?,
    corDestaque: Color,
    onClick: (() -> Unit)?,
    acao: (@Composable () -> Unit)? = null
) {
    val conteudo: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icone, contentDescription = null, tint = corDestaque, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = valor ?: "Não informado",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (valor != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
            if (acao != null) {
                Spacer(modifier = Modifier.weight(1f))
                acao()
            }
        }
    }
    val formato = RoundedCornerShape(10.dp)
    val cores = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
    if (onClick != null) {
        OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = formato, colors = cores) { conteudo() }
    } else {
        OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = formato, colors = cores) { conteudo() }
    }
}
