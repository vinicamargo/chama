package com.example.chama.ui.components.common.detalhescrismando.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.ui.components.common.detalhescrismando.BlocoItemUI
import com.example.chama.ui.theme.sucesso

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecaoRifasVinculadas(
    blocosVinculados: List<BlocoItemUI>,
    corDestaque: Color,
    isExpandido: Boolean,
    onToggleExpandir: () -> Unit,
    onAbrirVincular: () -> Unit,
    onClicarBloco: (BlocoItemUI) -> Unit,
    modifier: Modifier = Modifier
) {
    SecaoColapsavelCard(
        titulo = "Rifas Vinculadas",
        icone = Icons.Default.ConfirmationNumber,
        corDestaque = corDestaque,
        isExpandido = isExpandido,
        onToggleExpandir = onToggleExpandir,
        modifier = modifier,
        trailingBadge = {
            Text(
                text = "${blocosVinculados.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cabeçalho interno limpo: Apenas o status/aviso e o botão de ação rápida
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (blocosVinculados.isNotEmpty()) {
                            "Blocos sob posse do crismando"
                        } else {
                            "Nenhum bloco vinculado"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Ocupa só o espaço que sobrar: o botão "Vincular" mede primeiro
                        // e nunca é espremido (antes quebrava uma letra por linha).
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    TextButton(
                        onClick = onAbrirVincular,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = corDestaque
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Vincular",
                            color = corDestaque,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Listagem em Chips (Caso existam blocos)
                if (blocosVinculados.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        blocosVinculados.forEach { blocoItem ->
                            val inicio = (blocoItem.numero - 1) * 10 + 1
                            val fim = inicio + 9
                            val labelTexto = when {
                                blocoItem.estaPago -> "Bloco ${blocoItem.numero} ($inicio-$fim) • Pago"
                                blocoItem.parcial ->
                                    "Bloco ${blocoItem.numero} ($inicio-$fim) • ${blocoItem.rifasPagas}/${blocoItem.totalRifas}"
                                else -> "Bloco ${blocoItem.numero} ($inicio-$fim)"
                            }

                            InputChip(
                                selected = blocoItem.estaPago,
                                onClick = { onClicarBloco(blocoItem) },
                                label = {
                                    Text(
                                        text = labelTexto,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (blocoItem.estaPago) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = corDestaque.copy(alpha = 0.12f),
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.sucesso.copy(alpha = 0.18f),
                                    selectedLabelColor = MaterialTheme.colorScheme.sucesso
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}