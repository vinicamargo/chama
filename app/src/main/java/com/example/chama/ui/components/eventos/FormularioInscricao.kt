package com.example.chama.ui.components.eventos

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.ui.components.financeiro.formatarReais
import com.example.chama.ui.components.financeiro.lerValorEmCentavos
import com.example.chama.utils.NormalizacaoUtils

private fun String.ouNulo(): String? = trim().ifBlank { null }

/** Telefone só com os dígitos quando é válido; senão fica como digitado, para não perder nada. */
fun telefoneOuTexto(texto: String): String? = NormalizacaoUtils.normalizarTelefone(texto) ?: texto.ouNulo()

/**
 * Ficha da pessoa, valendo para todos os eventos. [nome] e [celular] só são gravados no externo,
 * e o contato de emergência não é gravado no crismando (vem do responsável).
 */
data class FormularioFicha(
    val nome: String = "",
    val celular: String = "",
    val rg: String = "",
    val restricaoAlimentar: String = "",
    val necessidadesEspeciais: String = "",
    val contatoNome: String = "",
    val contatoCelular: String = ""
) {
    fun aplicar(crismando: Crismando): Crismando = crismando.copy(
        rg = rg.ouNulo(),
        restricaoAlimentar = restricaoAlimentar.ouNulo(),
        necessidadesEspeciais = necessidadesEspeciais.ouNulo()
    )

    fun aplicar(colaborador: Colaborador): Colaborador = colaborador.copy(
        rg = rg.ouNulo(),
        restricaoAlimentar = restricaoAlimentar.ouNulo(),
        necessidadesEspeciais = necessidadesEspeciais.ouNulo(),
        contatoEmergenciaNome = contatoNome.ouNulo(),
        contatoEmergenciaCelular = telefoneOuTexto(contatoCelular)
    )

    /** Também monta o externo novo, a partir de um vazio. Nome em branco mantém o que estava. */
    fun aplicar(externo: Externo): Externo = externo.copy(
        nome = NormalizacaoUtils.normalizarNome(nome).ifBlank { externo.nome },
        celular = telefoneOuTexto(celular),
        rg = rg.ouNulo(),
        restricaoAlimentar = restricaoAlimentar.ouNulo(),
        necessidadesEspeciais = necessidadesEspeciais.ouNulo(),
        contatoEmergenciaNome = contatoNome.ouNulo(),
        contatoEmergenciaCelular = telefoneOuTexto(contatoCelular)
    )

    companion object {
        fun de(participante: Participante) = FormularioFicha(
            nome = participante.nome,
            celular = participante.celular.orEmpty(),
            rg = participante.rg.orEmpty(),
            restricaoAlimentar = participante.restricaoAlimentar.orEmpty(),
            necessidadesEspeciais = participante.necessidadesEspeciais.orEmpty(),
            contatoNome = participante.contatoEmergencia.nome.orEmpty(),
            contatoCelular = participante.contatoEmergencia.celular.orEmpty()
        )
    }
}

private val ZERO = Regex("""0+([,.]0{1,2})?""")

/** O que vale só para este evento. */
data class FormularioInscricao(
    val onibus: Int? = null,
    val observacao: String = "",
    /** Vazio usa o valor do evento; zero é isento. */
    val valorTexto: String = "",
    val desistiu: Boolean = false
) {
    private val valorCentavos: Long?
        get() = if (ZERO.matches(valorTexto.trim())) 0L else lerValorEmCentavos(valorTexto)

    fun erro(): String? =
        if (valorTexto.isNotBlank() && valorCentavos == null) "Valor combinado inválido" else null

    /** Nulo se houver [erro]. */
    fun aplicar(original: Inscricao): Inscricao? {
        if (erro() != null) return null
        return original.copy(
            onibus = onibus,
            observacao = observacao.ouNulo(),
            valorCombinadoCentavos = valorCentavos,
            desistiu = desistiu
        )
    }

    companion object {
        fun de(inscricao: Inscricao) = FormularioInscricao(
            onibus = inscricao.onibus,
            observacao = inscricao.observacao.orEmpty(),
            valorTexto = inscricao.valorCombinadoCentavos?.let { formatarReais(it).removePrefix("R$ ") }.orEmpty(),
            desistiu = inscricao.desistiu
        )
    }
}
