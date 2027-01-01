package com.example.chama.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferenciasAppTest {

    private val armazenado = mutableMapOf<String, Int>()
    private fun preferencias() = PreferenciasApp(
        lerInt = { chave, padrao -> armazenado[chave] ?: padrao },
        gravarInt = { chave, valor -> armazenado[chave] = valor }
    )

    @Test
    fun limiteFaltas_comecaNoPadraoQuandoNadaFoiSalvo() {
        assertEquals(PreferenciasApp.LIMITE_FALTAS_PADRAO, preferencias().limiteFaltasAlerta.value)
    }

    @Test
    fun limiteFaltas_salvaEReabreComOValorGravado() {
        preferencias().definirLimiteFaltasAlerta(5)
        assertEquals(5, preferencias().limiteFaltasAlerta.value)
    }

    @Test
    fun limiteFaltas_ficaDentroDosLimites() {
        val prefs = preferencias()
        prefs.definirLimiteFaltasAlerta(0)
        assertEquals(PreferenciasApp.LIMITE_FALTAS_MINIMO, prefs.limiteFaltasAlerta.value)
        prefs.definirLimiteFaltasAlerta(99)
        assertEquals(PreferenciasApp.LIMITE_FALTAS_MAXIMO, prefs.limiteFaltasAlerta.value)

        // Valor inválido já gravado (ex.: versão antiga) é corrigido ao abrir
        armazenado["limite_faltas_alerta"] = -4
        assertEquals(PreferenciasApp.LIMITE_FALTAS_MINIMO, preferencias().limiteFaltasAlerta.value)
    }
}
