package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoParticipante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FormularioEventoTest {

    private val hoje = LocalDate.of(2026, 3, 10)
    private val valido = FormularioEvento(nome = "Retiro", dataInicio = hoje)

    @Test
    fun erro_exigeNomeEDatasEmOrdem() {
        assertNull(valido.erro())
        assertNotNull(valido.copy(nome = " ").erro())
        assertNotNull(valido.copy(dataFim = hoje.minusDays(1)).erro())
        assertNull(valido.copy(dataFim = hoje).erro())
    }

    @Test
    fun erro_valorEOnibus() {
        assertNotNull(valido.copy(valorTexto = "0").erro())
        assertNotNull(valido.copy(valorTexto = "1,2,3").erro())
        // Retiro não tem ônibus: a validação vale para os outros tipos
        val comOnibus = valido.copy(tipo = TipoEvento.OUTRO)
        assertNotNull(comOnibus.copy(onibusTexto = "2").erro())
        assertNotNull(comOnibus.copy(onibusTexto = "99", lugaresTexto = "48").erro())
        assertNull(comOnibus.copy(onibusTexto = "2", lugaresTexto = "48").erro())
        assertNull(comOnibus.copy(onibusTexto = "0").erro())
        assertNull(valido.copy(valorTexto = "0").paraEvento(null))
    }

    @Test
    fun paraEvento_limpaOsTextos() {
        val evento = valido.copy(nome = " Retiro ", local = "  ", valorTexto = "150", dataFim = hoje, lugaresTexto = "48")
            .paraEvento(null)

        assertEquals(Evento(nome = "Retiro", tipo = TipoEvento.RETIRO, dataInicio = "2026-03-10", valorCentavos = 15000L), evento)
    }

    @Test
    fun paraEvento_edicaoMantemOQueOFormularioNaoMostra() {
        val original = Evento(
            eventoId = 4L, nome = "Romaria", tipo = TipoEvento.ROMARIA, dataInicio = "2026-10-12",
            valorCentavos = 8000L, caixaId = 9L, quantidadeOnibus = 2, lugaresPorOnibus = 48, encerrado = true
        )

        assertEquals(original, FormularioEvento.de(original, hoje).paraEvento(original))
    }

    @Test
    fun comTipo_sugereOnibusSoNaRomaria() {
        val romaria = valido.comTipo(TipoEvento.ROMARIA)
        assertEquals("2" to "48", romaria.onibusTexto to romaria.lugaresTexto)
        assertEquals("", romaria.comTipo(TipoEvento.OUTRO).onibusTexto)
        val digitado = valido.copy(onibusTexto = "1", lugaresTexto = "40")
        assertEquals("1", digitado.comTipo(TipoEvento.ROMARIA).comTipo(TipoEvento.RETIRO).onibusTexto)
    }

    @Test
    fun listas_separamEncerradosEContamSoQuemVai() {
        val a = Evento(eventoId = 1, nome = "A", tipo = TipoEvento.OUTRO, dataInicio = "2026-05-01")
        val b = Evento(eventoId = 2, nome = "B", tipo = TipoEvento.OUTRO, dataInicio = "2026-04-01", dataFim = "2026-04-03")
        val c = a.copy(eventoId = 3, encerrado = true)
        assertEquals(listOf(b, a), eventosAbertos(listOf(a, b, c)))
        assertEquals(listOf(c), eventosEncerrados(listOf(a, b, c)))
        assertEquals("01/04 a 03/04", periodoEvento(b))

        val vai = Inscricao.de(1L, TipoParticipante.CRISMANDO, 1L)
        val desistiu = Inscricao.de(1L, TipoParticipante.CRISMANDO, 2L).copy(desistiu = true)
        assertEquals(mapOf(1L to 1), inscritosPorEvento(listOf(vai, desistiu)))
    }

    @Test
    fun nomeDoCaixa_naoRepeteUmExistente() {
        val evento = Evento(nome = " Aparecida ", tipo = TipoEvento.ROMARIA, dataInicio = "2026-10-12")
        assertEquals("Aparecida", nomeDoCaixaDoEvento(evento, emptyList()))
        assertEquals("Aparecida 2026", nomeDoCaixaDoEvento(evento, listOf("aparecida")))
        assertEquals("Aparecida 2026 (2)", nomeDoCaixaDoEvento(evento, listOf("Aparecida", "Aparecida 2026")))
    }

    @Test
    fun romaria_temRomeirosENaoTemCozinha() {
        assertEquals("Romeiros", rotuloInscritos(TipoEvento.ROMARIA))
        assertEquals("1 romeiro", contagemInscritos(TipoEvento.ROMARIA, 1))
        assertEquals("12 romeiros", contagemInscritos(TipoEvento.ROMARIA, 12))
        assertEquals(false, temCozinha(TipoEvento.ROMARIA))

        assertEquals("Retirantes", rotuloInscritos(TipoEvento.RETIRO))
        assertEquals("1 retirante", contagemInscritos(TipoEvento.RETIRO, 1))
        assertEquals("Lista de retirantes", tituloListaDeQuemVai(TipoEvento.RETIRO))
        assertEquals("Lista de passageiros", tituloListaDeQuemVai(TipoEvento.ROMARIA))
        assertEquals("Inscritos", rotuloInscritos(TipoEvento.OUTRO))
        assertEquals("1 inscrito", contagemInscritos(TipoEvento.OUTRO, 1))
        assertEquals("0 inscritos", contagemInscritos(TipoEvento.OUTRO, 0))
        listOf(TipoEvento.RETIRO, TipoEvento.OUTRO).forEach { assertEquals(true, temCozinha(it)) }
    }

    @Test
    fun retiro_naoTemOnibus() {
        val form = FormularioEvento(
            nome = "Retiro", tipo = TipoEvento.RETIRO, dataInicio = LocalDate.of(2026, 5, 24),
            onibusTexto = "abc", lugaresTexto = "48"
        )

        assertEquals(false, form.temOnibus)
        // O que ficou digitado nos campos escondidos não vale nem impede de salvar
        assertEquals(null, form.erro())
        val evento = form.paraEvento(null)!!
        assertEquals(0, evento.quantidadeOnibus)
        assertEquals(null, evento.lugaresPorOnibus)
        assertEquals(true, form.comTipo(TipoEvento.OUTRO).temOnibus)
    }

    @Test
    fun pedeRg_soOndeHaListaDePassageiros() {
        assertEquals(false, pedeRg(TipoEvento.RETIRO))
        assertEquals(true, pedeRg(TipoEvento.ROMARIA))
        assertEquals(true, pedeRg(TipoEvento.OUTRO))
    }
}
