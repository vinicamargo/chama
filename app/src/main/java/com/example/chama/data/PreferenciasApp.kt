package com.example.chama.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferências do app (tela de Configurações). Guardadas fora do banco: não entram no backup
 * e não mudam de turma para turma.
 *
 * Recebe funções de leitura/gravação em vez do SharedPreferences direto para poder ser
 * testada sem Android; use [PreferenciasApp.de] no app.
 */
class PreferenciasApp(
    private val lerInt: (chave: String, padrao: Int) -> Int,
    private val gravarInt: (chave: String, valor: Int) -> Unit
) {
    private val _limiteFaltasAlerta = MutableStateFlow(
        limiteFaltasValido(lerInt(CHAVE_LIMITE_FALTAS, LIMITE_FALTAS_PADRAO))
    )

    /** A partir de quantas faltas o crismando entra no alerta do Painel. */
    val limiteFaltasAlerta: StateFlow<Int> = _limiteFaltasAlerta.asStateFlow()

    fun definirLimiteFaltasAlerta(valor: Int) {
        val valido = limiteFaltasValido(valor)
        _limiteFaltasAlerta.value = valido
        gravarInt(CHAVE_LIMITE_FALTAS, valido)
    }

    companion object {
        const val LIMITE_FALTAS_PADRAO = 3
        const val LIMITE_FALTAS_MINIMO = 1
        const val LIMITE_FALTAS_MAXIMO = 10
        private const val CHAVE_LIMITE_FALTAS = "limite_faltas_alerta"

        fun limiteFaltasValido(valor: Int): Int = valor.coerceIn(LIMITE_FALTAS_MINIMO, LIMITE_FALTAS_MAXIMO)

        fun de(prefs: SharedPreferences) = PreferenciasApp(
            lerInt = { chave, padrao -> prefs.getInt(chave, padrao) },
            gravarInt = { chave, valor -> prefs.edit { putInt(chave, valor) } }
        )
    }
}
