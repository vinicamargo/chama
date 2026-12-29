package com.example.chama.ui.components.common.detalhescrismando.section

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Crismando

private val VerdeWhatsApp = Color(0xFF25D366)

/**
 * Contatos (crismando e responsável) sempre visíveis nos detalhes, agrupados num
 * único cartão com atalhos de WhatsApp e ligação. Substitui a antiga seção
 * recolhível "Contato".
 */
@Composable
fun CardsContato(
    crismando: Crismando,
    corDestaque: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Resolve o nome direto do responsável com o parentesco para o título
    val nomeResponsavel = when (crismando.relacionamentoResponsavel?.trim()?.lowercase()) {
        "pai" -> crismando.nomePai?.ifBlank { null }
        "mãe", "mae" -> crismando.nomeMae?.ifBlank { null }
        else -> null
    } ?: crismando.nomePai?.ifBlank { null }
    ?: crismando.nomeMae?.ifBlank { null }

    val tituloResponsavel = buildString {
        if (!nomeResponsavel.isNullOrBlank()) {
            append(nomeResponsavel)
            crismando.relacionamentoResponsavel?.let { append(" ($it)") }
        } else if (!crismando.relacionamentoResponsavel.isNullOrBlank()) {
            append("Responsável (${crismando.relacionamentoResponsavel})")
        } else {
            append("Responsável")
        }
    }

    // Sem borda: só um fundo suave agrupa os dois contatos
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column {
            LinhaContato(
                titulo = "Crismando",
                telefone = crismando.celular,
                corDestaque = corDestaque,
                onLigar = { tel -> ligar(context, tel) },
                onWhatsApp = { tel -> abrirWhatsApp(context, tel) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            LinhaContato(
                titulo = tituloResponsavel,
                telefone = crismando.celularResponsavel,
                corDestaque = corDestaque,
                onLigar = { tel -> ligar(context, tel) },
                onWhatsApp = { tel -> abrirWhatsApp(context, tel) }
            )
        }
    }
}

private fun ligar(context: Context, digitos: String) {
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digitos")))
}

private fun abrirWhatsApp(context: Context, digitos: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/55$digitos")))
}

@Composable
private fun LinhaContato(
    titulo: String,
    telefone: String?,
    corDestaque: Color,
    onLigar: (String) -> Unit,
    onWhatsApp: (String) -> Unit
) {
    val digitos = telefone?.filter { it.isDigit() } ?: ""
    val temNumero = digitos.isNotBlank()
    val telefoneFormatado = when (digitos.length) {
        11 -> "(${digitos.substring(0, 2)}) ${digitos.substring(2, 7)}-${digitos.substring(7)}"
        10 -> "(${digitos.substring(0, 2)}) ${digitos.substring(2, 6)}-${digitos.substring(6)}"
        else -> telefone?.ifBlank { null } ?: "Não informado"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = telefoneFormatado,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (temNumero) FontWeight.SemiBold else FontWeight.Normal,
                // O número nunca quebra: "(11)" e o resto ficam sempre juntos
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color = if (temNumero) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                }
            )
        }

        if (temNumero) {
            Spacer(modifier = Modifier.width(6.dp))

            // Botões tonais de 40dp (ícone 22dp), lado a lado
            FilledTonalIconButton(
                onClick = { onWhatsApp(digitos) },
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = VerdeWhatsApp.copy(alpha = 0.15f),
                    contentColor = VerdeWhatsApp
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = "WhatsApp de $titulo",
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalIconButton(
                onClick = { onLigar(digitos) },
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = corDestaque.copy(alpha = 0.15f),
                    contentColor = corDestaque
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Ligar para $titulo",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
