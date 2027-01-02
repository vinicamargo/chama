package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.domain.financeiro.FormularioTransferencia
import com.example.chama.domain.financeiro.TipoTransferencia
import com.example.chama.domain.financeiro.completarCentavos
import com.example.chama.domain.financeiro.formatarReais
import java.time.LocalDate

/**
 * Campos da transferência dentro do formulário de lançamento: entre caixas (mesma conta)
 * ou depósito (mesmo caixa, muda de conta). Mostra o saldo disponível e como os saldos ficam.
 */
@Composable
internal fun CamposTransferencia(
    hoje: LocalDate,
    contas: List<ContaFinanceira>,
    caixas: List<Caixa>,
    saldos: Map<Pair<Long?, Long>, Long>,
    valorInicial: String,
    onSalvar: (FormularioTransferencia) -> Unit
) {
    val contasAtivas = contas.filter { it.ativa }
    val caixasAbertos = caixas.filter { !it.encerrado }
    fun saldo(caixaId: Long?, contaId: Long?) = if (contaId == null) 0L else saldos[caixaId to contaId] ?: 0L
    fun saldoTotal(caixaId: Long?) = saldos.filterKeys { it.first == caixaId }.values.sum()
    // Conta em que o caixa tem mais dinheiro: é de onde quase sempre sai
    fun contaPrincipal(caixaId: Long?) = contasAtivas.maxByOrNull { saldo(caixaId, it.contaId) }?.contaId

    var form by remember {
        mutableStateOf(FormularioTransferencia(data = hoje, valorTexto = valorInicial, contaOrigemId = contasAtivas.firstOrNull()?.contaId))
    }
    var tentouSalvar by remember { mutableStateOf(false) }
    val erro = form.erro(hoje)
    val nomeCaixa = caixas.associate { it.caixaId to it.nome }
    val nomeConta = contas.associate { it.contaId to it.nome }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TipoTransferencia.entries.forEachIndexed { i, tipo ->
            SegmentedButton(
                selected = form.tipo == tipo,
                onClick = {
                    if (form.tipo != tipo) form = when (tipo) {
                        TipoTransferencia.ENTRE_CAIXAS -> form.copy(
                            tipo = tipo, contaOrigemId = contaPrincipal(form.caixaOrigemId), contaDestinoId = null
                        )
                        // Depósito: da espécie (segunda conta) para o banco (primeira)
                        TipoTransferencia.DEPOSITO -> form.copy(
                            tipo = tipo,
                            contaOrigemId = contasAtivas.getOrNull(1)?.contaId,
                            contaDestinoId = contasAtivas.firstOrNull()?.contaId,
                            caixaDestinoId = null
                        )
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(i, TipoTransferencia.entries.size)
            ) { Text(tipo.rotulo) }
        }
    }

    Text(
        when (form.tipo) {
            TipoTransferencia.ENTRE_CAIXAS -> "O dinheiro fica na mesma conta, mas passa a ser de outro caixa."
            TipoTransferencia.DEPOSITO -> "O dinheiro continua no mesmo caixa, só muda de conta (ex: espécie depositada no banco)."
        } + " Mexe nos saldos, mas não conta como entrada nem saída.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    when (form.tipo) {
        TipoTransferencia.ENTRE_CAIXAS -> {
            SeletorOpcao(
                rotulo = "De qual caixa",
                opcoes = listOf<Pair<Long?, String>>(null to "Escolha") +
                    caixasAbertos.map { it.caixaId to "${it.nome} · ${formatarReais(saldoTotal(it.caixaId))}" },
                selecionado = form.caixaOrigemId,
                onSelecionar = { id ->
                    form = form.copy(
                        caixaOrigemId = id,
                        contaOrigemId = contaPrincipal(id),
                        caixaDestinoId = form.caixaDestinoId.takeIf { it != id }
                    )
                },
                erro = tentouSalvar && form.caixaOrigemId == null
            )
            SeletorOpcao(
                rotulo = "Conta onde o dinheiro está",
                opcoes = contasAtivas.map { it.contaId to "${it.nome} · ${formatarReais(saldo(form.caixaOrigemId, it.contaId))}" },
                selecionado = form.contaOrigemId,
                onSelecionar = { form = form.copy(contaOrigemId = it) }
            )
            SeletorOpcao(
                rotulo = "Para qual caixa",
                opcoes = listOf<Pair<Long?, String>>(null to "Escolha") + caixasAbertos
                    .filter { it.caixaId != form.caixaOrigemId }
                    .map { it.caixaId to "${it.nome} · ${formatarReais(saldoTotal(it.caixaId))}" },
                selecionado = form.caixaDestinoId,
                onSelecionar = { form = form.copy(caixaDestinoId = it) },
                erro = tentouSalvar && form.caixaDestinoId == null
            )
        }
        TipoTransferencia.DEPOSITO -> {
            SeletorOpcao(
                rotulo = "De (conta)",
                opcoes = contasAtivas.map { it.contaId to it.nome },
                selecionado = form.contaOrigemId,
                onSelecionar = { form = form.copy(contaOrigemId = it) }
            )
            SeletorOpcao(
                rotulo = "Para (conta)",
                opcoes = contasAtivas.map { it.contaId to it.nome },
                selecionado = form.contaDestinoId,
                onSelecionar = { form = form.copy(contaDestinoId = it) }
            )
            val contaDe = nomeConta[form.contaOrigemId].orEmpty()
            SeletorOpcao(
                rotulo = "Caixa do dinheiro",
                opcoes = listOf<Pair<Long?, String>>(null to "Escolha") + caixasAbertos.map {
                    it.caixaId to "${it.nome} · ${formatarReais(saldo(it.caixaId, form.contaOrigemId))} em $contaDe"
                },
                selecionado = form.caixaOrigemId,
                onSelecionar = { form = form.copy(caixaOrigemId = it) },
                erro = tentouSalvar && form.caixaOrigemId == null
            )
        }
    }

    // Quanto o caixa de origem tem na conta de onde o dinheiro sai
    val disponivel = form.caixaOrigemId?.let { saldo(it, form.contaOrigemId) }
    val valor = form.valorCentavos
    OutlinedTextField(
        value = form.valorTexto,
        onValueChange = { texto -> form = form.copy(valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text("Valor") },
        prefix = { Text("R$ ") },
        placeholder = { Text("0,00") },
        singleLine = true,
        isError = tentouSalvar && valor == null,
        supportingText = disponivel?.let {
            {
                val passou = valor != null && valor > it
                Text(
                    if (passou) "Maior que o disponível (${formatarReais(it)})" else "Disponível: ${formatarReais(it)}",
                    color = if (passou) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        trailingIcon = if (disponivel != null && disponivel > 0) {
            { TextButton(onClick = { form = form.copy(valorTexto = formatarReais(disponivel).removePrefix("R$ ")) }) { Text("Tudo") } }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (!it.isFocused) form = form.copy(valorTexto = completarCentavos(form.valorTexto)) }
    )

    // Como os saldos ficam depois
    if (valor != null && form.caixaOrigemId != null) {
        val linhas = when (form.tipo) {
            TipoTransferencia.ENTRE_CAIXAS -> listOfNotNull(
                form.caixaOrigemId.let { it to saldoTotal(it) },
                form.caixaDestinoId?.let { it to saldoTotal(it) }
            ).mapIndexed { i, (id, atual) ->
                Triple(nomeCaixa[id].orEmpty(), atual, if (i == 0) atual - valor else atual + valor)
            }
            TipoTransferencia.DEPOSITO -> listOfNotNull(form.contaOrigemId, form.contaDestinoId).distinct()
                .mapIndexed { i, conta ->
                    val atual = saldo(form.caixaOrigemId, conta)
                    Triple(
                        "${nomeCaixa[form.caixaOrigemId].orEmpty()} em ${nomeConta[conta].orEmpty()}",
                        atual,
                        if (i == 0) atual - valor else atual + valor
                    )
                }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Depois da transferência", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            linhas.forEach { (nome, antes, depois) ->
                Text(
                    "$nome: ${formatarReais(antes)} → ${formatarReais(depois)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (depois < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    CampoData(rotulo = "Data", data = form.data, ate = hoje, onAlterar = { form = form.copy(data = it) })

    OutlinedTextField(
        value = form.descricao,
        onValueChange = { form = form.copy(descricao = it) },
        label = { Text("Detalhamento") },
        placeholder = {
            Text(if (form.tipo == TipoTransferencia.DEPOSITO) "Ex: Depósito da espécie" else "Ex: Sobra do retiro para a viagem")
        },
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
    ) { Text(if (form.tipo == TipoTransferencia.DEPOSITO) "Salvar depósito" else "Salvar transferência") }
}
