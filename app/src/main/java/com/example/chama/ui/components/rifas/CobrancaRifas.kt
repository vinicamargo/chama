package com.example.chama.ui.components.rifas

import com.example.chama.data.entity.Rifa

/**
 * Texto da cobrança enviada por WhatsApp ao vendedor, com as rifas ainda não pagas
 * de todos os blocos dele. Ex:
 *
 * Olá, Ana! Tudo bem?
 * Passando para lembrar do acerto das rifas da Crisma:
 * • Bloco 3: nº 21, 22 e 25
 * Total pendente: 3 rifas (R$ 15,00).
 * Obrigado!
 */
fun mensagemCobranca(
    nomeVendedor: String,
    rifasPendentes: List<Rifa>,
    precoRifa: Double = PRECO_RIFA,
    responsavel: Boolean = false
): String {
    val primeiroNome = nomeVendedor.trim().substringBefore(" ")
    val saudacao = if (responsavel) {
        "Olá! Tudo bem? Aqui é da Crisma, sobre as rifas de $primeiroNome."
    } else {
        "Olá, $primeiroNome! Tudo bem?"
    }
    val porBloco = rifasPendentes.sortedBy { it.numero }.groupBy { it.bloco }.toSortedMap()
    val linhas = porBloco.map { (bloco, rifas) ->
        "• Bloco $bloco: nº ${juntarComE(rifas.map { it.numero.toString() })}"
    }
    val quantidade = rifasPendentes.size
    val total = formatarReais(quantidade * precoRifa)
    val rotuloQuantidade = if (quantidade == 1) "1 rifa" else "$quantidade rifas"

    return buildString {
        appendLine(saudacao)
        appendLine("Passando para lembrar do acerto das rifas da Crisma:")
        linhas.forEach { appendLine(it) }
        appendLine("Total pendente: $rotuloQuantidade ($total).")
        append("Obrigado!")
    }
}

/** ["1","2","3"] → "1, 2 e 3" */
internal fun juntarComE(itens: List<String>): String = when (itens.size) {
    0 -> ""
    1 -> itens[0]
    else -> itens.dropLast(1).joinToString(", ") + " e " + itens.last()
}
