package com.example.chama.ui.components.painel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PontoFrequencia(
    val dataIso: String,
    val dataFormatada: String,
    val porcentagem: Float,
    val quantidadePresentes: Int
)

@Composable
fun CardFrequenciaGeral(
    porcentagemGeral: Float,
    mediaFaltasPorEncontro: Float,
    encontrosDisponiveis: List<String> = emptyList(),
    todasPresencas: List<Presenca> = emptyList(),
    totalCrismandos: Int = 0,
    modifier: Modifier = Modifier
) {
    var dataSelecionadaDropdown by remember { mutableStateOf<String?>(null) }
    var dataSelecionadaGrafico by remember { mutableStateOf<String?>(null) }
    var menuAberto by remember { mutableStateOf(false) }

    val dataAtiva = dataSelecionadaGrafico ?: dataSelecionadaDropdown
    val filtroSuperiorHabilitado = dataSelecionadaGrafico == null

    val formatterDiaMes = remember { DateTimeFormatter.ofPattern("dd/MM", Locale("pt", "BR")) }
    val formatterCompleto = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR")) }

    val metricasDia = remember(dataAtiva, todasPresencas, totalCrismandos) {
        if (dataAtiva == null) null
        else {
            val presencasDoDia = todasPresencas.filter { it.data == dataAtiva }
            val presentes = presencasDoDia.count { it.status != StatusPresenca.FALTA }
            val faltas = (totalCrismandos - presentes).coerceAtLeast(0)
            val porcentagem = if (totalCrismandos > 0) (presentes.toFloat() / totalCrismandos) * 100f else 0f
            Triple(presentes, faltas, porcentagem)
        }
    }

    val ultimos5Encontros = remember(encontrosDisponiveis, todasPresencas, totalCrismandos) {
        if (encontrosDisponiveis.isEmpty()) emptyList()
        else {
            encontrosDisponiveis
                .sorted()
                .takeLast(5)
                .map { dataStr ->
                    val presencasDoDia = todasPresencas.filter { it.data == dataStr }
                    val presentes = presencasDoDia.count { it.status != StatusPresenca.FALTA }
                    val perc = if (totalCrismandos > 0) (presentes.toFloat() / totalCrismandos) * 100f else 0f
                    val formatado = runCatching {
                        LocalDate.parse(dataStr).format(formatterDiaMes)
                    }.getOrDefault(dataStr)

                    PontoFrequencia(
                        dataIso = dataStr,
                        dataFormatada = formatado,
                        porcentagem = perc,
                        quantidadePresentes = presentes
                    )
                }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dataAtiva == null) "Frequência da Turma" else "Frequência do Encontro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (encontrosDisponiveis.isNotEmpty()) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .alpha(if (filtroSuperiorHabilitado) 1f else 0.4f)
                                .clickable(enabled = filtroSuperiorHabilitado) {
                                    menuAberto = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = if (filtroSuperiorHabilitado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dataAtiva?.let {
                                        runCatching { LocalDate.parse(it).format(formatterCompleto) }.getOrDefault(it)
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

                        if (filtroSuperiorHabilitado) {
                            DropdownMenu(
                                expanded = menuAberto,
                                onDismissRequest = { menuAberto = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Visão Geral (Todos)",
                                            fontWeight = if (dataSelecionadaDropdown == null) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        dataSelecionadaDropdown = null
                                        menuAberto = false
                                    }
                                )

                                // Do mais recente ao mais antigo (datas ISO ordenam como texto)
                                encontrosDisponiveis.sortedDescending().forEach { dataStr ->
                                    val textoFormatado = runCatching {
                                        LocalDate.parse(dataStr).format(formatterCompleto)
                                    }.getOrDefault(dataStr)

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = textoFormatado,
                                                fontWeight = if (dataSelecionadaDropdown == dataStr) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            dataSelecionadaDropdown = dataStr
                                            menuAberto = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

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

                    if (dia == null) {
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
                                    text = "Média Faltas/Encontro",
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

            // Gráfico exibido a partir de 1 encontro
            if (ultimos5Encontros.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    modifier = Modifier.padding(top = 4.dp)
                )

                Text(
                    text = "Evolução (Toque na barra para filtrar)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GraficoBarrasFrequencia(
                    pontos = ultimos5Encontros,
                    dataSelecionada = dataSelecionadaGrafico,
                    onSelecionarData = { clicada ->
                        dataSelecionadaGrafico = if (dataSelecionadaGrafico == clicada) null else clicada
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(135.dp)
                )
            }
        }
    }
}

/**
 * Gráfico com distribuição centrada dinâmica.
 * Se tiver 1, 2, 3 ou 4 barras, elas não esticam até as bordas, mantendo proporção ideal.
 */
@Composable
fun GraficoBarrasFrequencia(
    pontos: List<PontoFrequencia>,
    dataSelecionada: String? = null,
    onSelecionarData: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val corPrimaria = MaterialTheme.colorScheme.primary
    val corLinhaMeta = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val corTextoEixo = MaterialTheme.colorScheme.onSurfaceVariant
    val corTextoColuna = MaterialTheme.colorScheme.onPrimary

    val progressAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500)
        )
    }

    val androidPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .pointerInput(pontos) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation()

                    if (up != null && pontos.isNotEmpty()) {
                        val touchX = up.position.x
                        val width = size.width.toFloat()

                        val stepX = (width / pontos.size).coerceAtMost(70.dp.toPx())
                        val totalContentWidth = stepX * pontos.size
                        val offsetX = (width - totalContentWidth) / 2f

                        val indexMaisProximo = pontos.indices.minByOrNull { index ->
                            val centroBarraX = offsetX + (index * stepX) + (stepX / 2f)
                            kotlin.math.abs(touchX - centroBarraX)
                        }

                        if (indexMaisProximo != null) {
                            onSelecionarData(pontos[indexMaisProximo].dataIso)
                        }
                    }
                }
            }
    ) {
        if (pontos.isEmpty()) return@Canvas

        val width = size.width
        val height = size.height

        val paddingBottom = 22.dp.toPx()
        val paddingTop = 12.dp.toPx()
        val graphHeight = height - paddingBottom - paddingTop
        val baseY = height - paddingBottom

        val barWidth = 38.dp.toPx()
        val barCornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

        // Distribuição em colunas: limita o espaçamento para não criar buracos vazios
        val stepX = (width / pontos.size).coerceAtMost(70.dp.toPx())
        val totalContentWidth = stepX * pontos.size
        val offsetX = (width - totalContentWidth) / 2f

        // 1. Linha Guia de Meta (75%)
        val metaY = paddingTop + graphHeight * (1f - (75f / 100f))
        drawLine(
            color = corLinhaMeta,
            start = Offset(0f, metaY),
            end = Offset(width, metaY),
            strokeWidth = 1.dp.toPx()
        )

        // 2. Coordenadas dos Centros
        val coordenadas = pontos.mapIndexed { index, ponto ->
            val x = offsetX + (index * stepX) + (stepX / 2f)
            val normalizado = (ponto.porcentagem / 100f).coerceIn(0f, 1f)
            val y = paddingTop + graphHeight * (1f - (normalizado * progressAnim.value))
            Offset(x, y)
        }

        // 3. Desenho das Barras
        coordenadas.forEachIndexed { index, offset ->
            val ponto = pontos[index]
            val isEssaSelecionada = dataSelecionada == ponto.dataIso
            val existeSelecao = dataSelecionada != null

            val corDaBarra = when {
                isEssaSelecionada -> corPrimaria
                existeSelecao -> corPrimaria.copy(alpha = 0.12f)
                else -> corPrimaria.copy(alpha = 0.45f)
            }

            val barTop = offset.y
            val barHeight = (baseY - barTop).coerceAtLeast(0f)

            // Coluna
            drawRoundRect(
                color = corDaBarra,
                topLeft = Offset(offset.x - (barWidth / 2f), barTop),
                size = Size(barWidth, barHeight),
                cornerRadius = barCornerRadius
            )

            // Quantidade dentro da coluna
            val corTextoInterno = if (isEssaSelecionada) corTextoColuna else corPrimaria
            androidPaint.color = android.graphics.Color.argb(
                (corTextoInterno.alpha * 255).toInt(),
                (corTextoInterno.red * 255).toInt(),
                (corTextoInterno.green * 255).toInt(),
                (corTextoInterno.blue * 255).toInt()
            )
            androidPaint.textSize = 12.sp.toPx()
            androidPaint.isFakeBoldText = true

            if (barHeight > 20.dp.toPx()) {
                drawContext.canvas.nativeCanvas.drawText(
                    "${ponto.quantidadePresentes}",
                    offset.x,
                    barTop + 17.dp.toPx(),
                    androidPaint
                )
            }

            // Data no eixo inferior
            val corData = if (isEssaSelecionada) corPrimaria else corTextoEixo
            androidPaint.color = android.graphics.Color.argb(
                (corData.alpha * 255).toInt(),
                (corData.red * 255).toInt(),
                (corData.green * 255).toInt(),
                (corData.blue * 255).toInt()
            )
            androidPaint.textSize = 10.sp.toPx()
            androidPaint.isFakeBoldText = isEssaSelecionada
            drawContext.canvas.nativeCanvas.drawText(
                ponto.dataFormatada,
                offset.x,
                height,
                androidPaint
            )
        }
    }
}