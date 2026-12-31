package com.example.chama.ui.components.rifas

import java.text.NumberFormat
import java.util.Locale

const val PRECO_RIFA = 5.0
const val RIFAS_POR_BLOCO = 10

fun formatarReais(valor: Double): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(valor)
