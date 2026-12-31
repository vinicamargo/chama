package com.example.chama.ui.components.rifas

import com.example.chama.data.entity.Rifa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CobrancaRifasTest {

    @Test
    fun mensagem_agrupaPorBlocoOrdenaETotaliza() {
        val pendentes = listOf(
            Rifa(numero = 31, bloco = 4),
            Rifa(numero = 25, bloco = 3),
            Rifa(numero = 21, bloco = 3),
            Rifa(numero = 22, bloco = 3)
        )

        val mensagem = mensagemCobranca("Ana Souza", pendentes, precoRifa = 5.0)

        assertEquals(
            "Olá, Ana! Tudo bem?\n" +
                "Passando para lembrar do acerto das rifas da Crisma:\n" +
                "• Bloco 3: nº 21, 22 e 25\n" +
                "• Bloco 4: nº 31\n" +
                "Total pendente: 4 rifas (${formatarReais(20.0)}).\n" +
                "Obrigado!",
            mensagem
        )
    }

    @Test
    fun mensagem_umaRifaNoSingular() {
        val mensagem = mensagemCobranca("Pedro", listOf(Rifa(numero = 7, bloco = 1)), precoRifa = 5.0)

        assertTrue(mensagem.contains("• Bloco 1: nº 7\n"))
        assertTrue(mensagem.contains("Total pendente: 1 rifa (${formatarReais(5.0)})."))
    }

    @Test
    fun mensagem_paraResponsavel_citaOCrismando() {
        val mensagem = mensagemCobranca("Lucas Cavalcanti", listOf(Rifa(numero = 1, bloco = 1)), responsavel = true)

        assertTrue(mensagem.startsWith("Olá! Tudo bem? Aqui é da Crisma, sobre as rifas de Lucas."))
    }

    @Test
    fun juntarComE_formataListas() {
        assertEquals("", juntarComE(emptyList()))
        assertEquals("1", juntarComE(listOf("1")))
        assertEquals("1 e 2", juntarComE(listOf("1", "2")))
        assertEquals("1, 2 e 3", juntarComE(listOf("1", "2", "3")))
    }
}
