package com.example.chama.domain.pessoas

import com.example.chama.data.entity.Crismando
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DIGITOS_DATA = DateTimeFormatter.ofPattern("ddMMyyyy")

private const val PAIS_PADRAO = "Brasil"
private const val CIDADE_PADRAO = "Santo André"
private const val CIDADE_NOVO_CRISMANDO = "São Bernardo do Campo"

private fun String.ouNulo(): String? = trim().ifBlank { null }

private fun digitos(texto: String, maximo: Int): String = texto.filter { it.isDigit() }.take(maximo)

/** Campos do cadastro e da edição de crismando, como estão na tela (textos ainda não validados). */
data class FormularioCrismando(
    val nome: String = "",
    val cpf: String = "",
    /** Só os dígitos, na ordem DDMMAAAA (a máscara é da tela). */
    val dataNascimento: String = "",
    val celular: String = "",
    val cidadeNascimento: String = "",
    val estadoNascimento: String = "",
    val paisNascimento: String = PAIS_PADRAO,
    val endereco: String = "",
    val cep: String = "",
    val cidadeAtual: String = CIDADE_PADRAO,
    val nomePai: String = "",
    val nomeMae: String = "",
    val relacionamentoResponsavel: String = "",
    val celularResponsavel: String = "",
    val isBatizado: Boolean = false,
    val batizadoNaDiocese: Boolean = false,
    val paroquiaBatismo: String = "",
    val cidadeBatismo: String = "",
    val certidaoEntregue: Boolean = false,
    val certidaoBatismoUrl: String = "",
    val temPrimeiraComunhao: Boolean = false
) {
    val podeSalvar: Boolean get() = nome.isNotBlank()

    fun comCpf(texto: String) = copy(cpf = digitos(texto, 11))
    fun comDataNascimento(texto: String) = copy(dataNascimento = digitos(texto, 8))
    fun comCelular(texto: String) = copy(celular = digitos(texto, 11))
    fun comCep(texto: String) = copy(cep = digitos(texto, 8))
    fun comCelularResponsavel(texto: String) = copy(celularResponsavel = digitos(texto, 11))

    /** Desmarcar o batismo limpa tudo o que depende dele, inclusive a primeira comunhão. */
    fun comBatismo(batizado: Boolean): FormularioCrismando =
        if (batizado) {
            copy(isBatizado = true)
        } else {
            copy(
                isBatizado = false,
                batizadoNaDiocese = false,
                paroquiaBatismo = "",
                cidadeBatismo = "",
                certidaoEntregue = false,
                certidaoBatismoUrl = "",
                temPrimeiraComunhao = false
            )
        }

    /**
     * Crismando com os dados do formulário. Parte do [original] para não perder o que o formulário
     * não mostra (foto, gênero, ficha dos eventos). Data incompleta ou inválida fica em branco.
     */
    fun aplicarEm(original: Crismando): Crismando = original.copy(
        nome = nome.trim(),
        cpf = cpf.ouNulo(),
        dataNascimento = runCatching { LocalDate.parse(dataNascimento, DIGITOS_DATA).toString() }.getOrNull(),
        celular = celular.ouNulo(),
        cidadeNascimento = cidadeNascimento.ouNulo(),
        estadoNascimento = estadoNascimento.ouNulo(),
        paisNascimento = paisNascimento.ouNulo() ?: PAIS_PADRAO,
        endereco = endereco.ouNulo(),
        cep = cep.ouNulo(),
        cidadeAtual = cidadeAtual.ouNulo() ?: CIDADE_PADRAO,
        nomePai = nomePai.ouNulo(),
        nomeMae = nomeMae.ouNulo(),
        relacionamentoResponsavel = relacionamentoResponsavel.ouNulo(),
        celularResponsavel = celularResponsavel.ouNulo(),
        isBatizado = isBatizado,
        batizadoNaDiocese = isBatizado && batizadoNaDiocese,
        paroquiaBatismo = paroquiaBatismo.ouNulo().takeIf { isBatizado },
        cidadeBatismo = cidadeBatismo.ouNulo().takeIf { isBatizado },
        certidaoBatismoEntregue = isBatizado && certidaoEntregue,
        certidaoBatismoUrl = certidaoBatismoUrl.ouNulo().takeIf { isBatizado },
        temPrimeiraComunhao = isBatizado && temPrimeiraComunhao
    )

    companion object {
        /** Cadastro novo: o mais comum é já ter batismo e primeira comunhão, fora da Diocese. */
        fun novo() = FormularioCrismando(
            cidadeAtual = CIDADE_NOVO_CRISMANDO,
            isBatizado = true,
            temPrimeiraComunhao = true
        )

        fun de(crismando: Crismando) = FormularioCrismando(
            nome = crismando.nome,
            cpf = crismando.cpf.orEmpty(),
            dataNascimento = runCatching { LocalDate.parse(crismando.dataNascimento).format(DIGITOS_DATA) }.getOrDefault(""),
            celular = crismando.celular.orEmpty(),
            cidadeNascimento = crismando.cidadeNascimento.orEmpty(),
            estadoNascimento = crismando.estadoNascimento.orEmpty(),
            paisNascimento = crismando.paisNascimento ?: PAIS_PADRAO,
            endereco = crismando.endereco.orEmpty(),
            cep = crismando.cep.orEmpty(),
            cidadeAtual = crismando.cidadeAtual ?: CIDADE_PADRAO,
            nomePai = crismando.nomePai.orEmpty(),
            nomeMae = crismando.nomeMae.orEmpty(),
            relacionamentoResponsavel = crismando.relacionamentoResponsavel.orEmpty(),
            celularResponsavel = crismando.celularResponsavel.orEmpty(),
            isBatizado = crismando.isBatizado,
            // Não batizado não herda o default true do banco: a escolha da Diocese fica explícita
            batizadoNaDiocese = crismando.isBatizado && crismando.batizadoNaDiocese,
            paroquiaBatismo = crismando.paroquiaBatismo.orEmpty(),
            cidadeBatismo = crismando.cidadeBatismo.orEmpty(),
            certidaoEntregue = crismando.certidaoBatismoEntregue,
            certidaoBatismoUrl = crismando.certidaoBatismoUrl.orEmpty(),
            temPrimeiraComunhao = crismando.temPrimeiraComunhao
        )
    }
}
