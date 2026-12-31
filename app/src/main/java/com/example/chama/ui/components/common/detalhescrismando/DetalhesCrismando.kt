package com.example.chama.ui.components.common.detalhescrismando

import android.widget.Toast
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.StatusBlocoRifa
import com.example.chama.ui.VinculoBlocoResult
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogAcoesBloco
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogExclusaoCrismando
import com.example.chama.BuildConfig
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogOpcoesFoto
import com.example.chama.ui.components.common.detalhescrismando.dialog.DialogVincularBloco
import com.example.chama.ui.components.common.detalhescrismando.section.CardsContato
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoDadosPessoais
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoFiliacaoResidencia
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoFrequencia
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoRifasVinculadas
import com.example.chama.ui.components.common.detalhescrismando.section.SecaoSacramentos
import com.example.chama.utils.DataVisualTransformation
import com.example.chama.utils.FileUtils
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class BlocoItemUI(
    val numero: Int,
    val estaPago: Boolean,
    val rifasPagas: Int = if (estaPago) 10 else 0,
    val totalRifas: Int = 10,
    /** Rifas do bloco, usadas no diálogo de pagamento por número. */
    val rifas: List<Rifa> = emptyList()
) {
    /** Parte das rifas paga, mas não todas. */
    val parcial: Boolean get() = !estaPago && rifasPagas > 0
}

/** Posição no carrossel de detalhes e ações para ir ao anterior/próximo crismando. */
data class NavegacaoCrismandos(
    val posicao: Int,
    val total: Int,
    val onAnterior: () -> Unit,
    val onProximo: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetalhesCrismandoContainer(
    crismando: Crismando,
    viewModel: MainViewModel,
    onFechar: () -> Unit,
    modifier: Modifier = Modifier,
    listaCrismandos: List<Crismando> = emptyList(),
    onExcluidoComSucesso: () -> Unit = onFechar
) {
    var imagemExpandidaGlobal by remember { mutableStateOf(false) }

    if (listaCrismandos.isNotEmpty()) {
        val total = listaCrismandos.size
        val indexInicial = remember(crismando.crismandoId, listaCrismandos) {
            listaCrismandos.indexOfFirst { it.crismandoId == crismando.crismandoId }.coerceAtLeast(0)
        }

        val contagemVirtual = total * 1000
        val paginaInicialVirtual = (contagemVirtual / 2) - ((contagemVirtual / 2) % total) + indexInicial

        val pagerState = rememberPagerState(
            initialPage = paginaInicialVirtual,
            pageCount = { contagemVirtual }
        )
        val scope = rememberCoroutineScope()

        HorizontalPager(
            state = pagerState,
            modifier = modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            userScrollEnabled = !imagemExpandidaGlobal
        ) { paginaVirtual ->
            val indexReal = paginaVirtual % total
            val crismandoAtual = listaCrismandos[indexReal]

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                DetalhesCrismandoItemCarrossel(
                    crismando = crismandoAtual,
                    viewModel = viewModel,
                    onFechar = onFechar,
                    onExcluidoComSucesso = onExcluidoComSucesso,
                    onImagemExpandidaMudou = { expandida ->
                        imagemExpandidaGlobal = expandida
                    },
                    navegacao = NavegacaoCrismandos(
                        posicao = indexReal + 1,
                        total = total,
                        onAnterior = { scope.launch { pagerState.animateScrollToPage(paginaVirtual - 1) } },
                        onProximo = { scope.launch { pagerState.animateScrollToPage(paginaVirtual + 1) } }
                    )
                )
            }
        }
    } else {
        DetalhesCrismandoItemCarrossel(
            crismando = crismando,
            viewModel = viewModel,
            onFechar = onFechar,
            onExcluidoComSucesso = onExcluidoComSucesso,
            modifier = modifier,
            onImagemExpandidaMudou = {}
        )
    }
}

@Composable
private fun DetalhesCrismandoItemCarrossel(
    crismando: Crismando,
    viewModel: MainViewModel,
    onFechar: () -> Unit,
    onExcluidoComSucesso: () -> Unit,
    modifier: Modifier = Modifier,
    onImagemExpandidaMudou: (Boolean) -> Unit,
    navegacao: NavegacaoCrismandos? = null
) {
    val listaRifas by viewModel.listaRifas.collectAsState()
    val diasComChamada by viewModel.diasComChamada.collectAsState()
    val todasPresencas by viewModel.todasPresencas.collectAsState()

    val blocos = remember(listaRifas, crismando) {
        listaRifas
            .filter { it.vendedorId == crismando.crismandoId }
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

    val dataDeHoje = viewModel.dataDeHoje
    val datasAteHoje = remember(diasComChamada) {
        diasComChamada.filter { runCatching { LocalDate.parse(it) <= dataDeHoje }.getOrDefault(false) }
    }

    val presencasDoCrismando = remember(todasPresencas, crismando, datasAteHoje) {
        todasPresencas.filter { it.crismandoId == crismando.crismandoId && it.data in datasAteHoje }
    }

    val totalEncontros = datasAteHoje.size
    val totalPresentes = presencasDoCrismando.count { it.status != StatusPresenca.FALTA }
    val totalFaltas = totalEncontros - totalPresentes
    val porcentagem = if (totalEncontros > 0) (totalPresentes.toFloat() / totalEncontros) * 100f else 100f

    DetalhesCrismando(
        modifier = modifier,
        crismando = crismando,
        blocosVinculados = blocos,
        totalFaltas = totalFaltas,
        totalPresentes = totalPresentes,
        totalEncontrosRealizados = totalEncontros,
        porcentagemPresenca = porcentagem,
        onFechar = onFechar,
        onExcluir = { c ->
            viewModel.excluirCrismando(c.crismandoId)
            onExcluidoComSucesso()
        },
        onAtualizar = { crismandoAtualizado ->
            viewModel.atualizarCrismando(crismandoAtualizado)
        },
        onSalvarEdicao = { crismandoAtualizado, onErro, onSucesso ->
            viewModel.atualizarCrismando(crismandoAtualizado, onSucesso = onSucesso, onErro = onErro)
        },
        onAbonarFaltas = {
            viewModel.abonarFaltasRetroativas(crismando.crismandoId)
        },
        onVerificarBloco = { bloco ->
            viewModel.checarStatusBloco(bloco, crismando.crismandoId)
        },
        onVincularBloco = { crismandoId, numeroBloco, onError, onSuccess ->
            viewModel.vincularVendedorAoBloco(crismandoId, numeroBloco) { resultado ->
                when (resultado) {
                    is VinculoBlocoResult.Sucesso -> onSuccess()
                    is VinculoBlocoResult.BlocoOcupado -> onError("Bloco em posse de ${resultado.nomeResponsavel}")
                    is VinculoBlocoResult.BlocoInexistente -> {
                        val msg = if (resultado.ultimoBloco > 0) {
                            "Último bloco existente: ${resultado.ultimoBloco}"
                        } else {
                            "Não há rifas cadastradas"
                        }
                        onError(msg)
                    }
                    is VinculoBlocoResult.ErroGenerico -> onError(resultado.mensagem)
                }
            }
        },
        onDesvincularBloco = { bloco ->
            viewModel.desvincularVendedorDoBloco(bloco)
        },
        onSalvarPagamentosBloco = { bloco, numerosPagos ->
            viewModel.salvarPagamentosBloco(bloco, numerosPagos)
        },
        onImagemExpandidaMudou = onImagemExpandidaMudou,
        navegacao = navegacao
    )
}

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
    val mostrarNavegacao = !isEditing && navegacao != null && navegacao.total > 1

    var nome by remember(crismando) { mutableStateOf(crismando.nome) }
    var cpf by remember(crismando) { mutableStateOf(crismando.cpf ?: "") }
    var erroCpf by remember(crismando) { mutableStateOf<String?>(null) }
    var dataNascimentoDigitos by remember(crismando) {
        val formatada = crismando.dataNascimento?.let {
            runCatching {
                val data = LocalDate.parse(it)
                data.format(DateTimeFormatter.ofPattern("ddMMyyyy"))
            }.getOrNull()
        } ?: ""
        mutableStateOf(formatada)
    }
    var celular by remember(crismando) { mutableStateOf(crismando.celular ?: "") }
    var genero by remember(crismando) { mutableStateOf(crismando.genero) }

    var cidadeNascimento by remember(crismando) { mutableStateOf(crismando.cidadeNascimento ?: "") }
    var estadoNascimento by remember(crismando) { mutableStateOf(crismando.estadoNascimento ?: "") }
    var paisNascimento by remember(crismando) { mutableStateOf(crismando.paisNascimento ?: "Brasil") }

    var endereco by remember(crismando) { mutableStateOf(crismando.endereco ?: "") }
    var cep by remember(crismando) { mutableStateOf(crismando.cep ?: "") }
    var cidadeAtual by remember(crismando) { mutableStateOf(crismando.cidadeAtual ?: "Santo André") }

    var nomePai by remember(crismando) { mutableStateOf(crismando.nomePai ?: "") }
    var nomeMae by remember(crismando) { mutableStateOf(crismando.nomeMae ?: "") }
    var relacionamentoResponsavel by remember(crismando) { mutableStateOf(crismando.relacionamentoResponsavel ?: "") }
    var celularResponsavel by remember(crismando) { mutableStateOf(crismando.celularResponsavel ?: "") }

    var isBatizado by remember(crismando) { mutableStateOf(crismando.isBatizado) }
    // Não batizado não herda o default true do banco: a escolha da Diocese fica explícita
    var batizadoNaDiocese by remember(crismando) { mutableStateOf(crismando.isBatizado && crismando.batizadoNaDiocese) }
    var paroquiaBatismo by remember(crismando) { mutableStateOf(crismando.paroquiaBatismo ?: "") }
    var cidadeBatismo by remember(crismando) { mutableStateOf(crismando.cidadeBatismo ?: "") }
    var certidaoEntregue by remember(crismando) { mutableStateOf(crismando.certidaoBatismoEntregue) }
    var certidaoBatismoUrl by remember(crismando) { mutableStateOf(crismando.certidaoBatismoUrl ?: "") }
    var temPrimeiraComunhao by remember(crismando) { mutableStateOf(crismando.temPrimeiraComunhao) }

    fun parseDataParaIso(digitos: String): String? {
        return runCatching {
            if (digitos.length == 8) {
                val dtf = DateTimeFormatter.ofPattern("ddMMyyyy")
                LocalDate.parse(digitos, dtf).toString()
            } else null
        }.getOrNull()
    }

    var expandirDadosPessoais by remember { mutableStateOf(false) }
    var expandirFiliacaoResidencia by remember { mutableStateOf(false) }
    var expandirSacramentos by remember { mutableStateOf(false) }
    var expandirFrequencia by remember { mutableStateOf(false) }
    var expandirRifas by remember { mutableStateOf(false) }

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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val caminhoPermanente = FileUtils.salvarFoto(
                context = context,
                uriOrigem = uri,
                nome = crismando.nome,
                dataNascimento = crismando.dataNascimento
            )
            if (caminhoPermanente != null) {
                onAtualizar(crismando.copy(fotoUrl = caminhoPermanente))
            }
        }
    }

    val cropImageLauncher = rememberLauncherForActivityResult(
        contract = CropImageContract()
    ) { result: CropImageView.CropResult ->
        if (result.isSuccessful) {
            val uriCortada: Uri? = result.uriContent ?: result.getUriFilePath(context, true)?.let { Uri.parse(it) }
            uriCortada?.let { uri ->
                val caminhoPermanente = FileUtils.salvarFoto(
                    context = context,
                    uriOrigem = uri,
                    nome = crismando.nome,
                    dataNascimento = crismando.dataNascimento
                )
                if (caminhoPermanente != null) {
                    onAtualizar(crismando.copy(fotoUrl = caminhoPermanente))
                }
            }
        }
    }

    fun iniciarRecorte(apenasCamera: Boolean = false, apenasGaleria: Boolean = false) {
        cropImageLauncher.launch(
            CropImageContractOptions(
                uri = null,
                cropImageOptions = CropImageOptions(
                    cropShape = CropImageView.CropShape.OVAL,
                    fixAspectRatio = true,
                    aspectRatioX = 1,
                    aspectRatioY = 1,
                    guidelines = CropImageView.Guidelines.ON,
                    outputCompressFormat = Bitmap.CompressFormat.JPEG,
                    outputCompressQuality = 90,
                    imageSourceIncludeCamera = !apenasGaleria,
                    imageSourceIncludeGallery = !apenasCamera
                )
            )
        )
    }

    val removerFotoLogica = {
        runCatching {
            val fotoUrl = crismando.fotoUrl
            if (fotoUrl != null) {
                val uri = Uri.parse(fotoUrl)
                if (uri.scheme == "content") {
                    context.contentResolver.delete(uri, null, null)
                } else {
                    val file = File(fotoUrl)
                    if (file.exists()) file.delete()
                }
            }
        }
        onAtualizar(crismando.copy(fotoUrl = null))
    }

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
                        Box(
                            modifier = Modifier
                                .size(135.dp)
                                .clip(CircleShape)
                                .background(corDestaque.copy(alpha = 0.2f))
                                .clickable {
                                    if (!crismando.fotoUrl.isNullOrBlank()) {
                                        imagemExpandida = true
                                    } else {
                                        showOpcoesFotoDialog = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!crismando.fotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = crismando.fotoUrl,
                                    contentDescription = "Foto de ${crismando.nome}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(68.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (!isEditing) {
                        Text(
                            text = crismando.nome,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        // Indicador "‹ 12 de 60 ›": mostra que dá para deslizar entre
                        // crismandos; as setas também navegam (o carrossel é circular).
                        if (mostrarNavegacao) {
                            // 8dp acima + ~4dp do respiro da fonte do nome ≈ 12dp abaixo até o divisor
                            Row(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Botões de 32dp (em vez dos 48dp padrão) para a barra ficar compacta
                                IconButton(
                                    onClick = navegacao.onAnterior,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Crismando anterior",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "${navegacao.posicao} de ${navegacao.total}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = navegacao.onProximo,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Próximo crismando",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Com a barra de navegação, 12dp deixa a barra centralizada entre nome e divisor
                Spacer(modifier = Modifier.height(if (mostrarNavegacao) 12.dp else 16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                if (isEditing) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Dados Pessoais",
                        style = MaterialTheme.typography.labelLarge,
                        color = corDestaque,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it },
                        label = { Text("Nome completo *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cpf,
                        onValueChange = { input ->
                            cpf = input.filter { it.isDigit() }.take(11)
                            erroCpf = null
                        },
                        label = { Text("CPF") },
                        placeholder = { Text("Apenas números") },
                        isError = erroCpf != null,
                        supportingText = erroCpf?.let { mensagem -> { Text(mensagem) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = dataNascimentoDigitos,
                        onValueChange = { input ->
                            dataNascimentoDigitos = input.filter { it.isDigit() }.take(8)
                        },
                        label = { Text("Data de Nascimento") },
                        placeholder = { Text("DD/MM/AAAA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = DataVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = celular,
                        onValueChange = { input ->
                            celular = input.filter { it.isDigit() }.take(11)
                        },
                        label = { Text("Celular do Crismando") },
                        placeholder = { Text("Ex: 11987654321") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Naturalidade e Origem",
                        style = MaterialTheme.typography.labelLarge,
                        color = corDestaque,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cidadeNascimento,
                        onValueChange = { cidadeNascimento = it },
                        label = { Text("Cidade de Nascimento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = estadoNascimento,
                        onValueChange = { estadoNascimento = it },
                        label = { Text("Estado de Nascimento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = paisNascimento,
                        onValueChange = { paisNascimento = it },
                        label = { Text("País de Nascimento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Residência e Endereço",
                        style = MaterialTheme.typography.labelLarge,
                        color = corDestaque,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = endereco,
                        onValueChange = { endereco = it },
                        label = { Text("Endereço") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cep,
                        onValueChange = { input ->
                            cep = input.filter { it.isDigit() }.take(8)
                        },
                        label = { Text("CEP") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cidadeAtual,
                        onValueChange = { cidadeAtual = it },
                        label = { Text("Cidade Atual") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Filiação e Responsável",
                        style = MaterialTheme.typography.labelLarge,
                        color = corDestaque,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nomePai,
                        onValueChange = { nomePai = it },
                        label = { Text("Nome do Pai") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nomeMae,
                        onValueChange = { nomeMae = it },
                        label = { Text("Nome da Mãe") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = relacionamentoResponsavel,
                        onValueChange = { relacionamentoResponsavel = it },
                        label = { Text("Relacionamento / Nome Responsável") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = celularResponsavel,
                        onValueChange = { input ->
                            celularResponsavel = input.filter { it.isDigit() }.take(11)
                        },
                        label = { Text("Celular do Responsável") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Vida Sacramental",
                        style = MaterialTheme.typography.labelLarge,
                        color = corDestaque,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isBatizado = !isBatizado
                                if (!isBatizado) {
                                    temPrimeiraComunhao = false
                                    batizadoNaDiocese = false
                                    certidaoEntregue = false
                                    paroquiaBatismo = ""
                                    cidadeBatismo = ""
                                    certidaoBatismoUrl = ""
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("É Batizado?", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (isBatizado) "Possui o sacramento do batismo" else "Receberá durante a catequese",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isBatizado,
                            onCheckedChange = { novoValor ->
                                isBatizado = novoValor
                                if (!novoValor) {
                                    temPrimeiraComunhao = false
                                    batizadoNaDiocese = false
                                    certidaoEntregue = false
                                    paroquiaBatismo = ""
                                    cidadeBatismo = ""
                                    certidaoBatismoUrl = ""
                                }
                            }
                        )
                    }

                    if (isBatizado) {
                        // #19: batizado na Diocese de Santo André não precisa entregar a certidão.
                        // Conferência manual, um a um, pela paróquia de batismo.
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { batizadoNaDiocese = !batizadoNaDiocese }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Batizado na Diocese de Santo André?", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (batizadoNaDiocese) {
                                        "Certidão dispensada — confira a paróquia de batismo"
                                    } else {
                                        "Precisa entregar a certidão de batismo"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = batizadoNaDiocese,
                                onCheckedChange = { batizadoNaDiocese = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { certidaoEntregue = !certidaoEntregue },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = certidaoEntregue,
                                onCheckedChange = { certidaoEntregue = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Certidão de Batismo entregue",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paroquiaBatismo,
                            onValueChange = { paroquiaBatismo = it },
                            label = { Text("Paróquia onde foi batizado") },
                            placeholder = { Text("Ex: São Geraldo Magella") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cidadeBatismo,
                            onValueChange = { cidadeBatismo = it },
                            label = { Text("Cidade / Diocese de Batismo (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isBatizado) { temPrimeiraComunhao = !temPrimeiraComunhao }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Primeira Comunhão?",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isBatizado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            )
                            Text(
                                text = when {
                                    !isBatizado -> "Requer o Batismo prévio"
                                    temPrimeiraComunhao -> "Já recebeu a 1ª Eucaristia"
                                    else -> "Receberá durante a catequese"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isBatizado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        Switch(
                            checked = temPrimeiraComunhao,
                            onCheckedChange = { temPrimeiraComunhao = it },
                            enabled = isBatizado
                        )
                    }
                } else {
                    // Contatos sempre visíveis no topo (antes era uma seção recolhível)
                    CardsContato(
                        crismando = crismando,
                        corDestaque = corDestaque,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SecaoDadosPessoais(
                        crismando = crismando,
                        corDestaque = corDestaque,
                        isExpandido = expandirDadosPessoais,
                        onToggleExpandir = { expandirDadosPessoais = !expandirDadosPessoais }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SecaoFiliacaoResidencia(
                        crismando = crismando,
                        corDestaque = corDestaque,
                        isExpandido = expandirFiliacaoResidencia,
                        onToggleExpandir = { expandirFiliacaoResidencia = !expandirFiliacaoResidencia }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SecaoSacramentos(
                        crismando = crismando,
                        corDestaque = corDestaque,
                        isExpandido = expandirSacramentos,
                        onToggleExpandir = { expandirSacramentos = !expandirSacramentos }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SecaoFrequencia(
                        totalPresentes = totalPresentes,
                        totalFaltas = totalFaltas,
                        totalEncontrosRealizados = totalEncontrosRealizados,
                        porcentagemPresenca = porcentagemPresenca,
                        corDestaque = corDestaque,
                        isExpandido = expandirFrequencia,
                        onToggleExpandir = { expandirFrequencia = !expandirFrequencia }
                    )

                    if (expandirFrequencia && totalPresentes == 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showAbonarDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Abonar Início Tardio (Limpar Faltas)")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    SecaoRifasVinculadas(
                        blocosVinculados = blocosVinculados,
                        corDestaque = corDestaque,
                        isExpandido = expandirRifas,
                        onToggleExpandir = { expandirRifas = !expandirRifas },
                        onAbrirVincular = { showVincularBlocoDialog = true },
                        onClicarBloco = { blocoItem -> blocoSelecionadoParaAcoes = blocoItem }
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
                        OutlinedButton(
                            onClick = {
                                if (nome.isNotBlank()) {
                                    val crismandoAtualizado = crismando.copy(
                                        nome = nome.trim(),
                                        cpf = cpf.trim().ifBlank { null },
                                        dataNascimento = parseDataParaIso(dataNascimentoDigitos),
                                        celular = celular.trim().ifBlank { null },
                                        genero = genero,
                                        cidadeNascimento = cidadeNascimento.trim().ifBlank { null },
                                        estadoNascimento = estadoNascimento.trim().ifBlank { null },
                                        paisNascimento = paisNascimento.trim().ifBlank { "Brasil" },
                                        endereco = endereco.trim().ifBlank { null },
                                        cep = cep.trim().ifBlank { null },
                                        cidadeAtual = cidadeAtual.trim().ifBlank { "Santo André" },
                                        nomePai = nomePai.trim().ifBlank { null },
                                        nomeMae = nomeMae.trim().ifBlank { null },
                                        relacionamentoResponsavel = relacionamentoResponsavel.trim().ifBlank { null },
                                        celularResponsavel = celularResponsavel.trim().ifBlank { null },
                                        isBatizado = isBatizado,
                                        batizadoNaDiocese = isBatizado && batizadoNaDiocese,
                                        paroquiaBatismo = if (isBatizado) paroquiaBatismo.trim().ifBlank { null } else null,
                                        cidadeBatismo = if (isBatizado) cidadeBatismo.trim().ifBlank { null } else null,
                                        certidaoBatismoEntregue = if (isBatizado) certidaoEntregue else false,
                                        certidaoBatismoUrl = if (isBatizado) certidaoBatismoUrl.trim().ifBlank { null } else null,
                                        temPrimeiraComunhao = if (isBatizado) temPrimeiraComunhao else false
                                    )
                                    onSalvarEdicao(
                                        crismandoAtualizado,
                                        { mensagem ->
                                            erroCpf = mensagem
                                            Toast.makeText(context, mensagem, Toast.LENGTH_LONG).show()
                                        },
                                        { isEditing = false }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = corDestaque,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar")
                        }

                        OutlinedButton(
                            onClick = {
                                isEditing = false
                                erroCpf = null
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancelar")
                        }
                    } else {
                        // "Editar" é a ação principal; "Excluir" foi para o menu ⋮ do cabeçalho
                        OutlinedButton(
                            onClick = { isEditing = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Editar")
                        }
                    }
                }
            }

            // Zoom da Imagem
            if (imagemExpandida) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.95f))
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { imagemExpandida = false })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = crismando.fotoUrl,
                        contentDescription = "Foto ampliada de ${crismando.nome}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { })
                            },
                        contentScale = ContentScale.Crop
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { })
                            }
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagemExpandida = false
                                showOpcoesFotoDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.DarkGray.copy(alpha = 0.6f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Trocar")
                        }

                        OutlinedButton(
                            onClick = {
                                imagemExpandida = false
                                removerFotoLogica()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.DarkGray.copy(alpha = 0.6f),
                                contentColor = Color.Red
                            )
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remover")
                        }
                    }
                }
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
            onTirarFoto = { iniciarRecorte(apenasCamera = true) },
            onEscolherGaleria = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoverFoto = { removerFotoLogica() },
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