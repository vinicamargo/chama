package com.example.chama.ui.components.eventos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Externo
import com.example.chama.domain.financeiro.nomeRepetido
import com.example.chama.domain.eventos.FormularioFicha

/** Cadastro de um externo novo, que fica disponível para os próximos eventos. */
@Composable
fun DialogExterno(
    outrosNomes: List<String>,
    onSalvar: (Externo) -> Unit,
    onFechar: () -> Unit,
    comRg: Boolean = true,
    comCuidados: Boolean = true
) {
    var form by remember { mutableStateOf(FormularioFicha()) }

    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Novo externo", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampoTexto("Nome", form.nome, { form = form.copy(nome = it) }, capitalizacao = KeyboardCapitalization.Words)
                // Só avisa: pode ser outra pessoa com o mesmo nome
                if (nomeRepetido(form.nome, outrosNomes)) {
                    Text(
                        "Já existe um externo com esse nome.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                CampoTexto("Celular", form.celular, { form = form.copy(celular = it) }, KeyboardType.Phone)
                CamposSaude(form, { form = it }, comRg = comRg, comCuidados = comCuidados)
                CamposContatoEmergencia(form) { form = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSalvar(form.aplicar(Externo(nome = ""))) },
                enabled = form.nome.isNotBlank()
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } }
    )
}
