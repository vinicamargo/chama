package com.example.chama.ui.components.painel

import com.example.chama.Tela
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.screens.CrismandoFaltasInfo
import com.example.chama.ui.screens.FiltroDevolucao
import com.example.chama.ui.screens.StatusBloco
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PainelResumosTest {

    // ---------- Alertas ----------

    @Test
    fun alertas_contaFaltososAPartirDoLimiteECertidoesPendentes() {
        val c = Crismando(crismandoId = 1, nome = "A")
        val faltas = listOf(
            CrismandoFaltasInfo(c, totalFaltas = 3, totalPresentes = 0, porcentagemPresenca = 0f),
            CrismandoFaltasInfo(c, totalFaltas = 2, totalPresentes = 0, porcentagemPresenca = 0f)
        )
        val pendente = Crismando(nome = "P", isBatizado = true, batizadoNaDiocese = false, certidaoBatismoEntregue = false)
        val naoBatizado = Crismando(nome = "N", isBatizado = false)

        val alertas = calcularAlertas(faltas, listOf(pendente, naoBatizado))
        assertEquals(1, alertas.crismandosComMuitasFaltas)
        assertEquals(1, alertas.certidoesPendentes)
        assertTrue(alertas.temAlerta)
        assertFalse(calcularAlertas(emptyList(), listOf(naoBatizado)).temAlerta)

        // Limite configurado: com 2, os dois entram; com 4, nenhum
        assertEquals(2, calcularAlertas(faltas, emptyList(), limiteFaltas = 2).crismandosComMuitasFaltas)
        val comQuatro = calcularAlertas(faltas, emptyList(), limiteFaltas = 4)
        assertEquals(0, comQuatro.crismandosComMuitasFaltas)
        assertEquals(4, comQuatro.limiteFaltas)
    }

    // ---------- Rifas ----------

    private fun bloco(bloco: Int, vendedor: Long?, pagas: Int, total: Int = 10) = (0 until total).map { i ->
        Rifa(numero = bloco * 100 + i, bloco = bloco, vendedorId = vendedor, estaPaga = i < pagas)
    }

    @Test
    fun resumoRifas_valoresEStatusDosBlocos() {
        val rifas = bloco(1, vendedor = 7, pagas = 0) +   // pendente, a devolver
            bloco(2, vendedor = 7, pagas = 4) +           // parcial, devolvido
            bloco(3, vendedor = 8, pagas = 10) +          // pago, a devolver
            bloco(4, vendedor = null, pagas = 0)          // livre: não é dívida nem devolução
        val devolucoes = mapOf(
            2 to DevolucaoBloco(bloco = 2, vendedorId = 7, data = "2026-06-01"),
            // devolução de outro vendedor não vale
            3 to DevolucaoBloco(bloco = 3, vendedorId = 99, data = "2026-06-01")
        )
        val r = resumoRifasPainel(rifas, devolucoes)

        assertEquals(4, r.totalBlocos)
        assertEquals(14 * 5.0, r.valorRecebido, 0.001)
        assertEquals(16 * 5.0, r.valorAReceber, 0.001)
        assertEquals(1, r.blocosPendentes)
        assertEquals(1, r.blocosParciais)
        assertEquals(2, r.blocosADevolver)
        assertEquals(70f / 150f, r.progressoRecebido, 0.001f)
    }

    @Test
    fun resumoRifas_semRifas() {
        val r = resumoRifasPainel(emptyList(), emptyMap())
        assertEquals(0, r.totalBlocos)
        assertEquals(0f, r.progressoRecebido, 0.001f)
    }

    @Test
    fun textoAlertaDevolucao_nadaSingularEPlural() {
        assertNull(textoAlertaDevolucao(0))
        assertEquals("1 bloco de rifa ainda não devolvido", textoAlertaDevolucao(1))
        assertEquals("4 blocos de rifa ainda não devolvidos", textoAlertaDevolucao(4))
    }

    // ---------- Equipe ----------

    @Test
    fun frequenciaEquipe_ordenaPorQuemMaisVeioEUsaMesmaRegraDosCrismandos() {
        val ana = Colaborador(colaboradorId = 1, nome = "Ana")
        val bia = Colaborador(colaboradorId = 2, nome = "Bia")
        val caio = Colaborador(colaboradorId = 3, nome = "Caio")
        val encontros = listOf("2026-06-01", "2026-06-08")
        val presencas = listOf(
            PresencaColaborador(1, "2026-06-01", StatusPresenca.PRESENTE),
            PresencaColaborador(1, "2026-06-08", StatusPresenca.JUSTIFICADO),
            PresencaColaborador(2, "2026-06-01", StatusPresenca.FALTA),
            PresencaColaborador(3, "2026-06-01", StatusPresenca.PRESENTE),
            PresencaColaborador(3, "2026-06-15", StatusPresenca.PRESENTE) // fora dos encontros
        )
        val f = calcularFrequenciaEquipe(listOf(ana, bia, caio), presencas, encontros)

        assertEquals(listOf("Ana", "Caio", "Bia"), f.pessoas.map { it.colaborador.nome })
        assertEquals(2, f.pessoas[0].presentes)
        assertEquals(50f, f.pessoas[1].porcentagemPresenca, 0.001f)
        assertEquals(2, f.pessoas[2].faltas)
        assertEquals(50f, f.porcentagemGeral, 0.001f)
    }

    @Test
    fun frequenciaEquipe_naoInscritoFicaForaDaConta() {
        val dani = Colaborador(colaboradorId = 4, nome = "Dani")
        val encontros = listOf("2026-06-01", "2026-06-08")
        val presencas = listOf(
            PresencaColaborador(4, "2026-06-01", StatusPresenca.NAO_INSCRITO),
            PresencaColaborador(4, "2026-06-08", StatusPresenca.PRESENTE)
        )
        val f = calcularFrequenciaEquipe(listOf(dani), presencas, encontros)
        assertEquals(0, f.pessoas.single().faltas)
        assertEquals(100f, f.pessoas.single().porcentagemPresenca, 0.001f)
        assertEquals(100f, f.porcentagemGeral, 0.001f)
    }

    @Test
    fun frequenciaEquipe_semEncontrosEhCemPorCento() {
        val f = calcularFrequenciaEquipe(listOf(Colaborador(colaboradorId = 1, nome = "Ana")), emptyList(), emptyList())
        assertEquals(100f, f.porcentagemGeral, 0.001f)
        assertEquals(0, f.pessoas.single().faltas)
    }

    @Test
    fun pontosPresencaEquipe_ultimosEncontrosEmOrdem() {
        val encontros = (1..7).map { "2026-06-%02d".format(it) }.reversed()
        val presencas = listOf(
            PresencaColaborador(1, "2026-06-07", StatusPresenca.PRESENTE),
            PresencaColaborador(2, "2026-06-07", StatusPresenca.NAO_INSCRITO),
            PresencaColaborador(3, "2026-06-07", StatusPresenca.FALTA),
            PresencaColaborador(1, "2026-06-01", StatusPresenca.PRESENTE) // fora dos 5 últimos
        )
        val pontos = pontosPresencaEquipe(totalColaboradores = 4, presencas = presencas, encontros = encontros)

        assertEquals(listOf("2026-06-03", "2026-06-04", "2026-06-05", "2026-06-06", "2026-06-07"), pontos.map { it.dataIso })
        assertEquals("07/06", pontos.last().dataFormatada)
        // 4 na equipe, 1 "Não inscrito" fora da base: 1 presente de 3
        assertEquals(1, pontos.last().quantidadePresentes)
        assertEquals(100f / 3, pontos.last().porcentagem, 0.01f)
        assertEquals(0, pontos.first().quantidadePresentes)
        assertTrue(pontosPresencaEquipe(0, emptyList(), listOf("2026-06-01")).single().porcentagem == 0f)
    }

    @Test
    fun formatarDiaMes_dataInvalidaVoltaComoVeio() {
        assertEquals("08/06", formatarDiaMes("2026-06-08"))
        assertEquals("lixo", formatarDiaMes("lixo"))
    }

    // ---------- Contato e mensagens ----------

    @Test
    fun contatoPreferencial_proprioPrimeiroDepoisResponsavel() {
        assertEquals(
            ContatoMensagem("11911112222", doResponsavel = false),
            contatoPreferencial(Crismando(nome = "A", celular = "11911112222", celularResponsavel = "11933334444"))
        )
        assertEquals(
            ContatoMensagem("11933334444", doResponsavel = true),
            contatoPreferencial(Crismando(nome = "A", celular = " ", celularResponsavel = "11933334444"))
        )
        assertNull(contatoPreferencial(Crismando(nome = "A")))
    }

    @Test
    fun mensagemFaltas_singularPluralEResponsavel() {
        val proprio = mensagemFaltas("Ana Souza", 1, responsavel = false)
        assertTrue(proprio.startsWith("Olá, Ana!"))
        assertTrue(proprio.contains("1 falta "))

        val resp = mensagemFaltas("Ana Souza", 4, responsavel = true)
        assertTrue(resp.startsWith("Olá! Tudo bem? Aqui é da Crisma."))
        assertTrue(resp.contains("Ana está com 4 faltas"))
    }

    @Test
    fun mensagemCertidao_proprioEResponsavel() {
        assertTrue(mensagemCertidao("Bruno Lima", responsavel = false).contains("a sua certidão de batismo"))
        assertTrue(mensagemCertidao("Bruno Lima", responsavel = true).contains("certidão de batismo de Bruno."))
    }

    // ---------- Rota de Rifas com filtros ----------

    @Test
    fun rotaRifas_soIncluiOsFiltrosInformados() {
        assertEquals("rifas", Tela.Rifas.comFiltros())
        assertEquals("rifas?status=PARCIAL", Tela.Rifas.comFiltros(StatusBloco.PARCIAL))
        assertEquals("rifas?devolucao=A_DEVOLVER", Tela.Rifas.comFiltros(devolucao = FiltroDevolucao.A_DEVOLVER))
        assertEquals(
            "rifas?status=PENDENTE&devolucao=DEVOLVIDOS",
            Tela.Rifas.comFiltros(StatusBloco.PENDENTE, FiltroDevolucao.DEVOLVIDOS)
        )
    }
}
