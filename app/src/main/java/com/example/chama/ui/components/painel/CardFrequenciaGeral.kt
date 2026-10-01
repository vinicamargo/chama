package com.example.chama.ui.components.painel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CardFrequenciaGeral(
    porcentagemGeral: Float,
    mediaFaltasPorEncontro: Float,
    encontrosDisponiveis: List<String> = emptyList(), // Lista de datas dos encontros (ex: "2026-09-20")
    todasPresencas: List<Presenca> = emptyList(),    // Todas as presenças para calcular o encontro isolado
    totalCrismandos: Int = 0,
    modifier: Modifier = Modifier
) {
    // null representa "Geral" (padrão)
    var dataSelecionada by remember { mutableStateOf<String?>(null) }
    var menuAberto by remember { mutableStateOf(false) }

    val formatter = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    }

    // Calcula os dados do dia selecionado (caso não seja Geral)
    val metricasDia = remember(dataSelecionada, todasPresencas, totalCrismandos) {
        if (dataSelecionada == null) null
        else {
            val presencasDoDia = todasPresencas.filter { it.data == dataSelecionada }
            val presentes = presencasDoDia.count { it.status != StatusPresenca.FALTA }
            val faltas = (totalCrismandos - presentes).coerceAtLeast(0)
            val porcentagem = if (totalCrismandos > 0) (presentes.toFloat() / totalCrismandos) * 100f else 0f
            Triple(presentes, faltas, porcentagem)
        }
    }

    val porcentagemExibida = metricasDia?.third ?: porcentagemGeral
    val corStatus = if (porcentagemExibida >= 75f) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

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
            // Cabeçalho com Título e Dropdown de seleção de Encontro
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dataSelecionada == null) "Frequência Geral" else "Frequência do Encontro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Botão / Seletor de Encontro
                if (encontrosDisponiveis.isNotEmpty()) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { menuAberto = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dataSelecionada?.let {
                                        runCatching { LocalDate.parse(it).format(formatter) }.getOrDefault(it)
                                    } ?: "Geral",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuAberto,
                            onDismissRequest = { menuAberto = false }
                        ) {
                            // Opção padrão: Geral
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Visão Geral (Todos)",
                                        fontWeight = if (dataSelecionada == null) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    dataSelecionada = null
                                    menuAberto = false
                                }
                            )

                            // Lista de encontros realizados
                            encontrosDisponiveis.forEach { dataStr ->
                                val textoFormatado = runCatching {
                                    LocalDate.parse(dataStr).format(formatter)
                                }.getOrDefault(dataStr)

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = textoFormatado,
                                            fontWeight = if (dataSelecionada == dataStr) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        dataSelecionada = dataStr
                                        menuAberto = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Corpo de Métricas com Transição Suave
            AnimatedContent(
                targetState = metricasDia,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "TrocaFrequenciaAnim"
            ) { dia ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Coluna da Esquerda: Assiduidade / Presença %
                    Column {
                        Text(
                            text = if (dia == null) "Assiduidade Geral" else "Presença do Dia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%.1f%%".format(porcentagemExibida),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = corStatus
                        )
                    }

                    // Coluna da Direita
                    if (dia == null) {
                        // VISÃO GERAL: Média de faltas por encontro
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Média de Faltas/Encontro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "%.1f".format(mediaFaltasPorEncontro),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        // VISÃO ESPECÍFICA DO ENCONTRO: Presentes e Faltas exatas do dia
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color(0xFF2E7D32)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Presentes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${dia.first}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Faltas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${dia.second}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Barra de Progresso
            LinearProgressIndicator(
                progress = { (porcentagemExibida / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = corStatus,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {}
            )
        }
    }
}