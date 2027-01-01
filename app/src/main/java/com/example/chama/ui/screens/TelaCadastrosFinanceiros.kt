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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.components.financeiro.DialogCaixa
import com.example.chama.ui.components.financeiro.DialogCategoria
import com.example.chama.ui.components.financeiro.DialogConta
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.ui.components.financeiro.saldoPorCaixa
import java.time.LocalDate

/** Cadastros do financeiro. Nada é excluído: caixa é encerrado, conta e categoria são desativadas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaCadastrosFinanceiros(viewModel: FinanceiroViewModel, hoje: LocalDate, onVoltar: () -> Unit) {
    val caixas by viewModel.caixas.collectAsState()
    val categorias by viewModel.categorias.collectAsState()
    val contas by viewModel.contas.collectAsState()
    val movimentacoes by viewModel.movimentacoes.collectAsState()
    val saldos = remember(movimentacoes) { saldoPorCaixa(movimentacoes) }
    val nomeCaixa = remember(caixas) { caixas.associate { it.caixaId to it.nome } }

    var caixaEmEdicao by remember { mutableStateOf<Caixa?>(null) }
    var categoriaEmEdicao by remember { mutableStateOf<CategoriaFinanceira?>(null) }
    var contaEmEdicao by remember { mutableStateOf<ContaFinanceira?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Caixas, categorias e contas", fontWeight = FontWeight.Bold) },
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
                    descricao = "Para que o dinheiro serve: retiro, viagem, espórtula…",
                    onAdicionar = { caixaEmEdicao = Caixa(nome = "") }
                )
            }
            items(caixas, key = { "caixa-${it.caixaId}" }) { caixa ->
                ItemCadastro(
                    titulo = caixa.nome,
                    detalhe = listOfNotNull(
                        "Saldo ${formatarReais(saldos[caixa.caixaId] ?: 0L)}",
                        caixa.metaCentavos?.let { "meta de ${formatarReais(it)}" },
                        "Encerrado".takeIf { caixa.encerrado }
                    ).joinToString(" · ").ifEmpty { null },
                    apagado = caixa.encerrado,
                    onClick = { caixaEmEdicao = caixa }
                )
            }

            item {
                TituloComAdicionar(
                    titulo = "Origem / destino",
                    descricao = "De onde vem ou para onde vai: venda de doces, ônibus… Pode preencher tipo e caixa sozinha.",
                    onAdicionar = { categoriaEmEdicao = CategoriaFinanceira(nome = "") }
                )
            }
            items(categorias, key = { "categoria-${it.categoriaId}" }) { categoria ->
                ItemCadastro(
                    titulo = categoria.nome,
                    detalhe = listOfNotNull(
                        categoria.tipoPadrao?.rotulo,
                        categoria.caixaPadraoId?.let { nomeCaixa[it] },
                        "Inativa".takeIf { !categoria.ativa }
                    ).joinToString(" · ").ifEmpty { null },
                    apagado = !categoria.ativa,
                    onClick = { categoriaEmEdicao = categoria }
                )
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
    categoriaEmEdicao?.let { categoria ->
        DialogCategoria(
            categoria = categoria,
            outrosNomes = categorias.filter { it.categoriaId != categoria.categoriaId }.map { it.nome },
            caixas = caixas,
            onSalvar = {
                viewModel.salvarCategoria(it)
                categoriaEmEdicao = null
            },
            onFechar = { categoriaEmEdicao = null }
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
private fun TituloComAdicionar(titulo: String, descricao: String, onAdicionar: () -> Unit) {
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
private fun ItemCadastro(titulo: String, detalhe: String?, apagado: Boolean, onClick: () -> Unit) {
    val cor = if (apagado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    ListItem(
        headlineContent = { Text(titulo, color = cor) },
        supportingContent = detalhe?.let { { Text(it) } },
        modifier = Modifier.clickable(onClickLabel = "Editar", onClick = onClick)
    )
}
