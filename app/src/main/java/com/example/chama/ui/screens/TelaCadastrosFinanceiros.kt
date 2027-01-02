package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.components.financeiro.DialogCaixa
import com.example.chama.ui.components.financeiro.DialogConta
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.financeiro.saldoPorCaixa
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/**
 * Caixas e contas. Nada é excluído: caixa é encerrado, conta é desativada.
 * Tocar num caixa abre a tela dele, onde ficam as origens e os destinos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaCadastrosFinanceiros(
    viewModel: FinanceiroViewModel,
    hoje: LocalDate,
    onAbrirCaixa: (Long) -> Unit,
    onVoltar: () -> Unit
) {
    val caixas by viewModel.caixas.collectAsStateWithLifecycle()
    val contas by viewModel.contas.collectAsStateWithLifecycle()
    val movimentacoes by viewModel.movimentacoes.collectAsStateWithLifecycle()
    val saldos = remember(movimentacoes) { saldoPorCaixa(movimentacoes) }

    var caixaEmEdicao by remember { mutableStateOf<Caixa?>(null) }
    var mostrarEncerrados by rememberSaveable { mutableStateOf(false) }
    var contaEmEdicao by remember { mutableStateOf<ContaFinanceira?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Caixas e contas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                TituloComAdicionar(
                    titulo = "Caixas",
                    descricao = "Para que o dinheiro serve: retiro, viagem, espórtula… Toque para ver as origens e destinos.",
                    onAdicionar = { caixaEmEdicao = Caixa(nome = "") }
                )
            }
            items(caixas.filter { mostrarEncerrados || !it.encerrado }, key = { "caixa-${it.caixaId}" }) { caixa ->
                ItemCadastro(
                    titulo = caixa.nome,
                    detalhe = listOfNotNull(
                        "Saldo ${formatarReais(saldos[caixa.caixaId] ?: 0L)}",
                        caixa.metaCentavos?.let { "meta de ${formatarReais(it)}" },
                        "Encerrado".takeIf { caixa.encerrado }
                    ).joinToString(" · ").ifEmpty { null },
                    apagado = caixa.encerrado,
                    onClick = { onAbrirCaixa(caixa.caixaId) }
                )
            }
            if (caixas.any { it.encerrado }) {
                item {
                    TextButton(
                        onClick = { mostrarEncerrados = !mostrarEncerrados },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(if (mostrarEncerrados) "Esconder caixas encerrados" else "Mostrar caixas encerrados")
                    }
                }
            }

            item {
                TituloComAdicionar(
                    titulo = "Contas",
                    descricao = "Onde o dinheiro está: banco ou espécie.",
                    onAdicionar = { contaEmEdicao = ContaFinanceira(nome = "") }
                )
            }
            items(contas, key = { "conta-${it.contaId}" }) { conta ->
                ItemCadastro(
                    titulo = conta.nome,
                    detalhe = "Inativa".takeIf { !conta.ativa },
                    apagado = !conta.ativa,
                    onClick = { contaEmEdicao = conta }
                )
            }
        }
    }

    caixaEmEdicao?.let { caixa ->
        DialogCaixa(
            caixa = caixa,
            outrosCaixas = caixas.filter { it.caixaId != caixa.caixaId },
            saldoCentavos = saldos[caixa.caixaId] ?: 0L,
            onSalvar = { editado, destinoDoSaldo ->
                if (editado.encerrado && !caixa.encerrado) viewModel.encerrarCaixa(editado, destinoDoSaldo, hoje)
                else viewModel.salvarCaixa(editado)
                caixaEmEdicao = null
            },
            onFechar = { caixaEmEdicao = null }
        )
    }
    contaEmEdicao?.let { conta ->
        DialogConta(
            conta = conta,
            outrosNomes = contas.filter { it.contaId != conta.contaId }.map { it.nome },
            onSalvar = {
                viewModel.salvarConta(it)
                contaEmEdicao = null
            },
            onFechar = { contaEmEdicao = null }
        )
    }
}

@Composable
internal fun TituloComAdicionar(titulo: String, descricao: String, onAdicionar: () -> Unit) {
    HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            titulo,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        TextButton(onClick = onAdicionar) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Adicionar")
        }
    }
    Text(
        descricao,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
internal fun ItemCadastro(titulo: String, detalhe: String?, apagado: Boolean, onClick: () -> Unit) {
    val cor = if (apagado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    ListItem(
        headlineContent = { Text(titulo, color = cor) },
        supportingContent = detalhe?.let { { Text(it) } },
        modifier = Modifier.clickable(onClickLabel = "Editar", onClick = onClick)
    )
}
