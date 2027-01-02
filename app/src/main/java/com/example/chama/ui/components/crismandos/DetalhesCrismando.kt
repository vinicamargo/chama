package com.example.chama.ui.components.crismandos

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.BuildConfig
import com.example.chama.data.entity.Crismando
import com.example.chama.domain.rifas.StatusBlocoRifa
import com.example.chama.ui.components.crismandos.dialog.DialogAcoesBloco
import com.example.chama.ui.components.crismandos.dialog.DialogExclusaoCrismando
import com.example.chama.ui.components.crismandos.dialog.DialogOpcoesFoto
import com.example.chama.ui.components.crismandos.dialog.DialogVincularBloco

@Composable
fun DetalhesCrismando(
    modifier: Modifier = Modifier,
    crismando: Crismando,
    blocosVinculados: List<BlocoItemUI> = emptyList(),
    totalFaltas: Int = 0,
    totalPresentes: Int = 0,
    totalEncontrosRealizados: Int = 0,
    porcentagemPresenca: Float = 100f,
    corDestaque: Color = MaterialTheme.colorScheme.primary,
    onFechar: () -> Unit,
    onExcluir: (Crismando) -> Unit,
    onAtualizar: (Crismando) -> Unit,
    /** Salva o formulário de edição; [onErro] recebe a mensagem (ex.: CPF repetido) e mantém a edição aberta. */
    onSalvarEdicao: (Crismando, onErro: (String) -> Unit, onSucesso: () -> Unit) -> Unit =
        { c, _, onSucesso -> onAtualizar(c); onSucesso() },
    onAbonarFaltas: () -> Unit = {},
    onVerificarBloco: suspend (numeroBloco: Int) -> StatusBlocoRifa = { StatusBlocoRifa.Disponivel },
    onVincularBloco: (crismandoId: Long, numeroBloco: Int, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDesvincularBloco: (numeroBloco: Int) -> Unit = { _ -> },
    onSalvarPagamentosBloco: (numeroBloco: Int, numerosPagos: Set<Int>) -> Unit = { _, _ -> },
    onImagemExpandidaMudou: (Boolean) -> Unit,
    navegacao: NavegacaoCrismandos? = null
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var isEditing by remember { mutableStateOf(false) }
    // O indicador "‹ 12 de 60 ›" só aparece na leitura e quando há para onde ir
    val navegacaoVisivel = navegacao?.takeIf { !isEditing && it.total > 1 }

    val edicao = remember(crismando) { EstadoEdicaoCrismando(crismando) }
    val secoes = remember { SecoesAbertas() }

    var imagemExpandida by remember { mutableStateOf(false) }

    LaunchedEffect(imagemExpandida) {
        onImagemExpandidaMudou(imagemExpandida)
    }

    var showConfirmarExclusaoDialog by remember { mutableStateOf(false) }
    var menuOpcoesAberto by remember { mutableStateOf(false) }
    var showAbonarDialog by remember { mutableStateOf(false) }
    var showOpcoesFotoDialog by remember { mutableStateOf(false) }
    var showVincularBlocoDialog by remember { mutableStateOf(false) }
    var blocoSelecionadoParaAcoes by remember { mutableStateOf<BlocoItemUI?>(null) }

    val acoesFoto = rememberAcoesFoto(crismando, onAtualizar)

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
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 80.dp)
            ) {
                // Cabeçalho
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "Editando Crismando" else "Informações do Crismando",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )

                    // Ações destrutivas ficam no menu ⋮, longe do botão principal "Editar"
                    if (!isEditing) {
                        Box {
                            IconButton(onClick = { menuOpcoesAberto = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Mais opções"
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpcoesAberto,
                                onDismissRequest = { menuOpcoesAberto = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Excluir crismando",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuOpcoesAberto = false
                                        showConfirmarExclusaoDialog = true
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = onFechar) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar detalhes")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Avatar & Nome Principal
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Com a feature desligada, o avatar some e, com ele, os únicos gatilhos
                    // do zoom da imagem e do diálogo de foto (câmera/galeria/remover).
                    if (BuildConfig.FEATURE_FOTO_CRISMANDO) {
                        AvatarCrismando(
                            crismando = crismando,
                            corDestaque = corDestaque,
                            onClick = {
                                if (!crismando.fotoUrl.isNullOrBlank()) {
                                    imagemExpandida = true
                                } else {
                                    showOpcoesFotoDialog = true
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (!isEditing) {
                        NomeCrismando(nome = crismando.nome, navegacao = navegacaoVisivel)
                    }
                }

                // Com a barra de navegação, 12dp deixa a barra centralizada entre nome e divisor
                Spacer(modifier = Modifier.height(if (navegacaoVisivel != null) 12.dp else 16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                if (isEditing) {
                    EdicaoCrismando(estado = edicao, corDestaque = corDestaque)
                } else {
                    VisualizacaoCrismando(
                        crismando = crismando,
                        secoes = secoes,
                        blocosVinculados = blocosVinculados,
                        totalFaltas = totalFaltas,
                        totalPresentes = totalPresentes,
                        totalEncontrosRealizados = totalEncontrosRealizados,
                        porcentagemPresenca = porcentagemPresenca,
                        corDestaque = corDestaque,
                        onAbonarFaltas = { showAbonarDialog = true },
                        onAbrirVincular = { showVincularBlocoDialog = true },
                        onClicarBloco = { blocoSelecionadoParaAcoes = it }
                    )
                }
            }

            // Barra Flutuante com Botões de Ação Inferiores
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEditing) {
                        BotoesEdicao(
                            corDestaque = corDestaque,
                            onSalvar = {
                                if (edicao.podeSalvar) {
                                    onSalvarEdicao(
                                        edicao.crismandoEditado(),
                                        { mensagem ->
                                            edicao.erroCpf = mensagem
                                            Toast.makeText(context, mensagem, Toast.LENGTH_LONG).show()
                                        },
                                        { isEditing = false }
                                    )
                                }
                            },
                            onCancelar = {
                                isEditing = false
                                edicao.descartar()
                            }
                        )
                    } else {
                        BotaoEditar(onEditar = { isEditing = true })
                    }
                }
            }

            // Zoom da Imagem
            if (imagemExpandida) {
                FotoAmpliada(
                    crismando = crismando,
                    onFechar = { imagemExpandida = false },
                    onTrocar = {
                        imagemExpandida = false
                        showOpcoesFotoDialog = true
                    },
                    onRemover = {
                        imagemExpandida = false
                        acoesFoto.remover()
                    }
                )
            }
        }
    }

    if (showAbonarDialog) {
        AlertDialog(
            onDismissRequest = { showAbonarDialog = false },
            title = { Text(text = "Abonar faltas passadas?", fontWeight = FontWeight.Bold) },
            text = { Text("Isso transformará todas as faltas antigas deste crismando no status 'Ainda não ingressou', removendo-as do cálculo de assiduidade.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAbonarFaltas()
                        showAbonarDialog = false
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showAbonarDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showVincularBlocoDialog) {
        DialogVincularBloco(
            nomeCrismando = crismando.nome,
            crismandoId = crismando.crismandoId,
            corDestaque = corDestaque,
            onVerificarBloco = onVerificarBloco,
            onVincularBloco = onVincularBloco,
            onDismiss = { showVincularBlocoDialog = false }
        )
    }

    blocoSelecionadoParaAcoes?.let { blocoItem ->
        DialogAcoesBloco(
            blocoItem = blocoItem,
            nomeCrismando = crismando.nome,
            corDestaque = corDestaque,
            onDismiss = { blocoSelecionadoParaAcoes = null },
            onSalvarPagamentos = onSalvarPagamentosBloco,
            onDesvincular = onDesvincularBloco
        )
    }

    if (showOpcoesFotoDialog) {
        DialogOpcoesFoto(
            hasFoto = !crismando.fotoUrl.isNullOrBlank(),
            corDestaque = corDestaque,
            onTirarFoto = acoesFoto.tirarFoto,
            onEscolherGaleria = acoesFoto.escolherDaGaleria,
            onRemoverFoto = acoesFoto.remover,
            onDismiss = { showOpcoesFotoDialog = false }
        )
    }

    if (showConfirmarExclusaoDialog) {
        DialogExclusaoCrismando(
            nomeCrismando = crismando.nome,
            blocosVinculados = blocosVinculados.map { it.numero },
            onConfirmarExclusao = { onExcluir(crismando) },
            onDismiss = { showConfirmarExclusaoDialog = false }
        )
    }
}
