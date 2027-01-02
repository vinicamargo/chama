package com.example.chama.ui.components.painel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.chama.BuildConfig
import com.example.chama.data.PreferenciasApp
import com.example.chama.data.entity.Crismando
import com.example.chama.domain.painel.CrismandoFaltasInfo
import com.example.chama.domain.painel.contatoPreferencial
import com.example.chama.domain.painel.mensagemFaltas

@Composable
fun CardCrismandosPorFaltas(
    lista: List<CrismandoFaltasInfo>,
    onCrismandoClick: (Crismando) -> Unit,
    modifier: Modifier = Modifier,
    // Incrementado pelo alerta do topo: aplica o filtro "N ou mais faltas"
    pedidoFiltroAlerta: Int = 0,
    limiteFaltasAlerta: Int = PreferenciasApp.LIMITE_FALTAS_PADRAO
) {
    var expandido by remember { mutableStateOf(false) }

    // null = desmarcado (exibe todos os botões e todos com faltas > 0)
    var faltasSelecionadas by remember { mutableStateOf<Int?>(null) }
    // Define se inclui os que têm mais faltas (>= vs ==)
    var incluirMaiores by remember { mutableStateOf(false) }

    LaunchedEffect(pedidoFiltroAlerta) {
        if (pedidoFiltroAlerta > 0) {
            faltasSelecionadas = limiteFaltasAlerta
            incluirMaiores = true
            expandido = true
        }
    }

    // Aplica o filtro de faltas
    val listaFiltradaFaltosos = remember(lista, faltasSelecionadas, incluirMaiores) {
        lista.filter { item ->
            val selecionado = faltasSelecionadas
            if (selecionado == null) {
                item.totalFaltas > 0
            } else if (incluirMaiores) {
                item.totalFaltas >= selecionado
            } else {
                item.totalFaltas == selecionado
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
                    text = "Faltas",
                    style = MaterialTheme.typography.titleLarge,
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

            // Barra de filtros: se selecionado, exibe apenas ele + o botão "+"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Se nenhum estiver selecionado, exibe todos (5 a 1). Se houver seleção, exibe apenas o selecionado.
                val opcoesExibidas = remember(faltasSelecionadas) {
                    if (faltasSelecionadas != null) listOf(faltasSelecionadas!!) else (5 downTo 1).toList()
                }

                opcoesExibidas.forEach { qtd ->
                    val isEsseSelecionado = faltasSelecionadas == qtd

                    FilterChip(
                        selected = isEsseSelecionado,
                        onClick = {
                            if (isEsseSelecionado) {
                                // Clicar nele novamente limpa a seleção e volta todos os botões
                                faltasSelecionadas = null
                                incluirMaiores = false
                            } else {
                                faltasSelecionadas = qtd
                                incluirMaiores = false
                            }
                            expandido = false
                        },
                        label = {
                            Text(text = "$qtd falta${if (qtd > 1) "s" else ""}")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )
                }

                // O "+" surge isolado logo ao lado do único botão que restou
                AnimatedVisibility(
                    visible = faltasSelecionadas != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    FilterChip(
                        selected = incluirMaiores,
                        onClick = { incluirMaiores = !incluirMaiores },
                        label = {
                            Text(
                                text = "+",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Exibição da Lista ou Mensagem de Vazio
            if (listaFiltradaFaltosos.isEmpty()) {
                val textoVazio = when {
                    faltasSelecionadas == null -> "Nenhum crismando possui faltas registradas até o momento."
                    incluirMaiores -> "Nenhum crismando com $faltasSelecionadas ou mais faltas."
                    else -> "Nenhum crismando com exatamente $faltasSelecionadas falta(s)."
                }
                Text(
                    text = textoVazio,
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
                            if (BuildConfig.FEATURE_FOTO_CRISMANDO) {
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
                            }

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

                            val contato = contatoPreferencial(item.crismando)
                            if (contato != null) {
                                BotaoWhatsAppPainel(
                                    telefone = contato.telefone,
                                    mensagem = mensagemFaltas(item.crismando.nome, item.totalFaltas, contato.doResponsavel),
                                    descricao = "WhatsApp sobre as faltas de ${item.crismando.nome}"
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Ver detalhes",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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