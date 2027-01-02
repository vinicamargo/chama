package com.example.chama.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvTest {

    @Test
    fun lerLinha_virgulaEntreAspasNaoSepara() {
        assertEquals(listOf("a,b", "c"), Csv.lerLinha("\"a,b\",c"))
    }

    @Test
    fun lerLinha_aspasDuplasViramUmaAspa() {
        assertEquals(listOf("João \"Jota\"", "x"), Csv.lerLinha("\"João \"\"Jota\"\"\",x"))
    }

    @Test
    fun lerLinha_removeEspacosDosCampos() {
        assertEquals(listOf("a", "b", "c"), Csv.lerLinha("  a , b ,c  "))
    }

    @Test
    fun lerLinha_mantemCamposVaziosInclusiveOUltimo() {
        assertEquals(listOf("a", "", "c", ""), Csv.lerLinha("a,,c,"))
    }

    @Test
    fun lerLinha_linhaVaziaDevolveUmCampoVazio() {
        assertEquals(listOf(""), Csv.lerLinha(""))
    }

    @Test
    fun lerLinha_aspaSoltaNaoLancaExcecao() {
        assertEquals(listOf("a", "bc,d"), Csv.lerLinha("a,b\"c,d"))
    }

    @Test
    fun ler_separaRegistrosComCrlf() {
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), Csv.ler("a,b\r\n1,2\r\n"))
    }

    @Test
    fun ler_mantemQuebraDeLinhaEntreAspas() {
        assertEquals(listOf(listOf("linha1\nlinha2", "b")), Csv.ler("\"linha1\nlinha2\",b"))
    }

    @Test
    fun escapar_idaEVoltaPreservaOsValores() {
        val valores = listOf("simples", "a,b", "com \"aspas\"", "duas\r\nlinhas", " com espaços ", "")
        val texto = valores.joinToString(",") { Csv.escapar(it) }

        assertEquals(listOf(valores), Csv.ler(texto))
    }
}
