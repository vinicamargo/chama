package com.example.chama.data

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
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

    @Test
    fun de_leEGravaNoSharedPreferences() {
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        val sharedPreferences = mockk<SharedPreferences>()
        every { sharedPreferences.getInt("limite_faltas_alerta", PreferenciasApp.LIMITE_FALTAS_PADRAO) } returns 7
        every { sharedPreferences.edit() } returns editor

        val prefs = PreferenciasApp.de(sharedPreferences)
        assertEquals(7, prefs.limiteFaltasAlerta.value)

        prefs.definirLimiteFaltasAlerta(4)
        assertEquals(4, prefs.limiteFaltasAlerta.value)
        verifyOrder {
            editor.putInt("limite_faltas_alerta", 4)
            editor.apply()
        }
    }
}
