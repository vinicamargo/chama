package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoParticipante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ParticipantesTest {

    private val crismando = Crismando(
        crismandoId = 1, nome = "Bruno Teste", nomeMae = "Mãe Teste", nomePai = "Pai Teste",
        relacionamentoResponsavel = "Pai", celularResponsavel = "11900000000"
    )
    private val colaborador = Colaborador(colaboradorId = 1, nome = "Álvaro Teste", restricaoAlimentar = "Lactose")
    private val externo = Externo(externoId = 1, nome = "Carla Teste", contatoEmergenciaNome = "Contato")

    private fun inscricao(id: Long, tipo: TipoParticipante, pessoaId: Long = 1) =
        Inscricao.de(5L, tipo, pessoaId).copy(inscricaoId = id)

    private val doCrismando = inscricao(1, TipoParticipante.CRISMANDO).copy(onibus = 1)
    private val doColaborador = inscricao(2, TipoParticipante.COLABORADOR).copy(onibus = 2)
    private val doExterno = inscricao(3, TipoParticipante.EXTERNO).copy(desistiu = true, onibus = 1)
    private val semPessoa = inscricao(4, TipoParticipante.CRISMANDO, pessoaId = 99)

    private val participantes = participantesDoEvento(
        listOf(doCrismando, doColaborador, doExterno, semPessoa),
        listOf(crismando), listOf(colaborador), listOf(externo)
    )

    private val evento = Evento(
        eventoId = 5, nome = "Romaria", tipo = TipoEvento.ROMARIA, dataInicio = "2026-10-12",
        quantidadeOnibus = 2, lugaresPorOnibus = 1
    )

    private fun nomes(filtro: FiltroInscritos) = filtrarParticipantes(participantes, filtro, 2).map { it.nome }

    @Test
    fun participantes_ordenamSemAcentoEIgnoramPessoaApagada() {
        assertEquals(listOf("Álvaro Teste", "Bruno Teste", "Carla Teste"), participantes.map { it.nome })
        assertEquals(listOf("Colaborador", "Crismando", "Externo"), participantes.map { it.tipoRotulo })
        assertEquals(ContatoEmergencia("Pai Teste (Pai)", "11900000000"), participantes[1].contatoEmergencia)
        assertEquals("Contato", participantes[2].contatoEmergencia.nome)
    }

    @Test
    fun contatoDoResponsavel_outroParentescoNaoUsaONomeDosPais() {
        assertEquals("Avó", contatoDoResponsavel(crismando.copy(relacionamentoResponsavel = "Avó")).nome)
        assertEquals("Mãe Teste", contatoDoResponsavel(crismando.copy(relacionamentoResponsavel = null)).nome)
    }

    @Test
    fun filtros_escondemDesistentesECombinam() {
        assertEquals(listOf("Álvaro Teste", "Bruno Teste"), nomes(FiltroInscritos()))
        assertEquals(listOf("Carla Teste"), nomes(FiltroInscritos(desistentes = true)))
        assertEquals(listOf("Álvaro Teste"), nomes(FiltroInscritos(busca = "alva")))
        assertEquals(listOf("Álvaro Teste"), nomes(FiltroInscritos(comRestricao = true)))
        assertEquals(listOf("Bruno Teste"), nomes(FiltroInscritos(onibus = 1)))
        assertEquals(emptyList<String>(), nomes(FiltroInscritos(onibus = SEM_ONIBUS)))
        // Evento que passou a ter um ônibus só: quem estava no 2 fica sem ônibus
        assertEquals(
            listOf("Álvaro Teste"),
            filtrarParticipantes(participantes, FiltroInscritos(onibus = SEM_ONIBUS), 1).map { it.nome }
        )
    }

    @Test
    fun filtroPresenca_separaPresentesEAusentesSemAfetarDesistentes() {
        val comPresenca = participantes.map {
            if (it.nome == "Bruno Teste") it.copy(inscricao = it.inscricao.copy(presente = true)) else it
        }
        fun filtrados(filtro: FiltroInscritos) = filtrarParticipantes(comPresenca, filtro, 2).map { it.nome }

        assertEquals(listOf("Bruno Teste"), filtrados(FiltroInscritos(presenca = FiltroPresencaEvento.PRESENTES)))
        assertEquals(listOf("Álvaro Teste"), filtrados(FiltroInscritos(presenca = FiltroPresencaEvento.AUSENTES)))
        assertEquals(
            listOf("Carla Teste"),
            filtrados(FiltroInscritos(desistentes = true, presenca = FiltroPresencaEvento.PRESENTES))
        )
    }

    @Test
    fun onibus_contaSoQuemVaiEMarcaOsCheios() {
        val inscricoes = listOf(doCrismando, doExterno)

        assertEquals(mapOf(1 to 1, 2 to 0), ocupacaoOnibus(inscricoes, 2))
        assertEquals(2, primeiroOnibusComVaga(evento, inscricoes))
        assertNull(primeiroOnibusComVaga(evento, listOf(doCrismando, doColaborador)))
        assertNull(primeiroOnibusComVaga(evento.copy(quantidadeOnibus = 0), inscricoes))
        assertEquals(
            listOf("Sem ônibus", "Ônibus 1 (cheio)", "Ônibus 2 (0/1)"),
            opcoesDeOnibus(evento, inscricoes).map { it.second }
        )
    }

    @Test
    fun naoInscritas_naoRepetemNemTrazemDesistentes() {
        val livres = pessoasNaoInscritas(
            listOf(doCrismando, doExterno), listOf(crismando), listOf(colaborador), listOf(externo)
        )

        assertEquals(listOf(PessoaDisponivel(TipoParticipante.COLABORADOR, 1, "Álvaro Teste")), livres)
    }

    @Test
    fun ficha_gravaNaPessoaMantendoOResto() {
        val ficha = FormularioFicha.de(participantes[1]).copy(rg = " 123 ", restricaoAlimentar = "Glúten")

        assertEquals(crismando.copy(rg = "123", restricaoAlimentar = "Glúten"), ficha.aplicar(crismando))
        assertEquals(colaborador, FormularioFicha.de(participantes[0]).aplicar(colaborador))
        assertEquals(externo, FormularioFicha.de(participantes[2]).aplicar(externo))
        assertEquals("Carla Teste", FormularioFicha(nome = " ").aplicar(externo).nome)
        assertEquals("11900000000", telefoneOuTexto("(11) 90000-0000"))
        assertEquals("ramal 2", telefoneOuTexto(" ramal 2 "))
    }

    @Test
    fun formularioInscricao_valorVazioZeroEInvalido() {
        val original = doCrismando.copy(valorCombinadoCentavos = 500L)
        val form = FormularioInscricao.de(original)

        assertEquals(original, form.aplicar(original))
        assertNull(form.copy(valorTexto = "").aplicar(original)!!.valorCombinadoCentavos)
        assertEquals(0L, form.copy(valorTexto = "0,00").aplicar(original)!!.valorCombinadoCentavos)
        assertNotNull(form.copy(valorTexto = "1,2,3").erro())
        assertNull(form.copy(valorTexto = "1,2,3").aplicar(original))
    }
}
