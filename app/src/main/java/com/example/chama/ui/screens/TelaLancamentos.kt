package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.components.financeiro.SheetLancamento
import com.example.chama.ui.components.financeiro.agruparPorMes
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.ui.components.financeiro.rotuloMes
import com.example.chama.ui.components.financeiro.validas
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM")

/** Histórico de lançamentos por mês, com o formulário para lançar, editar e cancelar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLancamentos(
    viewModel: FinanceiroViewModel,
    hoje: LocalDate,
    onIrParaCadastros: () -> Unit,
    onVoltar: () -> Unit
) {
    val movimentacoes by viewModel.movimentacoes.collectAsState()
    val contas by viewModel.contas.collectAsState()
    val caixas by viewModel.caixas.collectAsState()
    val categorias by viewModel.categorias.collectAsState()

    val nomeConta = remember(contas) { contas.associate { it.contaId to it.nome } }
    val nomeCaixa = remember(caixas) { caixas.associate { it.caixaId to it.nome } }
    val nomeCategoria = remember(categorias) { categorias.associate { it.categoriaId to it.nome } }
    val meses = remember(movimentacoes) { agruparPorMes(movimentacoes) }

    // Formulário aberto para um lançamento novo ou para editar um existente
    var emEdicao by remember { mutableStateOf<Movimentacao?>(null) }
    var novo by remember { mutableStateOf(false) }
    var menuAberto by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lançamentos", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { menuAberto = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                        DropdownMenuItem(
                            text = { Text("Caixas, categorias e contas") },
                            onClick = {
                                menuAberto = false
                                onIrParaCadastros()
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { novo = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Lançar") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            if (movimentacoes.isEmpty()) {
                item {
                    Text(
                        "Nenhum lançamento ainda. Toque em Lançar para registrar a primeira entrada ou saída.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            meses.forEach { (mes, lista) ->
                item(key = "mes-$mes") {
                    CabecalhoMes(rotuloMes(mes), lista)
                }
                items(lista, key = { it.movimentacaoId }) { m ->
                    LinhaLancamento(
                        m = m,
                        titulo = m.categoriaId?.let { nomeCategoria[it] } ?: m.descricao ?: m.tipo.rotulo,
                        detalhe = listOfNotNull(
                            LocalDate.parse(m.data).format(FORMATO_DIA),
                            nomeConta[m.contaId],
                            m.caixaId?.let { nomeCaixa[it] },
                            m.descricao.takeIf { m.categoriaId != null },
                            m.observacao
                        ).joinToString(" · "),
                        onClick = { emEdicao = m }
                    )
                }
            }
        }
    }

    if (novo || emEdicao != null) {
        val original = emEdicao
        SheetLancamento(
            original = original,
            hoje = hoje,
            contas = contas,
            caixas = caixas,
            categorias = categorias,
            onSalvar = {
                viewModel.salvarMovimentacao(it)
                novo = false
                emEdicao = null
            },
            onCancelarLancamento = { motivo ->
                original?.let { viewModel.cancelarMovimentacao(it.movimentacaoId, motivo) }
                emEdicao = null
            },
            onFechar = {
                novo = false
                emEdicao = null
            }
        )
    }
}

@Composable
private fun CabecalhoMes(rotulo: String, lista: List<Movimentacao>) {
    val resultado = lista.validas().filter { it.transferenciaId == null }.sumOf {
        if (it.tipo == TipoMovimentacao.ENTRADA) it.valorCentavos else -it.valorCentavos
    }
    ListItem(
        headlineContent = {
            Text(rotulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        },
        trailingContent = {
            Text(
                (if (resultado > 0) "+" else "") + formatarReais(resultado),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
    HorizontalDivider()
}

@Composable
private fun LinhaLancamento(m: Movimentacao, titulo: String, detalhe: String, onClick: () -> Unit) {
    val entrada = m.tipo == TipoMovimentacao.ENTRADA
    val decoracao = if (m.cancelada) TextDecoration.LineThrough else null
    val corValor = when {
        m.cancelada -> MaterialTheme.colorScheme.onSurfaceVariant
        entrada -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    ListItem(
        headlineContent = { Text(titulo, textDecoration = decoracao) },
        supportingContent = {
            Text(
                if (m.cancelada) "Cancelado: ${m.motivoCancelamento.orEmpty()}" else detalhe,
                color = if (m.cancelada) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        },
        trailingContent = {
            Text(
                (if (entrada) "+ " else "− ") + formatarReais(m.valorCentavos),
                fontWeight = FontWeight.SemiBold,
                color = corValor,
                textDecoration = decoracao
            )
        },
        modifier = Modifier.clickable(onClickLabel = "Editar lançamento", onClick = onClick)
    )
}
