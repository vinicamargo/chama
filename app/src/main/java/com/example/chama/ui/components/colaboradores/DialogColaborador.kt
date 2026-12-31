package com.example.chama.ui.components.colaboradores

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import com.example.chama.data.entity.Colaborador

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** Cria (colaboradorId 0) ou edita um colaborador: nome, celular e e-mail. */
@Composable
fun DialogColaborador(
    colaborador: Colaborador,
    onDismiss: () -> Unit,
    onSalvar: (Colaborador) -> Unit
) {
    val novo = colaborador.colaboradorId == 0L
    var nome by remember { mutableStateOf(colaborador.nome) }
    var celular by remember { mutableStateOf(colaborador.celular.orEmpty()) }
    var email by remember { mutableStateOf(colaborador.email.orEmpty()) }

    val celularInvalido = celular.isNotEmpty() && celular.length !in 10..11
    val emailInvalido = email.isNotBlank() && !EMAIL_REGEX.matches(email.trim())
    val podeSalvar = nome.isNotBlank() && !celularInvalido && !emailInvalido

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (novo) "Novo colaborador" else "Editar colaborador", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = celular,
                    onValueChange = { celular = it.filter(Char::isDigit).take(11) },
                    label = { Text("Celular (opcional)") },
                    placeholder = { Text("DDD + número") },
                    singleLine = true,
                    isError = celularInvalido,
                    supportingText = if (celularInvalido) {
                        { Text("Informe DDD + número (10 ou 11 dígitos)") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = { Text("E-mail (opcional)") },
                    singleLine = true,
                    isError = emailInvalido,
                    supportingText = if (emailInvalido) {
                        { Text("E-mail inválido") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = podeSalvar,
                onClick = {
                    onSalvar(
                        colaborador.copy(
                            nome = nome.trim(),
                            celular = celular.ifBlank { null },
                            email = email.ifBlank { null }
                        )
                    )
                }
            ) { Text("Salvar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** "11912345678" → "(11) 91234-5678"; outros formatos ficam como estão. */
fun formatarCelular(digitos: String): String = when (digitos.length) {
    11 -> "(${digitos.take(2)}) ${digitos.substring(2, 7)}-${digitos.takeLast(4)}"
    10 -> "(${digitos.take(2)}) ${digitos.substring(2, 6)}-${digitos.takeLast(4)}"
    else -> digitos
}
