package com.example.chama.domain.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoEvento
import com.example.chama.utils.diaMes
import com.example.chama.utils.lerData

/** Ex: "12/10" ou "06/03 a 08/03". */
fun periodoEvento(evento: Evento): String = listOfNotNull(evento.dataInicio, evento.dataFim)
    .mapNotNull { lerData(it)?.diaMes() }
    .joinToString(" a ")

/** Os que ainda não foram encerrados, do mais próximo ao mais distante. */
fun eventosAbertos(eventos: List<Evento>): List<Evento> =
    eventos.filter { !it.encerrado }.sortedBy { it.dataInicio }

/** Os encerrados, do mais recente ao mais antigo. */
fun eventosEncerrados(eventos: List<Evento>): List<Evento> =
    eventos.filter { it.encerrado }.sortedByDescending { it.dataInicio }

/** Quantos vão em cada evento (desistentes não contam). */
fun inscritosPorEvento(inscricoes: List<Inscricao>): Map<Long, Int> =
    inscricoes.filter { !it.desistiu }.groupingBy { it.eventoId }.eachCount()

/** Nome do caixa criado para o evento; se já houver um igual, acrescenta o ano para não confundir. */
fun nomeDoCaixaDoEvento(evento: Evento, nomesExistentes: List<String>): String {
    fun usado(nome: String) = nomesExistentes.any { it.trim().equals(nome, ignoreCase = true) }
    val nome = evento.nome.trim()
    if (!usado(nome)) return nome
    val comAno = "$nome ${evento.dataInicio.take(4)}"
    return generateSequence(2) { it + 1 }
        .map { "$comAno ($it)" }
        .let { sequenceOf(comAno) + it }
        .first { !usado(it) }
}

/** Como são chamadas as pessoas do evento: romeiros na romaria, retirantes no retiro. */
fun rotuloInscritos(tipo: TipoEvento): String = when (tipo) {
    TipoEvento.ROMARIA -> "Romeiros"
    TipoEvento.RETIRO -> "Retirantes"
    TipoEvento.OUTRO -> "Inscritos"
}

/** A lista de quem vai: de passageiros (com RG, por ônibus) ou de retirantes. */
fun tituloListaDeQuemVai(tipo: TipoEvento): String =
    if (tipo == TipoEvento.RETIRO) "Lista de retirantes" else "Lista de passageiros"

/** Ex: "1 inscrito", "12 romeiros". */
fun contagemInscritos(tipo: TipoEvento, quantidade: Int): String {
    val plural = rotuloInscritos(tipo).lowercase()
    return "$quantidade ${if (quantidade == 1) plural.removeSuffix("s") else plural}"
}

/** Restrições e necessidades só são acompanhadas onde há cozinha; romaria não tem. */
fun temCozinha(tipo: TipoEvento): Boolean = tipo != TipoEvento.ROMARIA

/** RG só é pedido onde há lista de passageiros; retiro não tem. */
fun pedeRg(tipo: TipoEvento): Boolean = tipo != TipoEvento.RETIRO
