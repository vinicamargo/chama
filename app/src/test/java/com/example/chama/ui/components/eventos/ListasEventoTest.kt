package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoParticipante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListasEventoTest {

    private val evento = Evento(
        eventoId = 1L, nome = "Romaria", tipo = TipoEvento.ROMARIA, dataInicio = "2026-10-12",
        quantidadeOnibus = 2
    )

    private fun participante(
        id: Long,
        nome: String,
        onibus: Int? = null,
        desistiu: Boolean = false,
        rg: String? = null,
        restricao: String? = null,
        necessidade: String? = null,
        contato: ContatoEmergencia = ContatoEmergencia()
    ) = Participante(
        Inscricao(
            inscricaoId = id, eventoId = 1L, tipo = TipoParticipante.EXTERNO, externoId = id,
            onibus = onibus, desistiu = desistiu
        ),
        nome, "Externo", rg = rg, restricaoAlimentar = restricao, necessidadesEspeciais = necessidade,
        contatoEmergencia = contato
    )

    private val participantes = listOf(
        participante(1, "Ana", onibus = 2, rg = "111", contato = ContatoEmergencia("Mãe Teste", "11912345678")),
        participante(2, "Bia", onibus = 1, restricao = "Sem lactose", necessidade = "Cadeira de rodas"),
        participante(3, "Caio"),
        participante(4, "Duda", onibus = 1, desistiu = true, restricao = "Glúten"),
        participante(5, "Enzo", onibus = 1, necessidade = "Asma")
    )

    @Test
    fun passageiros_agrupaPorOnibusENumeraCadaUm() {
        val esperado = """
            Lista de passageiros
            Romaria · 12/10
            Total: 4 pessoas

            Ônibus 1 (2 pessoas)
            1. Bia · RG não informado · contato de emergência não informado
            2. Enzo · RG não informado · contato de emergência não informado

            Ônibus 2 (1 pessoa)
            1. Ana · RG 111 · emergência: Mãe Teste, (11) 91234-5678

            Sem ônibus (1 pessoa)
            1. Caio · RG não informado · contato de emergência não informado
        """.trimIndent()

        assertEquals(esperado, listaPassageiros(evento, participantes))
    }

    @Test
    fun passageiros_eventoSemOnibusSaiNumaListaSo() {
        val texto = listaPassageiros(evento.copy(quantidadeOnibus = 0), participantes.take(2))

        assertEquals(
            listOf("1. Ana", "2. Bia"),
            texto.substringAfter("\n\n").lines().map { it.substringBefore(" ·") }
        )
    }

    @Test
    fun cozinha_soQuemVaiEPrecisaDeCuidado() {
        val esperado = """
            Lista da cozinha
            Romaria · 12/10
            Total: 4 pessoas
            Com restrição ou necessidade: 2 pessoas

            - Bia: Sem lactose · Cadeira de rodas
            - Enzo: Asma
        """.trimIndent()

        assertEquals(esperado, listaCozinha(evento, participantes))
    }

    @Test
    fun pagamentos_situacaoDeCadaUmETotais() {
        val situacoes = mapOf(
            1L to SituacaoPagamento(5000, 5000),
            2L to SituacaoPagamento(5000, 2000),
            4L to SituacaoPagamento(5000, 1000)
        )
        val resumo = ResumoFinanceiroEvento(10000, 8000, 3000, 1)

        val esperado = """
            Lista de pagamentos
            Romaria · 12/10

            1. Ana · Quitado
            2. Bia · Falta R$ 30,00

            Esperado: R$ 100,00
            Arrecadado: R$ 80,00
            Faltando: R$ 30,00 (1 pessoa)
        """.trimIndent()
        val quemVai = listOf(participantes[0], participantes[1], participantes[3])

        assertEquals(esperado, listaPagamentos(evento, quemVai, situacoes, resumo))
    }

    @Test
    fun passageirosPorOnibus_separaCadaOnibusSemDesistentesNemGruposVazios() {
        fun nomes(evento: Evento, lista: List<Participante>) =
            passageirosPorOnibus(evento, lista).map { (titulo, grupo) -> titulo to grupo.map { it.nome } }

        assertEquals(
            listOf("Ônibus 1" to listOf("Bia", "Enzo"), "Ônibus 2" to listOf("Ana"), "Sem ônibus" to listOf("Caio")),
            nomes(evento, participantes)
        )
        assertEquals(listOf("Ônibus 2" to listOf("Ana")), nomes(evento, participantes.take(1)))
        assertEquals(listOf(null to listOf("Ana")), nomes(evento.copy(quantidadeOnibus = 0), participantes.take(1)))
    }

    @Test
    fun tabelasDePassageiros_todoOnibusSaiComUmaLinhaPorLugar() {
        val comLugares = evento.copy(lugaresPorOnibus = 48)

        val tabelas = tabelasDePassageiros(comLugares, participantes.take(1))

        // Ônibus 1 vazio também sai; "Sem ônibus" vazio não
        assertEquals(listOf("Ônibus 1", "Ônibus 2"), tabelas.map { it.titulo })
        assertEquals(listOf(48, 48), tabelas.map { it.linhas })
        assertEquals(listOf(0, 1), tabelas.map { it.passageiros.size })

        val semLugares = tabelasDePassageiros(evento.copy(lugaresPorOnibus = null), participantes)
        assertEquals(semLugares.map { it.passageiros.size }, semLugares.map { it.linhas })
        assertEquals("Sem ônibus", semLugares.last().titulo)

        val semOnibus = tabelasDePassageiros(evento.copy(quantidadeOnibus = 0), participantes.take(1)).single()
        assertEquals(TabelaPassageiros(null, semOnibus.passageiros, 1), semOnibus)
    }

    @Test
    fun listaDeRetirantes_semRg() {
        val retiro = evento.copy(tipo = TipoEvento.RETIRO, quantidadeOnibus = 0)

        val texto = listaPassageiros(retiro, participantes.take(1))

        assertTrue(texto.startsWith("Lista de retirantes"))
        assertFalse(texto.contains("RG"))
    }
}
