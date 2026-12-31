package com.example.chama.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PdfPresencaGeneratorTest {

    @Test
    fun rotuloCertidao_entregueMarcaCheck() {
        assertEquals("✓", rotuloCertidaoBatismo(isBatizado = true, batizadoNaDiocese = false, certidaoEntregue = true))
        // Entregue tem prioridade sobre dispensada
        assertEquals("✓", rotuloCertidaoBatismo(isBatizado = true, batizadoNaDiocese = true, certidaoEntregue = true))
    }

    @Test
    fun rotuloCertidao_batizadoNaDioceseSemCertidaoFicaDispensado() {
        assertEquals("D", rotuloCertidaoBatismo(isBatizado = true, batizadoNaDiocese = true, certidaoEntregue = false))
    }

    @Test
    fun rotuloCertidao_foraDaDioceseSemCertidaoFicaVazio() {
        assertEquals("", rotuloCertidaoBatismo(isBatizado = true, batizadoNaDiocese = false, certidaoEntregue = false))
    }

    @Test
    fun rotuloCertidao_naoBatizadoNuncaMarca() {
        // batizadoNaDiocese tem default true no banco: não pode virar ✓ nem D
        assertEquals("", rotuloCertidaoBatismo(isBatizado = false, batizadoNaDiocese = true, certidaoEntregue = false))
        assertEquals("", rotuloCertidaoBatismo(isBatizado = false, batizadoNaDiocese = true, certidaoEntregue = true))
    }

    @Test
    fun subtitulo_semDatasNaoMostraAno() {
        assertEquals("Catequese de Crisma", subtituloCatequese(emptyList()))
    }

    @Test
    fun subtitulo_mesmoAnoMostraUmAnoSo() {
        val datas = listOf(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 11, 20))
        assertEquals("Catequese de Crisma (2026)", subtituloCatequese(datas))
    }

    @Test
    fun subtitulo_anosDiferentesUsaPrimeiroEUltimoEncontro() {
        val datas = listOf(LocalDate.of(2027, 5, 2), LocalDate.of(2026, 2, 8), LocalDate.of(2026, 9, 1))
        assertEquals("Catequese de Crisma (2026/2027)", subtituloCatequese(datas))
    }

    @Test
    fun percentual_arredondaEmVezDeTruncar() {
        assertEquals(67, percentualPresenca(presencas = 2, encontrosValidos = 3))
        assertEquals(33, percentualPresenca(presencas = 1, encontrosValidos = 3))
        assertEquals(50, percentualPresenca(presencas = 1, encontrosValidos = 2))
        assertEquals(100, percentualPresenca(presencas = 4, encontrosValidos = 4))
    }

    @Test
    fun percentual_semEncontrosValidosContaComoCem() {
        assertEquals(100, percentualPresenca(presencas = 0, encontrosValidos = 0))
    }
}
