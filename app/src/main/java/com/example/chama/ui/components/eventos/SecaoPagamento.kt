package com.example.chama.ui.components.eventos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.ui.components.financeiro.CampoData
import com.example.chama.ui.components.financeiro.DialogMotivoCancelamento
import com.example.chama.ui.components.financeiro.SeletorOpcao
import com.example.chama.domain.financeiro.completarCentavos
import com.example.chama.ui.components.financeiro.corEntrada
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.financeiro.lerValorEmCentavos
import com.example.chama.domain.eventos.SituacaoPagamento
import com.example.chama.domain.eventos.diaMes
import java.time.LocalDate

/**
 * Pagamentos de uma inscrição: o devido, o pago, o que falta e cada lançamento. Registrar e excluir
 * valem na hora, sem depender do "Salvar" do formulário. [impedimento] explica por que não dá para
 * registrar (evento sem caixa ou caixa encerrado).
 */
@Composable
fun SecaoPagamento(
    situacao: SituacaoPagamento,
    pagamentos: List<Movimentacao>,
    contas: List<ContaFinanceira>,
    hoje: LocalDate,
    impedimento: String?,
    onRegistrar: (valorCentavos: Long, data: LocalDate, contaId: Long, observacao: String) -> Unit,
    onExcluir: (movimentacaoId: Long, motivo: String) -> Unit
) {
    var registrando by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf<Long?>(null) }

    HorizontalDivider()
    Text("Pagamento", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

    situacao.devidoCentavos?.let {
        LinhaValor("Devido", formatarReais(it))
        LinhaValor("Pago", formatarReais(situacao.pagoCentavos))
        LinhaValor("Falta", formatarReais(situacao.faltaCentavos))
    }

    pagamentos.forEach { pagamento ->
        val devolucao = pagamento.tipo == TipoMovimentacao.SAIDA
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Excluir pagamento") { excluindo = pagamento.movimentacaoId }
                .padding(vertical = 8.dp)
        ) {
            Text(diaMes(pagamento.data))
            Text(
                listOfNotNull(
                    contas.find { it.contaId == pagamento.contaId }?.nome,
                    "devolução".takeIf { devolucao }
                ).joinToString(" · "),
                modifier = Modifier.weight(1f)
            )
            Text(
                (if (devolucao) "-" else "") + formatarReais(pagamento.valorCentavos),
                color = if (devolucao) MaterialTheme.colorScheme.error else corEntrada(),
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (impedimento != null) {
        Text(impedimento, style = MaterialTheme.typography.bodySmall)
    } else {
        BotaoContorno(onClick = { registrando = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Registrar pagamento")
        }
    }

    if (registrando) {
        DialogPagamento(
            faltaCentavos = situacao.faltaCentavos,
            contas = contas.filter { it.ativa },
            hoje = hoje,
            onConfirmar = { valor, data, contaId, observacao ->
                registrando = false
                onRegistrar(valor, data, contaId, observacao)
            },
            onFechar = { registrando = false }
        )
    }

    excluindo?.let { movimentacaoId ->
        DialogMotivoCancelamento(
            titulo = "Excluir pagamento?",
            onConfirmar = { motivo ->
                excluindo = null
                onExcluir(movimentacaoId, motivo)
            },
            onFechar = { excluindo = null }
        )
    }
}

@Composable
private fun LinhaValor(rotulo: String, valor: String) {
    Row {
        Text(rotulo, modifier = Modifier.weight(1f))
        Text(valor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DialogPagamento(
    faltaCentavos: Long,
    contas: List<ContaFinanceira>,
    hoje: LocalDate,
    onConfirmar: (valorCentavos: Long, data: LocalDate, contaId: Long, observacao: String) -> Unit,
    onFechar: () -> Unit
) {
    var valorTexto by remember {
        mutableStateOf(if (faltaCentavos > 0) formatarReais(faltaCentavos).removePrefix("R$ ") else "")
    }
    var data by remember { mutableStateOf(hoje) }
    var contaEscolhida by remember { mutableStateOf<Long?>(null) }
    var observacao by remember { mutableStateOf("") }
    val contaId = contaEscolhida ?: contas.firstOrNull()?.contaId
    val valor = lerValorEmCentavos(valorTexto)?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Registrar pagamento") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = valorTexto,
                    onValueChange = { texto -> valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' } },
                    label = { Text("Valor") },
                    prefix = { Text("R$ ") },
                    singleLine = true,
                    isError = valorTexto.isNotBlank() && valor == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (!it.isFocused) valorTexto = completarCentavos(valorTexto) }
                )
                CampoData(rotulo = "Data", data = data, ate = hoje, onAlterar = { data = it })
                SeletorOpcao(
                    rotulo = "Conta",
                    opcoes = contas.map { it.contaId to it.nome },
                    selecionado = contaId,
                    onSelecionar = { contaEscolhida = it }
                )
                OutlinedTextField(
                    value = observacao,
                    onValueChange = { observacao = it },
                    label = { Text("Observação") },
                    placeholder = { Text("Ex: Pix, dinheiro") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (valor != null && contaId != null) onConfirmar(valor, data, contaId, observacao) },
                enabled = valor != null && contaId != null
            ) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Voltar") } }
    )
}
