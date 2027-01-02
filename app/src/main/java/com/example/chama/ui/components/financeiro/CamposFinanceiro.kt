package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Campo de escolha numa lista fechada. [opcoes] traz o valor e o texto mostrado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SeletorOpcao(
    rotulo: String,
    opcoes: List<Pair<T, String>>,
    selecionado: T,
    onSelecionar: (T) -> Unit,
    modifier: Modifier = Modifier,
    erro: Boolean = false
) {
    var aberto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }, modifier = modifier) {
        OutlinedTextField(
            value = opcoes.firstOrNull { it.first == selecionado }?.second.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            isError = erro,
            label = { Text(rotulo) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { (valor, texto) ->
                DropdownMenuItem(
                    text = { Text(texto) },
                    onClick = {
                        onSelecionar(valor)
                        aberto = false
                    }
                )
            }
        }
    }
}

private val FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Data escolhida no calendário (toque no campo). Datas depois de [ate] ficam bloqueadas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoData(
    rotulo: String,
    data: LocalDate,
    ate: LocalDate,
    onAlterar: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var aberto by remember { mutableStateOf(false) }
    val toque = remember { MutableInteractionSource() }
    LaunchedEffect(toque) {
        toque.interactions.collect { if (it is PressInteraction.Release) aberto = true }
    }

    OutlinedTextField(
        value = data.format(FORMATO_DATA),
        onValueChange = {},
        readOnly = true,
        singleLine = true,
        label = { Text(rotulo) },
        trailingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Escolher data") },
        interactionSource = toque,
        modifier = modifier.fillMaxWidth()
    )

    if (aberto) {
        // O DatePicker trabalha com meia-noite em UTC
        val limite = ate.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = data.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= limite
                override fun isSelectableYear(year: Int) = year <= ate.year
            }
        )
        // O título do calendário usa headlineLarge, que no tema é a fonte decorativa em 42sp e
        // quebra a data em duas linhas: aqui volta o estilo padrão do Material
        MaterialTheme(typography = MaterialTheme.typography.copy(headlineLarge = Typography().headlineLarge)) {
            DatePickerDialog(
                onDismissRequest = { aberto = false },
                confirmButton = {
                    TextButton(onClick = {
                        estado.selectedDateMillis?.let {
                            onAlterar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        aberto = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { aberto = false }) { Text("Cancelar") } }
            ) {
                DatePicker(state = estado)
            }
        }
    }
}
