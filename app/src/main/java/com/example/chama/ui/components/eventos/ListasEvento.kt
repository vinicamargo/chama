package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.utils.ContatoUtils

// Textos para compartilhar. Todas as listas trazem só quem vai (desistentes ficam de fora),
// na ordem em que os participantes chegam.

private fun vao(participantes: List<Participante>) = participantes.filter { !it.inscricao.desistiu }

private fun cabecalho(titulo: String, evento: Evento): String =
    "$titulo\n" + listOf(evento.nome, periodoEvento(evento)).filter { it.isNotBlank() }.joinToString(" · ")

private fun contagem(quantidade: Int): String = if (quantidade == 1) "1 pessoa" else "$quantidade pessoas"

/** Restrição e necessidade juntas, ex: "sem lactose · cadeira de rodas". */
fun cuidados(participante: Participante): String =
    listOfNotNull(participante.restricaoAlimentar, participante.necessidadesEspeciais)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" · ")

/** Quem vai e precisa de algum cuidado. */
fun participantesComCuidados(participantes: List<Participante>): List<Participante> =
    vao(participantes).filter { it.temRestricao }

private fun linhaPassageiro(numero: Int, participante: Participante, comRg: Boolean): String {
    val rg = if (!comRg) null else participante.rg?.trim()?.ifEmpty { null }?.let { "RG $it" } ?: "RG não informado"
    val contato = listOfNotNull(
        participante.contatoEmergencia.nome?.trim()?.ifEmpty { null },
        ContatoUtils.formatar(participante.contatoEmergencia.celular)
    ).joinToString(", ")
    val emergencia = if (contato.isEmpty()) "contato de emergência não informado" else "emergência: $contato"
    return listOfNotNull("$numero. ${participante.nome}", rg, emergencia).joinToString(" · ")
}

/**
 * Quem vai, por ônibus e com quem ainda não tem um no fim; grupos vazios ficam de fora.
 * Evento sem ônibus sai num grupo só, sem título.
 */
fun passageirosPorOnibus(evento: Evento, participantes: List<Participante>): List<Pair<String?, List<Participante>>> {
    val passageiros = vao(participantes)
    val grupos: List<Pair<String?, List<Participante>>> = if (evento.quantidadeOnibus == 0) {
        listOf(null to passageiros)
    } else {
        val porOnibus = passageiros.groupBy { onibusDe(it.inscricao, evento.quantidadeOnibus) }
        ((1..evento.quantidadeOnibus).toList<Int?>() + null).map { numero ->
            (numero?.let { "Ônibus $it" } ?: "Sem ônibus") to porOnibus[numero].orEmpty()
        }
    }
    return grupos.filter { it.second.isNotEmpty() }
}

/** Uma tabela do PDF de passageiros: quem vai nela e quantas linhas ela tem (as que sobram vão em branco). */
data class TabelaPassageiros(val titulo: String?, val passageiros: List<Participante>, val linhas: Int)

/**
 * Tabelas para imprimir: cada ônibus sai sempre, com uma linha por lugar mesmo que não esteja cheio,
 * para poder completar à mão. "Sem ônibus" só sai se tiver alguém; evento sem ônibus sai numa tabela só.
 */
fun tabelasDePassageiros(evento: Evento, participantes: List<Participante>): List<TabelaPassageiros> {
    val grupos = passageirosPorOnibus(evento, participantes).toMap()
    if (evento.quantidadeOnibus == 0) {
        val todos = grupos[null].orEmpty()
        return listOf(TabelaPassageiros(null, todos, todos.size))
    }
    val onibus = (1..evento.quantidadeOnibus).map { numero ->
        val titulo = "Ônibus $numero"
        val lista = grupos[titulo].orEmpty()
        TabelaPassageiros(titulo, lista, maxOf(evento.lugaresPorOnibus ?: 0, lista.size))
    }
    val semOnibus = grupos["Sem ônibus"]?.let { TabelaPassageiros("Sem ônibus", it, it.size) }
    return onibus + listOfNotNull(semOnibus)
}

/**
 * Por ônibus, numerada a partir de 1 em cada um. Evento sem ônibus sai numa lista só.
 * No retiro é a lista de retirantes, sem RG.
 */
fun listaPassageiros(evento: Evento, participantes: List<Participante>): String {
    val passageiros = vao(participantes)
    val comRg = pedeRg(evento.tipo)
    val blocos = passageirosPorOnibus(evento, participantes).map { (titulo, lista) ->
        val linhas = lista.mapIndexed { indice, participante -> linhaPassageiro(indice + 1, participante, comRg) }
        (listOfNotNull(titulo?.let { "$it (${contagem(lista.size)})" }) + linhas).joinToString("\n")
    }
    return (listOf(cabecalho(tituloListaDeQuemVai(evento.tipo), evento) + "\nTotal: ${contagem(passageiros.size)}") + blocos)
        .joinToString("\n\n")
}

fun listaCozinha(evento: Evento, participantes: List<Participante>): String {
    val comCuidados = participantesComCuidados(participantes)
    val topo = cabecalho("Lista da cozinha", evento) +
        "\nTotal: ${contagem(vao(participantes).size)}" +
        "\nCom restrição ou necessidade: ${contagem(comCuidados.size)}"
    if (comCuidados.isEmpty()) return topo
    return topo + "\n\n" + comCuidados.joinToString("\n") { "- ${it.nome}: ${cuidados(it)}" }
}

/** [situacoes] pela inscricaoId. */
fun listaPagamentos(
    evento: Evento,
    participantes: List<Participante>,
    situacoes: Map<Long, SituacaoPagamento>,
    resumo: ResumoFinanceiroEvento
): String {
    val linhas = vao(participantes).mapIndexed { indice, participante ->
        val situacao = situacoes[participante.inscricao.inscricaoId]?.rotulo
        "${indice + 1}. " + listOfNotNull(participante.nome, situacao).joinToString(" · ")
    }
    val totais = listOf(
        "Esperado: ${formatarReais(resumo.esperadoCentavos)}",
        "Arrecadado: ${formatarReais(resumo.arrecadadoCentavos)}",
        "Faltando: ${formatarReais(resumo.faltandoCentavos)} (${contagem(resumo.pendentes)})"
    )
    return listOf(cabecalho("Lista de pagamentos", evento), linhas.joinToString("\n"), totais.joinToString("\n"))
        .filter { it.isNotEmpty() }
        .joinToString("\n\n")
}
