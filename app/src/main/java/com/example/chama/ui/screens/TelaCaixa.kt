package com.example.chama.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.components.financeiro.DialogCaixa
import com.example.chama.ui.components.financeiro.DialogCategoria
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.financeiro.saldoPorCaixa
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/** Um caixa: saldo, meta, e as origens (entradas) e destinos (saídas) oferecidos nos lançamentos dele. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaCaixa(viewModel: FinanceiroViewModel, caixaId: Long, hoje: LocalDate, onVoltar: () -> Unit) {
    val caixas by viewModel.caixas.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val movimentacoes by viewModel.movimentacoes.collectAsStateWithLifecycle()
    val caixa = caixas.find { it.caixaId == caixaId }
    val saldo = remember(movimentacoes) { saldoPorCaixa(movimentacoes)[caixaId] ?: 0L }
    val doCaixa = categorias.filter { it.caixaId == caixaId }

    var editandoCaixa by remember { mutableStateOf(false) }
    var categoriaEmEdicao by remember { mutableStateOf<CategoriaFinanceira?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(caixa?.nome.orEmpty(), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    if (caixa != null) {
                        IconButton(onClick = { editandoCaixa = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar caixa")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (caixa == null) return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                ListItem(
                    headlineContent = {
                        Text(
                            formatarReais(saldo),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                "Saldo",
                                caixa.metaCentavos?.let { "meta de ${formatarReais(it)}" },
                                "Encerrado".takeIf { caixa.encerrado }
                            ).joinToString(" · ")
                        )
                    }
                )
            }
            TipoMovimentacao.entries.forEach { tipo ->
                val ehEntrada = tipo == TipoMovimentacao.ENTRADA
                item(key = "titulo-$tipo") {
                    TituloComAdicionar(
                        titulo = if (ehEntrada) "Origens (entradas)" else "Destinos (saídas)",
                        descricao = if (ehEntrada) "De onde vem o dinheiro deste caixa: venda de doces, doação…"
                        else "Para onde vai o dinheiro deste caixa: ônibus, lanche…",
                        onAdicionar = {
                            categoriaEmEdicao = CategoriaFinanceira(nome = "", tipo = tipo, caixaId = caixaId)
                        }
                    )
                }
                val lista = doCaixa.filter { it.tipo == tipo }
                if (lista.isEmpty()) {
                    item(key = "vazio-$tipo") {
                        Text(
                            "Nenhuma ainda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                items(lista, key = { "categoria-${it.categoriaId}" }) { categoria ->
                    ItemCadastro(
                        titulo = categoria.nome,
                        detalhe = "Inativa".takeIf { !categoria.ativa },
                        apagado = !categoria.ativa,
                        onClick = { categoriaEmEdicao = categoria }
                    )
                }
            }
        }
    }

    if (editandoCaixa && caixa != null) {
        DialogCaixa(
            caixa = caixa,
            outrosCaixas = caixas.filter { it.caixaId != caixa.caixaId },
            saldoCentavos = saldo,
            onSalvar = { editado, destinoDoSaldo ->
                if (editado.encerrado && !caixa.encerrado) viewModel.encerrarCaixa(editado, destinoDoSaldo, hoje)
                else viewModel.salvarCaixa(editado)
                editandoCaixa = false
            },
            onFechar = { editandoCaixa = false }
        )
    }
    categoriaEmEdicao?.let { categoria ->
        DialogCategoria(
            categoria = categoria,
            outrosNomes = doCaixa
                .filter { it.tipo == categoria.tipo && it.categoriaId != categoria.categoriaId }
                .map { it.nome },
            onSalvar = {
                viewModel.salvarCategoria(it)
                categoriaEmEdicao = null
            },
            onFechar = { categoriaEmEdicao = null }
        )
    }
}
