package com.example.chama.ui.components.painel

import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PainelCalculosTest {

    private val hoje = LocalDate.of(2026, 6, 15)

    private fun crismando(id: Long, nascimento: String? = null) =
        Crismando(crismandoId = id, nome = "C$id", dataNascimento = nascimento)

    // ---------- Encontros e frequência ----------

    @Test
    fun encontrosAteHoje_incluiHojeEIgnoraFuturosEInvalidos() {
        val dias = listOf("2026-06-01", "2026-06-15", "2026-06-22", "lixo")
        assertEquals(listOf("2026-06-01", "2026-06-15"), encontrosAteHoje(dias, hoje))
    }

    @Test
    fun justificadoContaComoPresencaENaoInscritoFicaForaDaConta() {
        assertTrue(StatusPresenca.PRESENTE.contaComoPresenca())
        assertTrue(StatusPresenca.JUSTIFICADO.contaComoPresenca())
        assertEquals(false, StatusPresenca.NAO_INSCRITO.contaComoPresenca())
        assertEquals(false, StatusPresenca.FALTA.contaComoPresenca())

        assertTrue(StatusPresenca.NAO_INSCRITO.foraDaConta())
        assertEquals(false, StatusPresenca.FALTA.foraDaConta())
    }

    @Test
    fun frequenciaDoEncontro_naoInscritoSaiDaBaseESemRegistroEhFalta() {
        // 5 na turma: 2 presentes, 1 justificado, 1 não inscrito, 1 sem registro
        val dia = frequenciaDoEncontro(
            totalPessoas = 5,
            statusDoDia = listOf(
                StatusPresenca.PRESENTE, StatusPresenca.PRESENTE,
                StatusPresenca.JUSTIFICADO, StatusPresenca.NAO_INSCRITO
            )
        )
        assertEquals(3, dia.presentes)
        assertEquals(1, dia.faltas)
        assertEquals(75f, dia.porcentagem, 0.001f)

        val todosNaoInscritos = frequenciaDoEncontro(1, listOf(StatusPresenca.NAO_INSCRITO))
        assertEquals(0, todosNaoInscritos.faltas)
        assertEquals(0f, todosNaoInscritos.porcentagem, 0.001f)
    }

    @Test
    fun pontosFrequencia_ultimosCincoEmOrdemComARegraDoEncontro() {
        val encontros = listOf("2026-06-29", "2026-06-01", "2026-06-08", "2026-06-15", "2026-06-22", "2026-05-25")
        val statusPorData = mapOf(
            "2026-06-29" to listOf(StatusPresenca.PRESENTE, StatusPresenca.NAO_INSCRITO),
            "2026-05-25" to listOf(StatusPresenca.PRESENTE) // fica de fora: só os 5 últimos
        )
        val pontos = pontosFrequencia(totalPessoas = 3, statusPorData = statusPorData, encontros = encontros)

        assertEquals(listOf("01/06", "08/06", "15/06", "22/06", "29/06"), pontos.map { it.dataFormatada })
        assertEquals(0, pontos.first().quantidadePresentes)
        assertEquals(0f, pontos.first().porcentagem, 0.001f)
        // 29/06: 3 pessoas, 1 não inscrito fora da base, 1 presente de 2
        assertEquals(1, pontos.last().quantidadePresentes)
        assertEquals(50f, pontos.last().porcentagem, 0.001f)
        assertTrue(pontosFrequencia(3, emptyMap(), emptyList()).isEmpty())
    }

    @Test
    fun metricasGerais_naoInscritoSaiDaBase() {
        // 2 crismandos x 2 encontros = 4; um "Não inscrito" deixa a base em 3
        val encontros = listOf("2026-06-01", "2026-06-08")
        val presencas = listOf(
            Presenca(1, "2026-06-01", StatusPresenca.PRESENTE),
            Presenca(1, "2026-06-08", StatusPresenca.PRESENTE),
            Presenca(2, "2026-06-01", StatusPresenca.NAO_INSCRITO),
            Presenca(2, "2026-06-08", StatusPresenca.PRESENTE)
        )
        val m = calcularMetricasGerais(totalCrismandos = 2, presencas = presencas, encontros = encontros)
        assertEquals(100f, m.porcentagemPresenca, 0.001f)
        assertEquals(0f, m.mediaFaltasPorEncontro, 0.001f)
    }

    @Test
    fun metricasGerais_semRegistroContaComoFalta() {
        val encontros = listOf("2026-06-01", "2026-06-08")
        val presencas = listOf(
            Presenca(1, "2026-06-01", StatusPresenca.PRESENTE),
            Presenca(2, "2026-06-01", StatusPresenca.JUSTIFICADO),
            Presenca(1, "2026-06-08", StatusPresenca.FALTA),
            // fora dos encontros considerados: ignorado
            Presenca(2, "2026-06-22", StatusPresenca.PRESENTE)
        )
        val m = calcularMetricasGerais(totalCrismandos = 2, presencas = presencas, encontros = encontros)
        assertEquals(2, m.encontros)
        assertEquals(50f, m.porcentagemPresenca, 0.001f)
        assertEquals(1f, m.mediaFaltasPorEncontro, 0.001f)
    }

    @Test
    fun metricasGerais_semEncontrosEhCemPorCento() {
        val m = calcularMetricasGerais(totalCrismandos = 3, presencas = emptyList(), encontros = emptyList())
        assertEquals(0, m.encontros)
        assertEquals(100f, m.porcentagemPresenca, 0.001f)
        assertEquals(0f, m.mediaFaltasPorEncontro, 0.001f)
    }

    @Test
    fun faltasPorCrismando_contaPorPessoa() {
        val encontros = listOf("2026-06-01", "2026-06-08", "2026-06-15")
        val presencas = listOf(
            Presenca(1, "2026-06-01", StatusPresenca.PRESENTE),
            Presenca(1, "2026-06-08", StatusPresenca.NAO_INSCRITO),
            Presenca(1, "2026-06-15", StatusPresenca.FALTA),
            Presenca(2, "2026-06-01", StatusPresenca.FALTA)
        )
        val lista = calcularFaltasPorCrismando(listOf(crismando(1), crismando(2)), presencas, encontros)

        // 06-08 "Não inscrito" fica fora: 1 presença e 1 falta em 2 encontros
        assertEquals(1, lista[0].totalPresentes)
        assertEquals(1, lista[0].totalFaltas)
        assertEquals(50f, lista[0].porcentagemPresenca, 0.01f)
        assertEquals(0, lista[1].totalPresentes)
        assertEquals(3, lista[1].totalFaltas)
        assertEquals(0f, lista[1].porcentagemPresenca, 0.001f)
    }

    @Test
    fun faltasPorCrismando_semEncontrosEhCemPorCento() {
        val lista = calcularFaltasPorCrismando(listOf(crismando(1)), emptyList(), emptyList())
        assertEquals(0, lista.single().totalFaltas)
        assertEquals(100f, lista.single().porcentagemPresenca, 0.001f)
    }

    // ---------- Idade e faixa etária ----------

    @Test
    fun idadeEm_usaADataInformada() {
        assertEquals(15, idadeEm(crismando(1, "2011-06-15"), hoje))
        assertEquals(14, idadeEm(crismando(1, "2011-06-16"), hoje))
        assertNull(idadeEm(crismando(1, null), hoje))
        assertNull(idadeEm(crismando(1, "31/02/2010"), hoje))
    }

    @Test
    fun faixaEtaria_limitesDasFaixas() {
        assertEquals("< 13 anos", faixaEtaria(12))
        assertEquals("13 - 15 anos", faixaEtaria(13))
        assertEquals("13 - 15 anos", faixaEtaria(15))
        assertEquals("16 - 17 anos", faixaEtaria(17))
        assertEquals("18 - 19 anos", faixaEtaria(18))
        assertEquals("18 - 19 anos", faixaEtaria(19))
        assertEquals("20 - 25 anos", faixaEtaria(20))
        assertEquals("20 - 25 anos", faixaEtaria(25))
        assertEquals("26+ anos", faixaEtaria(26))
    }

    @Test
    fun agruparPorFaixaEtaria_mantemFaixasBaseESo26MaisQuandoHa() {
        val semAdultos = agruparPorFaixaEtaria(
            listOf(crismando(1, "2014-01-01"), crismando(2, "2010-01-01"), crismando(3, null)),
            hoje
        )
        assertEquals(
            listOf("< 13 anos", "13 - 15 anos", "16 - 17 anos", "18 - 19 anos", "20 - 25 anos"),
            semAdultos.keys.toList()
        )
        assertEquals(1, semAdultos.getValue("< 13 anos").size)
        assertEquals(1, semAdultos.getValue("16 - 17 anos").size)
        // sem data de nascimento fica de fora
        assertEquals(2, semAdultos.values.sumOf { it.size })

        val comAdulto = agruparPorFaixaEtaria(listOf(crismando(4, "1990-01-01")), hoje)
        assertEquals("26+ anos", comAdulto.keys.last())
        assertEquals(36, comAdulto.getValue("26+ anos").single().idadeExata)
    }

    // ---------- Aniversários ----------

    @Test
    fun proximosAniversariantes_janelaOrdemEViradaDeAno() {
        val dezembro = LocalDate.of(2026, 12, 20)
        val lista = proximosAniversariantes(
            listOf(
                crismando(1, "2010-01-05"), // vira o ano: 16 dias
                crismando(2, "2010-12-20"), // hoje: 0 dias
                crismando(3, "2010-12-19"), // ontem: só no ano que vem, fora da janela
                crismando(4, "2010-03-01"), // longe
                crismando(5, null)
            ),
            dezembro
        )
        assertEquals(listOf(2L, 1L), lista.map { it.crismando.crismandoId })
        assertEquals(0L, lista[0].diasRestantes)
        assertEquals(16, lista[0].idadeQueVaiFazer)
        assertEquals(LocalDate.of(2027, 1, 5), lista[1].dataAniversario)
        assertEquals(17, lista[1].idadeQueVaiFazer)
    }

    @Test
    fun proximosAniversariantes_29DeFevereiroEmAnoComumVira28() {
        val lista = proximosAniversariantes(listOf(crismando(1, "2012-02-29")), LocalDate.of(2027, 2, 10))
        assertEquals(LocalDate.of(2027, 2, 28), lista.single().dataAniversario)
        assertEquals(15, lista.single().idadeQueVaiFazer)
    }

    // ---------- Vida sacramental ----------

    private val naoBatizado = Crismando(crismandoId = 1, nome = "A", isBatizado = false)
    private val dispensado = Crismando(crismandoId = 2, nome = "B", isBatizado = true, batizadoNaDiocese = true)
    private val entregue = Crismando(
        crismandoId = 3, nome = "C", isBatizado = true, batizadoNaDiocese = false, certidaoBatismoEntregue = true
    )
    private val pendente = Crismando(
        crismandoId = 4, nome = "D", isBatizado = true, batizadoNaDiocese = false,
        certidaoBatismoEntregue = false, temPrimeiraComunhao = true
    )
    private val turma = listOf(naoBatizado, dispensado, entregue, pendente)

    @Test
    fun resumoCertidao_consideraApenasBatizados() {
        val r = resumoSacramento(TipoSacramentoGrafico.Certidao, turma)
        assertEquals(listOf(dispensado, entregue), r.sim)
        assertEquals(listOf(pendente), r.nao)
        assertEquals(1, r.foraDaConta)
        assertEquals(3, r.base)
    }

    @Test
    fun resumoBatismoEComunhao_contamATurmaToda() {
        val batismo = resumoSacramento(TipoSacramentoGrafico.Batismo, turma)
        assertEquals(3, batismo.sim.size)
        assertEquals(listOf(naoBatizado), batismo.nao)
        assertEquals(0, batismo.foraDaConta)

        val comunhao = resumoSacramento(TipoSacramentoGrafico.Comunhao, turma)
        assertEquals(listOf(pendente), comunhao.sim)
        assertEquals(4, comunhao.base)
    }

    @Test
    fun descricaoCertidao_singularPluralENenhum() {
        assertTrue(descricaoCertidao(0).startsWith("Considera apenas os batizados. "))
        assertTrue(descricaoCertidao(1).contains("(1 não batizado fica de fora)"))
        assertTrue(descricaoCertidao(3).contains("(3 não batizados ficam de fora)"))
        assertTrue(descricaoCertidao(0).contains("Diocese de Santo André"))
    }

    // ---------- Acessibilidade ----------

    @Test
    fun descricaoGraficoFatias_totalEPercentuais() {
        assertEquals(
            "Faixa etária, 30 no total: 13 - 15 anos, 12 (40%); 16 - 17 anos, 18 (60%)",
            descricaoGraficoFatias("Faixa etária", listOf("13 - 15 anos" to 12, "16 - 17 anos" to 18))
        )
        assertEquals("Gênero: sem dados", descricaoGraficoFatias("Gênero", listOf("Meninos" to 0)))
    }

    @Test
    fun descricaoGraficoBarras_singularPluralEVazio() {
        val pontos = listOf(
            PontoFrequencia("2026-06-08", "08/06", 75f, 18),
            PontoFrequencia("2026-06-15", "15/06", 4.6f, 1)
        )
        assertEquals(
            "Presença: 08/06, 18 presentes, 75%; 15/06, 1 presente, 5%",
            descricaoGraficoBarras("Presença", pontos)
        )
        assertEquals("Presença: sem encontros", descricaoGraficoBarras("Presença", emptyList()))
    }
}
