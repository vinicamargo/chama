package com.example.chama.utils

import com.example.chama.BuildConfig
import java.time.LocalDate

object DateProvider {
    /** Calculada a cada leitura: o processo pode continuar vivo de um dia para o outro. */
    val dataDeHoje: LocalDate
        get() = if (BuildConfig.DATA_CORTE_MOCK.isNotBlank()) {
            runCatching { LocalDate.parse(BuildConfig.DATA_CORTE_MOCK) }.getOrDefault(LocalDate.now())
        } else {
            LocalDate.now()
        }
}