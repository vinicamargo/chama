package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.TipoMovimentacao

/** Nome já usado por outro item da mesma lista (sem diferenciar maiúsculas nem espaços nas pontas). */
fun nomeRepetido(nome: String, outrosNomes: List<String>): Boolean =
    outrosNomes.any { it.trim().equals(nome.trim(), ignoreCase = true) }

@Composable
fun DialogConta(
    conta: ContaFinanceira,
    outrosNomes: List<String>,
    onSalvar: (ContaFinanceira) -> Unit,
    onFechar: () -> Unit
) {
    var nome by remember { mutableStateOf(conta.nome) }
    var ativa by remember { mutableStateOf(conta.ativa) }
    val repetido = nomeRepetido(nome, outrosNomes)

    DialogCadastro(
        titulo = if (conta.contaId == 0L) "Nova conta" else "Editar conta",
        podeSalvar = nome.isNotBlank() && !repetido,
        onSalvar = { onSalvar(conta.copy(nome = nome, ativa = ativa)) },
        onFechar = onFechar
    ) {
        CampoNome(nome, { nome = it }, repetido, placeholder = "Ex: Nubank, Espécie")
        if (conta.contaId != 0L) {
            LinhaSwitch("Ativa", "Conta inativa não aparece para novos lançamentos.", ativa) { ativa = it }
        }
    }
}

/**
 * Cria ou edita um caixa. Caixa com saldo só encerra levando o saldo para outro caixa aberto:
 * [onSalvar] recebe o caixa e o destino do saldo (nulo quando não há saldo a levar).
 */
@Composable
fun DialogCaixa(
    caixa: Caixa,
    outrosCaixas: List<Caixa>,
    saldoCentavos: Long,
    onSalvar: (Caixa, destinoDoSaldo: Long?) -> Unit,
    onFechar: () -> Unit
) {
    val outrosNomes = outrosCaixas.map { it.nome }
    var destinoDoSaldo by remember { mutableStateOf<Long?>(null) }
    var nome by remember { mutableStateOf(caixa.nome) }
    var meta by remember { mutableStateOf(caixa.metaCentavos?.let { formatarReais(it).removePrefix("R$ ") }.orEmpty()) }
    var encerrado by remember { mutableStateOf(caixa.encerrado) }
    val repetido = nomeRepetido(nome, outrosNomes)
    val metaCentavos = lerValorEmCentavos(meta)
    val metaInvalida = meta.isNotBlank() && metaCentavos == null
    val encerrandoComSaldo = encerrado && !caixa.encerrado && saldoCentavos != 0L
    val caixasAbertos = outrosCaixas.filter { !it.encerrado }

    DialogCadastro(
        titulo = if (caixa.caixaId == 0L) "Novo caixa" else "Editar caixa",
        podeSalvar = nome.isNotBlank() && !repetido && !metaInvalida && (!encerrandoComSaldo || destinoDoSaldo != null),
        onSalvar = {
            onSalvar(
                caixa.copy(nome = nome, metaCentavos = metaCentavos, encerrado = encerrado),
                destinoDoSaldo.takeIf { encerrandoComSaldo }
            )
        },
        onFechar = onFechar
    ) {
        CampoNome(nome, { nome = it }, repetido, placeholder = "Ex: Retiro março, Aparecida")
        OutlinedTextField(
            value = meta,
            onValueChange = { texto -> meta = texto.filter { it.isDigit() || it == ',' || it == '.' } },
            label = { Text("Meta (opcional)") },
            prefix = { Text("R$ ") },
            singleLine = true,
            isError = metaInvalida,
            supportingText = { Text(if (metaInvalida) "Valor inválido" else "Mostra no Painel quanto falta para alcançar.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) meta = completarCentavos(meta) }
        )
        if (caixa.caixaId != 0L) {
            LinhaSwitch(
                "Encerrado",
                "Sai das opções de lançamento; os lançamentos continuam no histórico.",
                encerrado
            ) { encerrado = it }
        }
        if (encerrandoComSaldo) {
            if (caixasAbertos.isEmpty()) {
                Text(
                    "Este caixa ainda tem ${formatarReais(saldoCentavos)} e não há outro caixa aberto para receber. " +
                        "Crie um caixa antes de encerrar este.",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text("Este caixa ainda tem ${formatarReais(saldoCentavos)}. Para onde vai o saldo?")
                SeletorOpcao(
                    rotulo = "Levar o saldo para",
                    opcoes = listOf<Pair<Long?, String>>(null to "Escolha") + caixasAbertos.map { it.caixaId to it.nome },
                    selecionado = destinoDoSaldo,
                    onSelecionar = { destinoDoSaldo = it },
                    erro = destinoDoSaldo == null
                )
            }
        }
    }
}

/** Origem (entrada) ou destino (saída) de um caixa. Tipo e caixa vêm de quem abre o diálogo. */
@Composable
fun DialogCategoria(
    categoria: CategoriaFinanceira,
    outrosNomes: List<String>,
    onSalvar: (CategoriaFinanceira) -> Unit,
    onFechar: () -> Unit
) {
    var nome by remember { mutableStateOf(categoria.nome) }
    var ativa by remember { mutableStateOf(categoria.ativa) }
    val repetido = nomeRepetido(nome, outrosNomes)
    val ehOrigem = categoria.tipo == TipoMovimentacao.ENTRADA
    val titulo = when {
        categoria.categoriaId != 0L -> if (ehOrigem) "Editar origem" else "Editar destino"
        else -> if (ehOrigem) "Nova origem" else "Novo destino"
    }

    DialogCadastro(
        titulo = titulo,
        podeSalvar = nome.isNotBlank() && !repetido,
        onSalvar = { onSalvar(categoria.copy(nome = nome.trim(), ativa = ativa)) },
        onFechar = onFechar
    ) {
        CampoNome(
            nome, { nome = it }, repetido,
            placeholder = if (ehOrigem) "Ex: Venda doces, Doação" else "Ex: Ônibus, Lanche"
        )
        if (categoria.categoriaId != 0L) {
            LinhaSwitch("Ativa", "Inativa não aparece para novos lançamentos.", ativa) { ativa = it }
        }
    }
}

@Composable
private fun DialogCadastro(
    titulo: String,
    podeSalvar: Boolean,
    onSalvar: () -> Unit,
    onFechar: () -> Unit,
    conteudo: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { conteudo() } },
        confirmButton = { TextButton(onClick = onSalvar, enabled = podeSalvar) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } }
    )
}

@Composable
private fun CampoNome(nome: String, onAlterar: (String) -> Unit, repetido: Boolean, placeholder: String) {
    OutlinedTextField(
        value = nome,
        onValueChange = onAlterar,
        label = { Text("Nome") },
        placeholder = { Text(placeholder) },
        singleLine = true,
        isError = repetido,
        supportingText = if (repetido) {
            { Text("Já existe um item com esse nome") }
        } else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LinhaSwitch(titulo: String, descricao: String, marcado: Boolean, onAlterar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            Text(descricao, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
        }
        Switch(checked = marcado, onCheckedChange = onAlterar)
    }
}
