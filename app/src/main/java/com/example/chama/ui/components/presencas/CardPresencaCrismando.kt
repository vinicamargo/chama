package com.example.chama.ui.components.presencas

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.ui.components.common.AvatarInicial
import com.example.chama.BuildConfig
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.StatusPresenca

@Composable
fun CardPresencaCrismando(
    crismando: Crismando,
    status: StatusPresenca,
    selecionado: Boolean,
    onClick: () -> Unit,
    onInfoClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null
) = CardPresencaPessoa(
    nome = crismando.nome,
    fotoUrl = crismando.fotoUrl.takeIf { BuildConfig.FEATURE_FOTO_CRISMANDO },
    status = status,
    selecionado = selecionado,
    onClick = onClick,
    onInfoClick = onInfoClick,
    onLongClick = onLongClick,
    onDoubleClick = onDoubleClick
)

/** Card de presença de qualquer pessoa da lista (crismando ou colaborador). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardPresencaPessoa(
    nome: String,
    fotoUrl: String?,
    status: StatusPresenca,
    selecionado: Boolean,
    onClick: () -> Unit,
    onInfoClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null
) {
    // As cores de status são translúcidas; elas são compostas sobre a surface para gerar
    // um fundo opaco. Com fundo translúcido, a sombra da elevação aparece através do card.
    val surface = MaterialTheme.colorScheme.surface
    val corFundo by animateColorAsState(
        targetValue = when (status) {
            StatusPresenca.PRESENTE -> Color(0x4A15981C)
            StatusPresenca.FALTA -> Color(0x4A9B0A0A)
            StatusPresenca.JUSTIFICADO,
            StatusPresenca.NAO_INSCRITO -> Color(0x59E65100)
        }.compositeOver(surface),
        label = "AnimacaoCorStatus"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "Mais opções de presença",
                onDoubleClick = onDoubleClick
            ),
        colors = CardDefaults.cardColors(containerColor = corFundo),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (selecionado) 6.dp else 1.dp
        ),
        border = if (selecionado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar: inicial colorida, ou a foto quando o recurso de fotos está ligado
            AvatarInicial(
                nome = nome,
                fotoUrl = fotoUrl,
                modifier = if (onInfoClick != null) Modifier.clickable { onInfoClick() } else Modifier
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = nome,
                modifier = Modifier.weight(1f),
                style = if (selecionado)
                    MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                else
                    MaterialTheme.typography.bodyLarge
            )

            // Ícone de info à direita: abre os detalhes do crismando.
            // Tamanho de 40dp mantém a altura do card e uma área de toque confortável.
            if (onInfoClick != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Ver detalhes") { onInfoClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Detalhes de $nome",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}