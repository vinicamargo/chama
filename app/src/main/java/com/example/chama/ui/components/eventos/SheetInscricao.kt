package com.example.chama.ui.components.eventos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.components.financeiro.SeletorOpcao
import com.example.chama.domain.financeiro.completarCentavos
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.eventos.FormularioFicha
import com.example.chama.domain.eventos.FormularioInscricao
import com.example.chama.domain.eventos.Participante
import com.example.chama.domain.eventos.opcoesDeOnibus
import com.example.chama.domain.eventos.pedeRg
import com.example.chama.domain.eventos.temCozinha

/**
 * Detalhe de uma inscrição: a ficha da pessoa (vale para todos os eventos) e o que é só deste evento.
 * [onSalvar] recebe nulo no que não mudou.
 */
@Composable
fun SheetInscricao(
    participante: Participante,
    evento: Evento,
    /** Inscrições deste evento, para a ocupação dos ônibus. */
    inscricoes: List<Inscricao>,
    onSalvar: (ficha: FormularioFicha?, inscricao: Inscricao?) -> Unit,
    onRemover: () -> Unit,
    onFechar: () -> Unit,
    /** Bloco dos pagamentos ([SecaoPagamento]). */
    pagamento: @Composable () -> Unit
) {
    val original = participante.inscricao
    val tipo = original.tipo
    val fichaOriginal = remember(original.inscricaoId) { FormularioFicha.de(participante) }
    var ficha by remember(original.inscricaoId) { mutableStateOf(fichaOriginal) }
    var form by remember(original.inscricaoId) { mutableStateOf(FormularioInscricao.de(original)) }
    var removendo by remember { mutableStateOf(false) }
    val erro = form.erro()

    SheetFormulario(titulo = participante.nome, onFechar = onFechar) {
        Text(participante.tipoRotulo, color = MaterialTheme.colorScheme.onSurfaceVariant)

        TituloBloco("Ficha", "Vale para todos os eventos.")
        if (tipo == TipoParticipante.EXTERNO) {
            CampoTexto("Nome", ficha.nome, { ficha = ficha.copy(nome = it) }, capitalizacao = KeyboardCapitalization.Words)
            CampoTexto("Celular", ficha.celular, { ficha = ficha.copy(celular = it) }, KeyboardType.Phone)
        }
        CamposSaude(ficha, { ficha = it }, comRg = pedeRg(evento.tipo), comCuidados = temCozinha(evento.tipo))
        if (tipo == TipoParticipante.CRISMANDO) {
            val contato = participante.contatoEmergencia
            Column {
                Text("Contato de emergência (responsável)", style = MaterialTheme.typography.labelMedium)
                Text(
                    listOfNotNull(contato.nome, contato.celular).joinToString(" · ")
                        .ifBlank { "Não informado no cadastro do crismando." }
                )
            }
        } else {
            CamposContatoEmergencia(ficha) { ficha = it }
        }

        pagamento()

        HorizontalDivider()
        TituloBloco("Neste evento", null)
        if (evento.quantidadeOnibus > 0) {
            SeletorOpcao(
                rotulo = "Ônibus",
                opcoes = opcoesDeOnibus(evento, inscricoes),
                selecionado = form.onibus?.takeIf { it <= evento.quantidadeOnibus },
                onSelecionar = { form = form.copy(onibus = it) }
            )
        }
        CampoTexto("Observação", form.observacao, { form = form.copy(observacao = it) }, linhaUnica = false)
        evento.valorCentavos?.let { valorDoEvento ->
            OutlinedTextField(
                value = form.valorTexto,
                onValueChange = { texto -> form = form.copy(valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' }) },
                label = { Text("Valor combinado (opcional)") },
                prefix = { Text("R$ ") },
                singleLine = true,
                isError = erro != null,
                supportingText = {
                    Text(erro ?: "Deixe vazio para usar o valor do evento (${formatarReais(valorDoEvento)}).")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (!it.isFocused) form = form.copy(valorTexto = completarCentavos(form.valorTexto)) }
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.toggleable(value = form.desistiu) { form = form.copy(desistiu = it) }
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Desistiu", fontWeight = FontWeight.SemiBold)
                Text("Sai da lista e libera o lugar, sem perder o histórico.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = form.desistiu, onCheckedChange = null)
        }

        Button(
            onClick = {
                val editada = form.aplicar(original) ?: return@Button
                onSalvar(ficha.takeIf { it != fichaOriginal }, editada.takeIf { it != original })
            },
            enabled = erro == null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar") }
        TextButton(onClick = { removendo = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Remover inscrição", color = MaterialTheme.colorScheme.error)
        }
    }

    if (removendo) {
        AlertDialog(
            onDismissRequest = { removendo = false },
            title = { Text("Remover inscrição?") },
            text = { Text("Use só para inscrição feita por engano. Se a pessoa desistiu, marque \"Desistiu\". Pagamentos já registrados continuam no caixa, sem o vínculo.") },
            confirmButton = { TextButton(onClick = onRemover) { Text("Remover") } },
            dismissButton = { TextButton(onClick = { removendo = false }) { Text("Voltar") } }
        )
    }
}

@Composable
private fun TituloBloco(titulo: String, nota: String?) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        nota?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
