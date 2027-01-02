package com.example.chama.ui.components.rifas

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.chama.domain.rifas.StatusBloco

internal val VerdePago = Color(0xFF2E7D32)

// Mel âmbar, translúcido: mistura com o fundo, então o texto vem de corTextoSobreTranslucido
private val MelPendente = Color(0x72B07414)

// Verde mais claro: parte do bloco já foi paga
private val VerdeParcial = Color(0x8C2E7D32)

/** Âmbar para texto solto: claro no tema escuro, escuro no tema claro (contraste). */
@Composable
internal fun corTextoPendente(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFE6B04F) else Color(0xFF9A6B00)

/** As cores translúcidas ficam pálidas no tema claro, onde o texto branco não teria contraste. */
@Composable
private fun corTextoSobreTranslucido(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color.White else MaterialTheme.colorScheme.onSurface

/** Cores de fundo e de conteúdo de cada status (o livre é o mais discreto). */
@Composable
internal fun coresDoStatus(status: StatusBloco): Pair<Color, Color> = when (status) {
    StatusBloco.PAGO -> VerdePago to Color.White
    StatusBloco.PARCIAL -> VerdeParcial to corTextoSobreTranslucido()
    StatusBloco.PENDENTE -> MelPendente to corTextoSobreTranslucido()
    StatusBloco.LIVRE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}
