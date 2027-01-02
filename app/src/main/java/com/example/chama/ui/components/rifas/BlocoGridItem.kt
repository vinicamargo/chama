package com.example.chama.ui.components.rifas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentReturned
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chama.data.entity.Rifa
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.domain.rifas.rotuloDoStatus
import com.example.chama.domain.rifas.statusDoBloco

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlocoGridItem(
    blocoNum: Int,
    rifas: List<Rifa>,
    nomeVendedor: String?,
    isSelecionado: Boolean,
    onClick: () -> Unit,
    devolvido: Boolean = false
) {
    val status = statusDoBloco(rifas)
    val (containerColor, contentColor) = coresDoStatus(status)
    val primeiroNome = nomeVendedor?.trim()?.substringBefore(" ")?.ifBlank { null }

    val inicio = (blocoNum - 1) * 10 + 1
    val fim = inicio + 9

    val descricao = buildString {
        append("Bloco $blocoNum, rifas $inicio a $fim, ${rotuloDoStatus(status)}")
        if (status == StatusBloco.PARCIAL) append(", ${rifas.count { it.estaPaga }} de ${rifas.size} pagas")
        nomeVendedor?.let { append(", vendedor $it") }
        if (devolvido) append(", devolvido")
    }

    Card(
        modifier = Modifier
            .aspectRatio(1.1f)
            .combinedClickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = when {
            isSelecionado -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
            status == StatusBloco.LIVRE -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> null
        }
        // Sem elevação: as cores são translúcidas e a sombra apareceria por dentro do card
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (devolvido) {
                Icon(
                    imageVector = Icons.Default.AssignmentReturned,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(12.dp)
                )
            }
            if (status == StatusBloco.PARCIAL) {
                Text(
                    text = "${rifas.count { it.estaPaga }}/${rifas.size}",
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                )
            }
            if (status == StatusBloco.PAGO) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$blocoNum",
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = "$inicio-$fim",
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                if (primeiroNome != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = primeiroNome,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
