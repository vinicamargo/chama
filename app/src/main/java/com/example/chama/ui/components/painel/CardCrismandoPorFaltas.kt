package com.example.chama.ui.components.painel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.chama.data.entity.Crismando
import com.example.chama.ui.screens.CrismandoFaltasInfo

enum class OpcaoFiltroFaltas(val label: String) {
    TODOS("Todos"),
    UMA("1"),
    DUAS("2"),
    TRES("3"),
    QUATRO("4"),
    MAIS_CINCO("+5"),
    MAIS_DEZ("+10")
}

@Composable
fun CardCrismandosPorFaltas(
    lista: List<CrismandoFaltasInfo>,
    onCrismandoClick: (Crismando) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    var filtroSelecionado by remember { mutableStateOf(OpcaoFiltroFaltas.TODOS) }

    // Aplica o filtro de faltas e ordena do maior para o menor
    val listaFiltradaFaltosos = remember(lista, filtroSelecionado) {
        lista.filter { item ->
            when (filtroSelecionado) {
                OpcaoFiltroFaltas.TODOS -> item.totalFaltas > 0
                OpcaoFiltroFaltas.UMA -> item.totalFaltas == 1
                OpcaoFiltroFaltas.DUAS -> item.totalFaltas == 2
                OpcaoFiltroFaltas.TRES -> item.totalFaltas == 3
                OpcaoFiltroFaltas.QUATRO -> item.totalFaltas == 4
                OpcaoFiltroFaltas.MAIS_CINCO -> item.totalFaltas >= 5 // Engloba 5 ou mais (inclusive +10)
                OpcaoFiltroFaltas.MAIS_DEZ -> item.totalFaltas >= 10   // Apenas 10 ou mais
            }
        }.sortedByDescending { it.totalFaltas }
    }

    val listaExibida = if (expandido) {
        listaFiltradaFaltosos
    } else {
        listaFiltradaFaltosos.take(5)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabeçalho do Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expandido) "Crismandos Filtrados" else "Top 5 Mais Faltas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (listaFiltradaFaltosos.size > 5) {
                    TextButton(
                        onClick = { expandido = !expandido },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (expandido) "Ver menos" else "Ver todos (${listaFiltradaFaltosos.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Barra horizontal de chips de filtro (Todos, 1, 2, 3, 4, +5, +10)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OpcaoFiltroFaltas.entries.forEach { opcao ->
                    val selecionado = filtroSelecionado == opcao
                    FilterChip(
                        selected = selecionado,
                        onClick = {
                            filtroSelecionado = opcao
                            expandido = false // Reseta o ver mais ao mudar de filtro
                        },
                        label = {
                            Text(
                                text = if (opcao == OpcaoFiltroFaltas.TODOS) opcao.label else "${opcao.label} falta(s)"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )
                }
            }

            // Exibição da Lista ou Mensagem de Vazio
            if (listaFiltradaFaltosos.isEmpty()) {
                Text(
                    text = if (filtroSelecionado == OpcaoFiltroFaltas.TODOS) {
                        "Nenhum crismando possui faltas registradas até o momento."
                    } else {
                        "Nenhum crismando encontrado para o filtro selecionado (${filtroSelecionado.label})."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listaExibida.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCrismandoClick(item.crismando) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.crismando.fotoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.crismando.fotoUrl,
                                        contentDescription = "Foto de ${item.crismando.nome}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = item.crismando.nome,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = "${item.totalFaltas} falta(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = "(%.0f%%)".format(item.porcentagemPresenca),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Ver detalhes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (index < listaExibida.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
        }
    }
}