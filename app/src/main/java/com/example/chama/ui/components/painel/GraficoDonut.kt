package com.example.chama.ui.components.painel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.chama.domain.painel.descricaoGraficoFatias

/** Fatia do gráfico: rótulo, quantidade e cor. */
typealias FatiaGrafico = Triple<String, Int, Color>

/** Container padrão dos cards de gráfico do Painel. */
@Composable
fun CardPainelGrafico(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
fun TextoSemDadosPainel(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

/**
 * Gráfico de rosca animado com valor no centro.
 * Com [selecionada] != null, as demais fatias ficam esmaecidas e a selecionada mais grossa.
 */
@Composable
fun GraficoDonut(
    fatias: List<FatiaGrafico>,
    total: Int,
    valorCentral: String,
    rotuloCentral: String,
    selecionada: String? = null,
    // Lido pelo leitor de tela no lugar do desenho
    titulo: String = "Gráfico"
) {
    val progresso = remember { Animatable(0f) }
    LaunchedEffect(fatias) {
        progresso.snapTo(0f)
        progresso.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 700))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(130.dp)
            .clearAndSetSemantics {
                contentDescription = descricaoGraficoFatias(titulo, fatias.map { it.first to it.second })
            }
    ) {
        Canvas(modifier = Modifier.size(110.dp)) {
            var startAngle = -90f
            val strokeNormal = 20.dp.toPx()
            val strokeSelecionado = 26.dp.toPx()

            for ((rotulo, qtd, cor) in fatias) {
                val isSelecionada = selecionada == rotulo
                val sweepAngle = (qtd.toFloat() / total.toFloat()) * 360f * progresso.value
                drawArc(
                    color = if (selecionada == null || isSelecionada) cor else cor.copy(alpha = 0.25f),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(
                        width = if (isSelecionada) strokeSelecionado else strokeNormal,
                        cap = StrokeCap.Butt
                    )
                )
                startAngle += sweepAngle
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valorCentral,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rotuloCentral,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
