package com.example.chama.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.rifas.DialogPagamentoBloco
import com.example.chama.ui.components.rifas.PRECO_RIFA
import com.example.chama.ui.components.rifas.RIFAS_POR_BLOCO
import com.example.chama.ui.components.rifas.formatarReais

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaColaboradores(viewModel: MainViewModel) {
    val colaboradores by viewModel.listaColaboradores.collectAsState()
    val listaRifas by viewModel.listaRifas.collectAsState()

    // colaboradorId 0 = novo colaborador
    var colaboradorEmEdicao by remember { mutableStateOf<Colaborador?>(null) }
    var colaboradorParaExcluir by remember { mutableStateOf<Colaborador?>(null) }
    var blocoParaPagamento by remember { mutableStateOf<Int?>(null) }

    val rifasPorVendedor = remember(listaRifas) {
        listaRifas.filter { it.vendedorId != null }.groupBy { it.vendedorId!! }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Colaboradores") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { colaboradorEmEdicao = Colaborador(nome = "") },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Novo colaborador") }
            )
        }
    ) { innerPadding ->
        if (colaboradores.isEmpty()) {
            EstadoVazioColaboradores(modifier = Modifier.padding(innerPadding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                // Espaço extra embaixo para o botão não tampar o último card
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(colaboradores, key = { it.colaboradorId }) { colaborador ->
                    CardColaborador(
                        colaborador = colaborador,
                        rifas = rifasPorVendedor[colaborador.vendedorId].orEmpty(),
                        onEditar = { colaboradorEmEdicao = colaborador },
                        onClicarBloco = { blocoParaPagamento = it }
                    )
                }
            }
        }
    }

    colaboradorEmEdicao?.let { colaborador ->
        DialogColaborador(
            colaborador = colaborador,
            onDismiss = { colaboradorEmEdicao = null },
            onSalvar = {
                viewModel.salvarColaborador(it)
                colaboradorEmEdicao = null
            },
            onExcluir = {
                colaboradorEmEdicao = null
                colaboradorParaExcluir = colaborador
            }
        )
    }

    colaboradorParaExcluir?.let { colaborador ->
        val blocos = rifasPorVendedor[colaborador.vendedorId].orEmpty().map { it.bloco }.distinct().size
        AlertDialog(
            onDismissRequest = { colaboradorParaExcluir = null },
            title = { Text("Excluir colaborador?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        append("${colaborador.nome} será removido.")
                        if (blocos > 0) {
                            append(" ${if (blocos == 1) "O bloco dele volta" else "Os $blocos blocos dele voltam"} a ficar livre")
                            append(if (blocos == 1) "." else "s.")
                            append(" Os pagamentos já registrados são mantidos.")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.excluirColaborador(colaborador)
                        colaboradorParaExcluir = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { colaboradorParaExcluir = null }) { Text("Cancelar") }
            }
        )
    }

    blocoParaPagamento?.let { bloco ->
        DialogPagamentoBloco(
            bloco = bloco,
            rifas = listaRifas.filter { it.bloco == bloco },
            onDismiss = { blocoParaPagamento = null },
            onConfirmar = { numerosPagos ->
                viewModel.salvarPagamentosBloco(bloco, numerosPagos)
                blocoParaPagamento = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardColaborador(
    colaborador: Colaborador,
    rifas: List<Rifa>,
    onEditar: () -> Unit,
    onClicarBloco: (Int) -> Unit
) {
    val blocos = remember(rifas) { rifas.groupBy { it.bloco }.toList().sortedBy { it.first } }
    val pagas = rifas.count { it.estaPaga }
    val aReceber = rifas.size - pagas

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Editar colaborador", onClick = onEditar),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = colaborador.nome.firstOrNull()?.uppercase() ?: "?",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = colaborador.nome,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val contato = listOfNotNull(colaborador.celular?.let(::formatarCelular), colaborador.email)
                    Text(
                        text = contato.joinToString(" · ").ifBlank { "Sem contato cadastrado" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (blocos.isEmpty()) {
                Text(
                    text = "Nenhum bloco de rifa. Vincule pela tela de Rifas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    blocos.forEach { (bloco, rifasDoBloco) ->
                        ChipBlocoColaborador(bloco, rifasDoBloco, onClick = { onClicarBloco(bloco) })
                    }
                }
                Text(
                    text = buildString {
                        append("$pagas de ${rifas.size} rifas pagas")
                        if (aReceber > 0) append(" · ${formatarReais(aReceber * PRECO_RIFA)} a receber")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChipBlocoColaborador(bloco: Int, rifas: List<Rifa>, onClick: () -> Unit) {
    val status = statusDoBloco(rifas)
    val (fundo, conteudo) = coresDoStatus(status)
    val pagas = rifas.count { it.estaPaga }
    val inicio = (bloco - 1) * RIFAS_POR_BLOCO + 1

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = fundo,
        contentColor = conteudo,
        modifier = Modifier.semantics {
            contentDescription = "Bloco $bloco, ${rotuloDoStatus(status)}, $pagas de ${rifas.size} pagas. Toque para registrar pagamento"
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bloco $bloco", fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "$inicio-${inicio + RIFAS_POR_BLOCO - 1} · $pagas/${rifas.size}",
                fontSize = 10.sp,
                lineHeight = 12.sp
            )
        }
    }
}

@Composable
private fun DialogColaborador(
    colaborador: Colaborador,
    onDismiss: () -> Unit,
    onSalvar: (Colaborador) -> Unit,
    onExcluir: () -> Unit
) {
    val novo = colaborador.colaboradorId == 0L
    var nome by remember { mutableStateOf(colaborador.nome) }
    var celular by remember { mutableStateOf(colaborador.celular.orEmpty()) }
    var email by remember { mutableStateOf(colaborador.email.orEmpty()) }

    val celularInvalido = celular.isNotEmpty() && celular.length !in 10..11
    val emailInvalido = email.isNotBlank() && !EMAIL_REGEX.matches(email.trim())
    val podeSalvar = nome.isNotBlank() && !celularInvalido && !emailInvalido

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (novo) "Novo colaborador" else "Editar colaborador", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = { Text("E-mail (opcional)") },
                    singleLine = true,
                    isError = emailInvalido,
                    supportingText = if (emailInvalido) {
                        { Text("E-mail inválido") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!novo) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = onExcluir,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Excluir colaborador") }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = podeSalvar,
                onClick = {
                    onSalvar(
                        colaborador.copy(
                            nome = nome.trim(),
                            celular = celular.ifBlank { null },
                            email = email.ifBlank { null }
                        )
                    )
                }
            ) { Text("Salvar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EstadoVazioColaboradores(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Nenhum colaborador cadastrado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Cadastre catequistas e a equipe de apoio para vincular blocos de rifa a eles.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** "11912345678" → "(11) 91234-5678"; outros formatos ficam como estão. */
internal fun formatarCelular(digitos: String): String = when (digitos.length) {
    11 -> "(${digitos.take(2)}) ${digitos.substring(2, 7)}-${digitos.takeLast(4)}"
    10 -> "(${digitos.take(2)}) ${digitos.substring(2, 6)}-${digitos.takeLast(4)}"
    else -> digitos
}
