package com.example.chama.domain.pessoas

import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Genero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormularioCrismandoTest {

    private val completo = Crismando(
        crismandoId = 7L,
        nome = "Ana Souza",
        dataNascimento = "2010-03-05",
        cpf = "12345678901",
        celular = "11912345678",
        fotoUrl = "/fotos/ana.jpg",
        genero = Genero.FEMININO,
        cidadeNascimento = "Mauá",
        estadoNascimento = "SP",
        paisNascimento = "Chile",
        endereco = "Rua A, 1",
        cep = "09000000",
        cidadeAtual = "Mauá",
        nomePai = "José",
        nomeMae = "Maria",
        relacionamentoResponsavel = "Mãe",
        celularResponsavel = "11987654321",
        isBatizado = true,
        batizadoNaDiocese = false,
        paroquiaBatismo = "São Geraldo",
        cidadeBatismo = "Mauá",
        certidaoBatismoEntregue = true,
        certidaoBatismoUrl = "/certidoes/ana.pdf",
        temPrimeiraComunhao = true,
        rg = "123",
        restricaoAlimentar = "Glúten",
        necessidadesEspeciais = "Óculos"
    )

    @Test
    fun abrirESalvarSemMexer_naoMudaNada() {
        assertEquals(completo, FormularioCrismando.de(completo).aplicarEm(completo))
    }

    @Test
    fun dataViraDigitosEVoltaParaIso() {
        val form = FormularioCrismando.de(completo)
        assertEquals("05032010", form.dataNascimento)
        assertEquals("2011-12-31", form.comDataNascimento("31/12/2011").aplicarEm(completo).dataNascimento)
    }

    @Test
    fun dataIncompletaOuInvalida_ficaEmBranco() {
        val form = FormularioCrismando.de(completo)
        assertNull(form.comDataNascimento("3112").aplicarEm(completo).dataNascimento)
        assertNull(form.comDataNascimento("99992010").aplicarEm(completo).dataNascimento)
        assertEquals("", FormularioCrismando.de(completo.copy(dataNascimento = "ontem")).dataNascimento)
        assertEquals("", FormularioCrismando.de(completo.copy(dataNascimento = null)).dataNascimento)
    }

    @Test
    fun camposNumericos_aceitamSoDigitosAteOLimite() {
        val form = FormularioCrismando()
            .comCpf("123.456.789-01999")
            .comCelular("(11) 91234-56789")
            .comCep("09000-0001")
            .comCelularResponsavel("(11) 98765-4321")
        assertEquals("12345678901", form.cpf)
        assertEquals("11912345678", form.celular)
        assertEquals("09000000", form.cep)
        assertEquals("11987654321", form.celularResponsavel)
    }

    @Test
    fun desmarcarBatismo_limpaOQueDependeDele() {
        val salvo = FormularioCrismando.de(completo).comBatismo(false).comBatismo(true).aplicarEm(completo)
        assertTrue(salvo.isBatizado)
        assertFalse(salvo.batizadoNaDiocese)
        assertNull(salvo.paroquiaBatismo)
        assertNull(salvo.cidadeBatismo)
        assertFalse(salvo.certidaoBatismoEntregue)
        assertNull(salvo.certidaoBatismoUrl)
        assertFalse(salvo.temPrimeiraComunhao)
    }

    @Test
    fun naoBatizado_naoHerdaADioceseDoBanco() {
        val naoBatizado = Crismando(nome = "Léo", isBatizado = false, batizadoNaDiocese = true)
        assertFalse(FormularioCrismando.de(naoBatizado).comBatismo(true).batizadoNaDiocese)
        assertFalse(FormularioCrismando.de(naoBatizado).aplicarEm(naoBatizado).batizadoNaDiocese)
    }

    @Test
    fun cadastroNovo_usaOsPadroes() {
        val salvo = FormularioCrismando.novo().copy(nome = "  Bia  ").aplicarEm(Crismando(nome = ""))
        assertEquals(
            Crismando(
                nome = "Bia",
                cidadeAtual = "São Bernardo do Campo",
                isBatizado = true,
                batizadoNaDiocese = false,
                temPrimeiraComunhao = true
            ),
            salvo
        )
    }

    @Test
    fun paisECidadeEmBranco_voltamAoPadrao() {
        val salvo = FormularioCrismando.de(completo).copy(paisNascimento = " ", cidadeAtual = "").aplicarEm(completo)
        assertEquals("Brasil", salvo.paisNascimento)
        assertEquals("Santo André", salvo.cidadeAtual)
    }

    @Test
    fun soSalvaComNome() {
        assertFalse(FormularioCrismando(nome = "  ").podeSalvar)
        assertTrue(FormularioCrismando(nome = "Ana").podeSalvar)
    }
}
