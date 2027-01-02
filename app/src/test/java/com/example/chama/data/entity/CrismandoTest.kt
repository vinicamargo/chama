package com.example.chama.data.entity

import org.junit.Assert
import org.junit.Test
import com.example.chama.utils.DateProvider

class CrismandoTest {

    @Test
    fun idade_deveCobrirTodosOsRamosDeDataNascimento() {
        val dataDezAnosAtras = DateProvider.dataDeHoje.minusYears(10).toString()
        val crismandoComIdade = Crismando(nome = "Lucas", dataNascimento = dataDezAnosAtras)
        Assert.assertEquals(10, crismandoComIdade.idade)

        val crismandoDataNula = Crismando(nome = "Ana", dataNascimento = null)
        Assert.assertNull(crismandoDataNula.idade)

        val crismandoDataVazia = Crismando(nome = "Pedro", dataNascimento = "   ")
        Assert.assertNull(crismandoDataVazia.idade)

        val crismandoDataInvalida = Crismando(nome = "Carla", dataNascimento = "31/02/2010")
        Assert.assertNull(crismandoDataInvalida.idade)
    }

    @Test
    fun batismoPendenteDocumentacao_deveCobrirTodasAsCombinacoesLogicas() {
        val naoBatizado = Crismando(nome = "João", isBatizado = false)
        Assert.assertFalse(naoBatizado.batismoPendenteDocumentacao)

        val semParoquia = Crismando(
            nome = "Maria",
            isBatizado = true,
            batizadoNaDiocese = true,
            paroquiaBatismo = ""
        )
        Assert.assertTrue(semParoquia.batismoPendenteDocumentacao)

        val foraDioceseSemCertidao = Crismando(
            nome = "Marcos",
            isBatizado = true,
            batizadoNaDiocese = false,
            certidaoBatismoEntregue = false,
            certidaoBatismoUrl = null
        )
        Assert.assertTrue(foraDioceseSemCertidao.batismoPendenteDocumentacao)

        val regular = Crismando(
            nome = "Bia",
            isBatizado = true,
            batizadoNaDiocese = true,
            paroquiaBatismo = "Paróquia Central"
        )
        Assert.assertFalse(regular.batismoPendenteDocumentacao)
    }

    @Test
    fun certidaoBatismo_batizadoNaDioceseFicaDispensadoENaoBatizadoNuncaRegular() {
        // Não batizado: o default batizadoNaDiocese = true não pode dispensar nada
        val naoBatizado = Crismando(nome = "A", isBatizado = false, certidaoBatismoEntregue = true)
        Assert.assertFalse(naoBatizado.certidaoBatismoDispensada)
        Assert.assertFalse(naoBatizado.certidaoBatismoRegular)
        Assert.assertFalse(naoBatizado.certidaoBatismoPendente)

        // Batizado na diocese sem certidão: dispensado, regular e sem pendência
        val naDiocese = Crismando(nome = "B", isBatizado = true, batizadoNaDiocese = true)
        Assert.assertTrue(naDiocese.certidaoBatismoDispensada)
        Assert.assertTrue(naDiocese.certidaoBatismoRegular)
        Assert.assertFalse(naDiocese.certidaoBatismoPendente)

        // Fora da diocese: pendente até entregar
        val foraSemCertidao = Crismando(nome = "C", isBatizado = true, batizadoNaDiocese = false)
        Assert.assertFalse(foraSemCertidao.certidaoBatismoDispensada)
        Assert.assertFalse(foraSemCertidao.certidaoBatismoRegular)
        Assert.assertTrue(foraSemCertidao.certidaoBatismoPendente)

        val foraComCertidao = foraSemCertidao.copy(certidaoBatismoEntregue = true)
        Assert.assertTrue(foraComCertidao.certidaoBatismoRegular)
        Assert.assertFalse(foraComCertidao.certidaoBatismoPendente)
    }

    @Test
    fun batismoPendenteDocumentacao_todosOsRamos() {
        // Não batizado: nunca pendente
        Assert.assertFalse(Crismando(nome = "A", isBatizado = false).batismoPendenteDocumentacao)

        // Batizado na diocese: pendente só sem paróquia
        Assert.assertTrue(
            Crismando(nome = "B", isBatizado = true, batizadoNaDiocese = true, paroquiaBatismo = " ")
                .batismoPendenteDocumentacao
        )
        Assert.assertTrue(
            Crismando(nome = "C", isBatizado = true, batizadoNaDiocese = true, paroquiaBatismo = null)
                .batismoPendenteDocumentacao
        )

        // Fora da diocese: pendente sem certidão entregue e sem arquivo da certidão
        Assert.assertTrue(
            Crismando(
                nome = "D", isBatizado = true, batizadoNaDiocese = false,
                certidaoBatismoEntregue = false, certidaoBatismoUrl = null
            ).batismoPendenteDocumentacao
        )
        Assert.assertTrue(
            Crismando(
                nome = "E", isBatizado = true, batizadoNaDiocese = false,
                certidaoBatismoEntregue = false, certidaoBatismoUrl = ""
            ).batismoPendenteDocumentacao
        )
        Assert.assertFalse(
            Crismando(
                nome = "F", isBatizado = true, batizadoNaDiocese = false,
                certidaoBatismoEntregue = true, certidaoBatismoUrl = null
            ).batismoPendenteDocumentacao
        )
        Assert.assertFalse(
            Crismando(
                nome = "G", isBatizado = true, batizadoNaDiocese = false,
                certidaoBatismoEntregue = false, certidaoBatismoUrl = "file://certidao.pdf"
            ).batismoPendenteDocumentacao
        )
    }
}
