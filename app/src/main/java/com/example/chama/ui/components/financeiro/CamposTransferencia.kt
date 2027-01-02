package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.ContaFinanceira

/** Campos da transferência dentro do formulário de lançamento. */
@Composable
internal fun CamposTransferencia(
    hoje: java.time.LocalDate,
    contas: List<ContaFinanceira>,
    caixas: List<Caixa>,
    valorInicial: String,
    onSalvar: (FormularioTransferencia) -> Unit
) {
    val contasAtivas = contas.filter { it.ativa }
    var form by remember {
        mutableStateOf(
            FormularioTransferencia(
                data = hoje,
                valorTexto = valorInicial,
                contaOrigemId = contasAtivas.getOrNull(1)?.contaId ?: contasAtivas.firstOrNull()?.contaId,
                contaDestinoId = contasAtivas.firstOrNull()?.contaId
            )
        )
    }
    var tentouSalvar by remember { mutableStateOf(false) }
    val erro = form.erro(hoje)
    val opcoesConta = contasAtivas.map { it.contaId to it.nome }
    val opcoesCaixa = listOf<Pair<Long?, String>>(null to "Sem caixa") +
        caixas.filter { !it.encerrado }.map { it.caixaId to it.nome }

    Text(
        "Dinheiro que muda de lugar, como o depósito da espécie no banco. Mexe nos saldos, mas não conta como entrada nem saída.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = form.valorTexto,
        onValueChange = { texto -> form = form.copy(valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text("Valor") },
        prefix = { Text("R$ ") },
        placeholder = { Text("0,00") },
        singleLine = true,
        isError = tentouSalvar && form.valorCentavos == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (!it.isFocused) form = form.copy(valorTexto = completarCentavos(form.valorTexto)) }
    )

    CampoData(rotulo = "Data", data = form.data, ate = hoje, onAlterar = { form = form.copy(data = it) })

    SeletorOpcao(
        rotulo = "De (conta)",
        opcoes = opcoesConta,
        selecionado = form.contaOrigemId,
        onSelecionar = { form = form.copy(contaOrigemId = it) }
    )
    SeletorOpcao(
        rotulo = "Para (conta)",
        opcoes = opcoesConta,
        selecionado = form.contaDestinoId,
        onSelecionar = { form = form.copy(contaDestinoId = it) }
    )
    SeletorOpcao(
        rotulo = "Caixa",
        opcoes = opcoesCaixa,
        selecionado = form.caixaOrigemId,
        onSelecionar = { form = form.copy(caixaOrigemId = it) }
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Checkbox(checked = form.mesmoCaixa, onCheckedChange = { form = form.copy(mesmoCaixa = it) })
        Text("Continua no mesmo caixa")
    }
    if (!form.mesmoCaixa) {
        SeletorOpcao(
            rotulo = "Para o caixa",
            opcoes = opcoesCaixa,
            selecionado = form.caixaDestinoId,
            onSelecionar = { form = form.copy(caixaDestinoId = it) }
        )
    }

    OutlinedTextField(
        value = form.descricao,
        onValueChange = { form = form.copy(descricao = it) },
        label = { Text("Detalhamento") },
        placeholder = { Text("Ex: Depósito da espécie") },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = form.observacao,
        onValueChange = { form = form.copy(observacao = it) },
        label = { Text("Observação") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )

    if (tentouSalvar && erro != null) {
        Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    Button(
        onClick = {
            tentouSalvar = true
            if (erro == null) onSalvar(form)
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Salvar transferência") }
}
