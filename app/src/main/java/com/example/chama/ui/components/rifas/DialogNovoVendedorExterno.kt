package com.example.chama.ui.components.rifas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * Cadastro de vendedor externo (quem não é crismando nem colaborador): nome e celular opcional.
 * Crismandos e colaboradores já viram vendedores automaticamente.
 */
@Composable
internal fun DialogNovoVendedorExterno(
    onDismiss: () -> Unit,
    onSalvar: (nome: String, celular: String?) -> Unit
) {
    var nome by remember { mutableStateOf("") }
    var celular by remember { mutableStateOf("") }
    val celularInvalido = celular.isNotEmpty() && celular.length !in 10..11
    val podeSalvar = nome.isNotBlank() && !celularInvalido

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo vendedor externo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Para quem não é crismando nem colaborador (esses já aparecem como vendedores).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome completo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSalvar(nome.trim(), celular.ifBlank { null }) },
                enabled = podeSalvar
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
