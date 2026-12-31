package com.example.chama.ui.components.painel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Crismando
import java.time.LocalDate

private enum class AbaPerfil(val rotulo: String) {
    FAIXA_ETARIA("Faixa etária"),
    GENERO("Gênero")
}

/** Faixa etária e gênero num só card, com alternador no topo. */
@Composable
fun CardPerfilTurma(
    crismandos: List<Crismando>,
    hoje: LocalDate,
    totalMeninos: Int,
    totalMeninas: Int,
    onCrismandoClick: (Crismando) -> Unit,
    modifier: Modifier = Modifier
) {
    var aba by rememberSaveable { mutableStateOf(AbaPerfil.FAIXA_ETARIA) }

    CardPainelGrafico(modifier = modifier) {
        Text(
            text = "Perfil da Turma",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbaPerfil.entries.forEach { opcao ->
                FiltroBotaoTab(
                    texto = opcao.rotulo,
                    selecionado = aba == opcao,
                    corDestaque = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { aba = opcao }
                )
            }
        }

        when (aba) {
            AbaPerfil.FAIXA_ETARIA -> ConteudoFaixaEtaria(crismandos, hoje, onCrismandoClick)
            AbaPerfil.GENERO -> ConteudoGenero(totalMeninos, totalMeninas)
        }
    }
}
