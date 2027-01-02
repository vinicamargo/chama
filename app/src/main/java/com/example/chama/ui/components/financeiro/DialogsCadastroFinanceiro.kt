package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
 * Cria ou edita um caixa. Ao encerrar um caixa com saldo, oferece levar o saldo para outro caixa:
 * [onSalvar] recebe o caixa e o destino do saldo (nulo: o saldo fica onde está).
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

    DialogCadastro(
        titulo = if (caixa.caixaId == 0L) "Novo caixa" else "Editar caixa",
        podeSalvar = nome.isNotBlank() && !repetido && !metaInvalida,
        onSalvar = {
            val encerrando = encerrado && !caixa.encerrado
            onSalvar(
                caixa.copy(nome = nome, metaCentavos = metaCentavos, encerrado = encerrado),
                destinoDoSaldo.takeIf { encerrando && saldoCentavos != 0L }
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
        if (encerrado && !caixa.encerrado && saldoCentavos != 0L) {
            Text("Este caixa ainda tem ${formatarReais(saldoCentavos)}.")
            SeletorOpcao(
                rotulo = "Levar o saldo para",
                opcoes = listOf<Pair<Long?, String>>(null to "Deixar neste caixa") + outrosCaixas
                    .filter { !it.encerrado }
                    .map { it.caixaId to it.nome },
                selecionado = destinoDoSaldo,
                onSelecionar = { destinoDoSaldo = it }
            )
        }
    }
}

@Composable
fun DialogCategoria(
    categoria: CategoriaFinanceira,
    outrosNomes: List<String>,
    caixas: List<Caixa>,
    onSalvar: (CategoriaFinanceira) -> Unit,
    onFechar: () -> Unit
) {
    var nome by remember { mutableStateOf(categoria.nome) }
    var tipo by remember { mutableStateOf(categoria.tipoPadrao) }
    var caixaId by remember { mutableStateOf(categoria.caixaPadraoId) }
    var ativa by remember { mutableStateOf(categoria.ativa) }
    val repetido = nomeRepetido(nome, outrosNomes)

    DialogCadastro(
        titulo = if (categoria.categoriaId == 0L) "Nova origem / destino" else "Editar origem / destino",
        podeSalvar = nome.isNotBlank() && !repetido,
        onSalvar = { onSalvar(categoria.copy(nome = nome, tipoPadrao = tipo, caixaPadraoId = caixaId, ativa = ativa)) },
        onFechar = onFechar
    ) {
        CampoNome(nome, { nome = it }, repetido, placeholder = "Ex: Venda doces, Ônibus")
        Text("Ao escolher esta opção num lançamento, o app já preenche:")
        SeletorOpcao(
            rotulo = "Tipo",
            opcoes = listOf<Pair<TipoMovimentacao?, String>>(null to "Não preencher") +
                TipoMovimentacao.entries.map { it to it.rotulo },
            selecionado = tipo,
            onSelecionar = { tipo = it }
        )
        SeletorOpcao(
            rotulo = "Caixa",
            opcoes = listOf<Pair<Long?, String>>(null to "Não preencher") + caixas
                .filter { !it.encerrado || it.caixaId == caixaId }
                .map { it.caixaId to it.nome },
            selecionado = caixaId,
            onSelecionar = { caixaId = it }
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
