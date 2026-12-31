package com.example.chama.ui.components.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AvatarInicialTest {

    @Test
    fun inicial_semAcentoEmMaiuscula() {
        assertEquals("E", inicialDoNome("élcio"))
        assertEquals("A", inicialDoNome("  Ângela"))
        assertEquals("?", inicialDoNome(""))
    }

    @Test
    fun cor_mesmaInicialMesmaCor_vizinhasDiferentes() {
        assertEquals(corDaInicial("Ana"), corDaInicial("Álvaro"))
        assertNotEquals(corDaInicial("Ana"), corDaInicial("Bruno"))
        assertNotEquals(corDaInicial("Luiz"), corDaInicial("Maria"))
    }

    @Test
    fun cor_nomeSemLetra_naoQuebra() {
        assertEquals(corDaInicial("A"), corDaInicial("123"))
    }
}
