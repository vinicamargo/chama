package com.example.chama.ui.components.eventos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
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
import com.example.chama.data.entity.TipoEvento
import com.example.chama.ui.components.financeiro.CampoData
import com.example.chama.ui.components.financeiro.SeletorOpcao
import com.example.chama.domain.financeiro.completarCentavos
import com.example.chama.domain.eventos.FormularioEvento
import java.time.LocalDate

/** Sheet na altura toda, com título e rolagem: a base dos formulários de eventos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SheetFormulario(titulo: String, onFechar: () -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    val estado = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            conteudo()
        }
    }
}

/** Cadastro de evento novo ([original] nulo) ou edição. */
@Composable
fun SheetEvento(
    original: Evento?,
    hoje: LocalDate,
    onSalvar: (FormularioEvento) -> Unit,
    onFechar: () -> Unit
) {
    var form by remember(original) {
        mutableStateOf(original?.let { FormularioEvento.de(it, hoje) } ?: FormularioEvento(dataInicio = hoje))
    }
    var tentouSalvar by remember { mutableStateOf(false) }
    val erro = form.erro()
    // Eventos são marcados com antecedência: o calendário vai alguns anos à frente
    val limite = maxOf(hoje.plusYears(5), form.dataInicio, form.dataFim ?: hoje)

    SheetFormulario(titulo = if (original == null) "Novo evento" else "Editar evento", onFechar = onFechar) {
        OutlinedTextField(
            value = form.nome,
            onValueChange = { form = form.copy(nome = it) },
            label = { Text("Nome") },
            placeholder = { Text("Ex: Romaria para Aparecida") },
            singleLine = true,
            isError = tentouSalvar && form.nome.isBlank(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        SeletorOpcao(
            rotulo = "Tipo",
            opcoes = TipoEvento.entries.map { it to it.rotulo },
            selecionado = form.tipo,
            onSelecionar = { form = form.comTipo(it) }
        )
        CampoData(
            rotulo = "Data",
            data = form.dataInicio,
            ate = limite,
            onAlterar = { form = form.copy(dataInicio = it) }
        )
        val fim = form.dataFim
        if (fim == null) {
            TextButton(onClick = { form = form.copy(dataFim = form.dataInicio.plusDays(1)) }) {
                Text("+ Data final (mais de um dia)")
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CampoData(
                    rotulo = "Data final",
                    data = fim,
                    ate = limite,
                    onAlterar = { form = form.copy(dataFim = it) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { form = form.copy(dataFim = null) }) {
                    Icon(Icons.Default.Close, contentDescription = "Tirar data final")
                }
            }
        }
        OutlinedTextField(
            value = form.local,
            onValueChange = { form = form.copy(local = it) },
            label = { Text("Local (opcional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.valorTexto,
            onValueChange = { texto -> form = form.copy(valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' }) },
            label = { Text("Valor da inscrição (opcional)") },
            prefix = { Text("R$ ") },
            singleLine = true,
            supportingText = {
                Text(
                    if (original?.caixaId == null) "Com valor, é criado um caixa com o nome do evento."
                    else "Deixe vazio se não houver cobrança."
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) form = form.copy(valorTexto = completarCentavos(form.valorTexto)) }
        )
        if (form.temOnibus) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoInteiro("Ônibus", form.onibusTexto, { form = form.copy(onibusTexto = it) }, Modifier.weight(1f))
                CampoInteiro("Lugares por ônibus", form.lugaresTexto, { form = form.copy(lugaresTexto = it) }, Modifier.weight(1f))
            }
        }

        if (tentouSalvar && erro != null) {
            Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = {
                tentouSalvar = true
                if (erro == null) onSalvar(form)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar") }
    }
}

@Composable
private fun CampoInteiro(rotulo: String, valor: String, onAlterar: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = valor,
        onValueChange = { texto -> onAlterar(texto.filter { it.isDigit() }.take(3)) },
        label = { Text(rotulo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
