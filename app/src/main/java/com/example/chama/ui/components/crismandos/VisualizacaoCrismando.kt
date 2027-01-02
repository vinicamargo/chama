package com.example.chama.ui.components.crismandos

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Crismando
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.ui.components.crismandos.section.CardsContato
import com.example.chama.ui.components.crismandos.section.SecaoDadosPessoais
import com.example.chama.ui.components.crismandos.section.SecaoFiliacaoResidencia
import com.example.chama.ui.components.crismandos.section.SecaoFrequencia
import com.example.chama.ui.components.crismandos.section.SecaoRifasVinculadas
import com.example.chama.ui.components.crismandos.section.SecaoSacramentos

/** Seções abertas da ficha. Fica fora da visualização para sobreviver à ida e volta da edição. */
@Stable
class SecoesAbertas {
    var dadosPessoais by mutableStateOf(false)
    var filiacaoResidencia by mutableStateOf(false)
    var sacramentos by mutableStateOf(false)
    var frequencia by mutableStateOf(false)
    var rifas by mutableStateOf(false)
}

/** Nome do crismando e, no carrossel, a posição dele com as setas. Null em [navegacao] esconde as setas. */
@Composable
fun NomeCrismando(nome: String, navegacao: NavegacaoCrismandos?) {
    Text(
        text = nome,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    // Indicador "‹ 12 de 60 ›": mostra que dá para deslizar entre
    // crismandos; as setas também navegam (o carrossel é circular).
    if (navegacao != null) {
        // 8dp acima + ~4dp do respiro da fonte do nome ≈ 12dp abaixo até o divisor
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Botões de 32dp (em vez dos 48dp padrão) para a barra ficar compacta
            IconButton(
                onClick = navegacao.onAnterior,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Crismando anterior",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "${navegacao.posicao} de ${navegacao.total}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = navegacao.onProximo,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Próximo crismando",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Ficha em modo de leitura: contatos no topo e as seções recolhíveis. */
@Composable
fun VisualizacaoCrismando(
    crismando: Crismando,
    secoes: SecoesAbertas,
    blocosVinculados: List<BlocoItemUI>,
    totalFaltas: Int,
    totalPresentes: Int,
    totalEncontrosRealizados: Int,
    porcentagemPresenca: Float,
    corDestaque: Color,
    onAbonarFaltas: () -> Unit,
    onAbrirVincular: () -> Unit,
    onClicarBloco: (BlocoItemUI) -> Unit
) {
    // Contatos sempre visíveis no topo (antes era uma seção recolhível)
    CardsContato(
        crismando = crismando,
        corDestaque = corDestaque,
        modifier = Modifier.padding(vertical = 12.dp)
    )

    DivisorSecao()

    SecaoDadosPessoais(
        crismando = crismando,
        corDestaque = corDestaque,
        isExpandido = secoes.dadosPessoais,
        onToggleExpandir = { secoes.dadosPessoais = !secoes.dadosPessoais }
    )

    DivisorSecao()

    SecaoFiliacaoResidencia(
        crismando = crismando,
        corDestaque = corDestaque,
        isExpandido = secoes.filiacaoResidencia,
        onToggleExpandir = { secoes.filiacaoResidencia = !secoes.filiacaoResidencia }
    )

    DivisorSecao()

    SecaoSacramentos(
        crismando = crismando,
        corDestaque = corDestaque,
        isExpandido = secoes.sacramentos,
        onToggleExpandir = { secoes.sacramentos = !secoes.sacramentos }
    )

    DivisorSecao()

    SecaoFrequencia(
        totalPresentes = totalPresentes,
        totalFaltas = totalFaltas,
        totalEncontrosRealizados = totalEncontrosRealizados,
        porcentagemPresenca = porcentagemPresenca,
        corDestaque = corDestaque,
        isExpandido = secoes.frequencia,
        onToggleExpandir = { secoes.frequencia = !secoes.frequencia }
    )

    if (secoes.frequencia && totalPresentes == 0) {
        Spacer(modifier = Modifier.height(8.dp))
        BotaoContorno(
            onClick = onAbonarFaltas,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Abonar Início Tardio (Limpar Faltas)")
        }
    }

    DivisorSecao()

    SecaoRifasVinculadas(
        blocosVinculados = blocosVinculados,
        corDestaque = corDestaque,
        isExpandido = secoes.rifas,
        onToggleExpandir = { secoes.rifas = !secoes.rifas },
        onAbrirVincular = onAbrirVincular,
        onClicarBloco = onClicarBloco
    )
}

/** Barra inferior da leitura: "Editar" é a ação principal; "Excluir" fica no menu ⋮ do cabeçalho. */
@Composable
fun RowScope.BotaoEditar(onEditar: () -> Unit) {
    BotaoContorno(
        onClick = onEditar,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(12.dp),
        corFundo = MaterialTheme.colorScheme.surface
    ) {
        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Editar")
    }
}

@Composable
private fun DivisorSecao() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}
