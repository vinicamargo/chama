package com.example.chama.ui.components.painel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CardDistribuicaoGenero(
    totalMeninos: Int,
    totalMeninas: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val corMasculino = Color(0xFF1E88E5) // Azul
    val corFeminino = Color(0xFFE91E63)  // Rosa

    // Fatias do gráfico (exibe apenas categorias com quantidade > 0)
    val fatias = remember(totalMeninos, totalMeninas) {
        listOf(
            FatiaGrafico("Meninos", totalMeninos, corMasculino),
            FatiaGrafico("Meninas", totalMeninas, corFeminino)
        ).filter { it.second > 0 }.sortedByDescending { it.second }
    }

    val totalComGenero = remember(totalMeninos, totalMeninas) {
        totalMeninos + totalMeninas
    }

    CardPainelGrafico(modifier = modifier) {
        Text(
            text = "Distribuição por Gênero",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (totalComGenero == 0) {
            TextoSemDadosPainel("Sem dados de gênero cadastrados.")
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                GraficoDonut(
                    fatias = fatias,
                    total = totalComGenero,
                    valorCentral = "$totalComGenero",
                    rotuloCentral = "total"
                )

                Spacer(modifier = Modifier.width(16.dp))

                // Legenda Lateral
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    fatias.forEach { (genero, qtd, cor) ->
                        val perc = (qtd.toFloat() / totalComGenero.toFloat()) * 100f

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(cor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = genero,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = "$qtd (%.0f%%)".format(perc),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = cor
                            )
                        }
                    }
                }
            }
        }
    }
}
