package com.example.chama.ui.components.rifas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Rifa
import com.example.chama.domain.rifas.PRECO_RIFA
import com.example.chama.domain.rifas.formatarReais

private val VerdePagamento = Color(0xFF2E7D32)

/**
 * Registro de pagamento por número: cada rifa do bloco pode ser marcada como paga.
 * [onConfirmar] recebe o conjunto de números pagos (os demais ficam como não pagos).
 */
@Composable
fun DialogPagamentoBloco(
    bloco: Int,
    rifas: List<Rifa>,
    onDismiss: () -> Unit,
    onConfirmar: (Set<Int>) -> Unit
) {
    val numeros = remember(rifas) { rifas.map { it.numero }.sorted() }
    var pagos by remember(rifas) { mutableStateOf(rifas.filter { it.estaPaga }.map { it.numero }.toSet()) }
    val todasMarcadas = pagos.size == numeros.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pagamento do bloco $bloco") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Toque nos números já pagos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                numeros.chunked(5).forEach { linha ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        linha.forEach { numero ->
                            NumeroRifaToggle(
                                numero = numero,
                                pago = numero in pagos,
                                onClick = {
                                    pagos = if (numero in pagos) pagos - numero else pagos + numero
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${pagos.size} de ${numeros.size} · ${formatarReais(pagos.size * PRECO_RIFA)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = { pagos = if (todasMarcadas) emptySet() else numeros.toSet() }
                    ) {
                        Text(if (todasMarcadas) "Desmarcar todas" else "Marcar todas")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(pagos) }) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun NumeroRifaToggle(
    numero: Int,
    pago: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (pago) VerdePagamento else Color.Transparent,
        contentColor = if (pago) Color.White else MaterialTheme.colorScheme.onSurface,
        border = if (pago) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .aspectRatio(1f)
            .semantics {
                role = Role.Checkbox
                contentDescription = "Rifa $numero"
                stateDescription = if (pago) "paga" else "não paga"
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$numero",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            if (pago) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(10.dp)
                )
            }
        }
    }
}
