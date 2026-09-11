package com.example.chama.utils

import com.example.chama.BuildConfig
import java.time.LocalDate

object DateProvider {
    val dataDeHoje: LocalDate by lazy {
        if (BuildConfig.DATA_CORTE_MOCK.isNotBlank()) {
            runCatching { LocalDate.parse(BuildConfig.DATA_CORTE_MOCK) }.getOrDefault(LocalDate.now())
        } else {
            LocalDate.now()
        }
    }
}