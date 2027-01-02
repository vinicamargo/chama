package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.utils.removerAcentos

val TipoParticipante.rotulo: String
    get() = when (this) {
        TipoParticipante.CRISMANDO -> "Crismando"
        TipoParticipante.COLABORADOR -> "Colaborador"
        TipoParticipante.EXTERNO -> "Externo"
    }

data class ContatoEmergencia(val nome: String? = null, val celular: String? = null)

/** Uma inscrição com os dados da pessoa, venha ela de onde vier. */
data class Participante(
    val inscricao: Inscricao,
    val nome: String,
    val tipoRotulo: String,
    val celular: String? = null,
    val rg: String? = null,
    val restricaoAlimentar: String? = null,
    val necessidadesEspeciais: String? = null,
    val contatoEmergencia: ContatoEmergencia = ContatoEmergencia()
) {
    val temRestricao: Boolean
        get() = !restricaoAlimentar.isNullOrBlank() || !necessidadesEspeciais.isNullOrBlank()
}

/** Para buscar e ordenar sem diferenciar acentos nem maiúsculas. */
fun chaveBusca(texto: String): String = texto.trim().removerAcentos().lowercase()

/** O responsável do crismando: o pai ou a mãe indicado no parentesco, ou quem houver. */
fun contatoDoResponsavel(crismando: Crismando): ContatoEmergencia {
    val pai = crismando.nomePai?.ifBlank { null }
    val mae = crismando.nomeMae?.ifBlank { null }
    val parentesco = crismando.relacionamentoResponsavel?.trim()?.ifBlank { null }
    val nome = when (parentesco?.lowercase()) {
        "pai" -> pai
        "mãe", "mae" -> mae
        // Outro parentesco (avó, tio…): o nome dos pais não é o do responsável
        null -> mae ?: pai
        else -> null
    }
    val descricao = when {
        nome != null && parentesco != null -> "$nome ($parentesco)"
        nome != null -> nome
        else -> parentesco
    }
    return ContatoEmergencia(descricao, crismando.celularResponsavel?.ifBlank { null })
}

/** As inscrições de um evento com os dados das pessoas, em ordem de nome. Pessoa apagada fica de fora. */
fun participantesDoEvento(
    inscricoes: List<Inscricao>,
    crismandos: List<Crismando>,
    colaboradores: List<Colaborador>,
    externos: List<Externo>
): List<Participante> {
    val crismandoPorId = crismandos.associateBy { it.crismandoId }
    val colaboradorPorId = colaboradores.associateBy { it.colaboradorId }
    val externoPorId = externos.associateBy { it.externoId }

    return inscricoes.mapNotNull { inscricao ->
        val rotulo = inscricao.tipo.rotulo
        when (inscricao.tipo) {
            TipoParticipante.CRISMANDO -> crismandoPorId[inscricao.crismandoId]?.let {
                Participante(
                    inscricao, it.nome, rotulo, it.celular, it.rg, it.restricaoAlimentar,
                    it.necessidadesEspeciais, contatoDoResponsavel(it)
                )
            }
            TipoParticipante.COLABORADOR -> colaboradorPorId[inscricao.colaboradorId]?.let {
                Participante(
                    inscricao, it.nome, rotulo, it.celular, it.rg, it.restricaoAlimentar, it.necessidadesEspeciais,
                    ContatoEmergencia(it.contatoEmergenciaNome, it.contatoEmergenciaCelular)
                )
            }
            TipoParticipante.EXTERNO -> externoPorId[inscricao.externoId]?.let {
                Participante(
                    inscricao, it.nome, rotulo, it.celular, it.rg, it.restricaoAlimentar, it.necessidadesEspeciais,
                    ContatoEmergencia(it.contatoEmergenciaNome, it.contatoEmergenciaCelular)
                )
            }
        }
    }.sortedBy { chaveBusca(it.nome) }
}

/** Valor do filtro de ônibus para quem ainda não tem um. */
const val SEM_ONIBUS = 0

/** Ônibus da inscrição; nulo se não tem, ou se o evento passou a ter menos ônibus. */
fun onibusDe(inscricao: Inscricao, quantidadeOnibus: Int): Int? =
    inscricao.onibus?.takeIf { it in 1..quantidadeOnibus }

enum class FiltroPresencaEvento { TODOS, PRESENTES, AUSENTES }

data class FiltroInscritos(
    val busca: String = "",
    val comRestricao: Boolean = false,
    /** Nulo mostra todos; [SEM_ONIBUS] só quem não tem. */
    val onibus: Int? = null,
    /** Mostra os desistentes no lugar de quem vai. */
    val desistentes: Boolean = false,
    val pagamentoPendente: Boolean = false,
    /** Não se aplica aos desistentes, que não têm presença. */
    val presenca: FiltroPresencaEvento = FiltroPresencaEvento.TODOS
)

fun filtrarParticipantes(
    participantes: List<Participante>,
    filtro: FiltroInscritos,
    quantidadeOnibus: Int,
    /** Inscrições que ainda devem; nulo quando o evento não cobra, e o filtro não se aplica. */
    pendentes: Set<Long>? = null
): List<Participante> {
    val busca = chaveBusca(filtro.busca)
    return participantes.filter {
        it.inscricao.desistiu == filtro.desistentes &&
            (busca.isEmpty() || busca in chaveBusca(it.nome)) &&
            (!filtro.comRestricao || it.temRestricao) &&
            (!filtro.pagamentoPendente || pendentes == null || it.inscricao.inscricaoId in pendentes) &&
            (filtro.onibus == null || quantidadeOnibus == 0 ||
                (onibusDe(it.inscricao, quantidadeOnibus) ?: SEM_ONIBUS) == filtro.onibus) &&
            (filtro.desistentes || when (filtro.presenca) {
                FiltroPresencaEvento.TODOS -> true
                FiltroPresencaEvento.PRESENTES -> it.inscricao.presente
                FiltroPresencaEvento.AUSENTES -> !it.inscricao.presente
            })
    }
}

/** Lugares ocupados em cada ônibus, de 1 até [quantidadeOnibus] (desistentes não contam). */
fun ocupacaoOnibus(inscricoes: List<Inscricao>, quantidadeOnibus: Int): Map<Int, Int> {
    val ocupados = inscricoes.filter { !it.desistiu }.groupingBy { it.onibus }.eachCount()
    return (1..quantidadeOnibus).associateWith { ocupados[it] ?: 0 }
}

fun primeiroOnibusComVaga(evento: Evento, inscricoes: List<Inscricao>): Int? {
    val lugares = evento.lugaresPorOnibus ?: return null
    return ocupacaoOnibus(inscricoes, evento.quantidadeOnibus).entries.firstOrNull { it.value < lugares }?.key
}

/** "Sem ônibus" (nulo) e cada ônibus, marcando os cheios, que continuam podendo ser escolhidos. */
fun opcoesDeOnibus(evento: Evento, inscricoes: List<Inscricao>): List<Pair<Int?, String>> {
    val lugares = evento.lugaresPorOnibus
    val onibus = ocupacaoOnibus(inscricoes, evento.quantidadeOnibus).map { (numero, ocupados) ->
        val cheio = lugares != null && ocupados >= lugares
        val texto = when {
            lugares == null -> "Ônibus $numero"
            cheio -> "Ônibus $numero (cheio)"
            else -> "Ônibus $numero ($ocupados/$lugares)"
        }
        (numero as Int?) to texto
    }
    return listOf<Pair<Int?, String>>(null to "Sem ônibus") + onibus
}

/** Alguém que ainda pode ser inscrito. */
data class PessoaDisponivel(val tipo: TipoParticipante, val pessoaId: Long, val nome: String)

/**
 * Quem ainda não está no evento, em ordem de nome. Desistente continua inscrito: volta pelo detalhe
 * da inscrição, não por aqui.
 */
fun pessoasNaoInscritas(
    inscricoes: List<Inscricao>,
    crismandos: List<Crismando>,
    colaboradores: List<Colaborador>,
    externos: List<Externo>
): List<PessoaDisponivel> {
    val inscritos = inscricoes.map { it.tipo to it.pessoaId }.toSet()
    val pessoas = crismandos.map { PessoaDisponivel(TipoParticipante.CRISMANDO, it.crismandoId, it.nome) } +
        colaboradores.map { PessoaDisponivel(TipoParticipante.COLABORADOR, it.colaboradorId, it.nome) } +
        externos.map { PessoaDisponivel(TipoParticipante.EXTERNO, it.externoId, it.nome) }
    return pessoas
        .filter { (it.tipo to it.pessoaId) !in inscritos }
        .sortedBy { chaveBusca(it.nome) }
}
