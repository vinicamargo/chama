package com.example.chama.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val ColorScheme.escuro: Boolean get() = surface.luminance() < 0.5f

/** Verde de pago, presente, em dia e entrada de dinheiro. O oposto é o `error` do tema. */
val ColorScheme.sucesso: Color get() = if (escuro) VerdeSucessoDark else VerdeSucesso

/** Âmbar de parcial e a receber. */
val ColorScheme.atencao: Color get() = if (escuro) AmbarAtencaoDark else AmbarAtencao
