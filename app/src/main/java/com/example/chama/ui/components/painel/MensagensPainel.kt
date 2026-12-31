package com.example.chama.ui.components.painel

import com.example.chama.data.entity.Crismando
import com.example.chama.utils.ContatoUtils

/** Para quem mandar a mensagem: o celular do crismando ou, sem ele, o do responsável. */
data class ContatoMensagem(val telefone: String, val doResponsavel: Boolean)

/** Mesma preferência da cobrança de rifas: o próprio celular primeiro. */
fun contatoPreferencial(crismando: Crismando): ContatoMensagem? {
    val proprio = crismando.celular?.takeIf { ContatoUtils.digitos(it).isNotEmpty() }
    if (proprio != null) return ContatoMensagem(proprio, doResponsavel = false)
    val responsavel = crismando.celularResponsavel?.takeIf { ContatoUtils.digitos(it).isNotEmpty() }
    return responsavel?.let { ContatoMensagem(it, doResponsavel = true) }
}

private fun primeiroNome(nome: String) = nome.trim().substringBefore(" ")

private fun rotuloFaltas(faltas: Int) = if (faltas == 1) "1 falta" else "$faltas faltas"

/** Mensagem de acompanhamento para quem está faltando aos encontros. */
fun mensagemFaltas(nome: String, faltas: Int, responsavel: Boolean): String {
    val primeiro = primeiroNome(nome)
    return if (responsavel) {
        "Olá! Tudo bem? Aqui é da Crisma. Queríamos avisar que $primeiro está com " +
            "${rotuloFaltas(faltas)} nos encontros até agora. Contamos com vocês para a " +
            "participação nos próximos encontros. Obrigado!"
    } else {
        "Olá, $primeiro! Tudo bem? Aqui é da Crisma. Sentimos sua falta: você está com " +
            "${rotuloFaltas(faltas)} nos encontros até agora. Te esperamos no próximo encontro!"
    }
}

/** Lembrete de entrega da certidão de batismo. */
fun mensagemCertidao(nome: String, responsavel: Boolean): String {
    val primeiro = primeiroNome(nome)
    return if (responsavel) {
        "Olá! Tudo bem? Aqui é da Crisma. Ainda falta entregar a certidão de batismo de " +
            "$primeiro. Podem enviar no próximo encontro? Obrigado!"
    } else {
        "Olá, $primeiro! Tudo bem? Aqui é da Crisma. Ainda falta entregar a sua certidão de " +
            "batismo. Pode trazer no próximo encontro? Obrigado!"
    }
}
