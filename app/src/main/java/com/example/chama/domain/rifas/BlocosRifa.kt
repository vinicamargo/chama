package com.example.chama.domain.rifas

import com.example.chama.data.entity.Rifa
import com.example.chama.utils.removerAcentos

enum class StatusBloco { LIVRE, PENDENTE, PARCIAL, PAGO }

/**
 * Filtro de devolução física, separado do filtro de pagamento ([StatusBloco]) e combinado com ele:
 * um bloco pode ser "Pago" e estar "A devolver" ao mesmo tempo.
 */
enum class FiltroDevolucao(val rotulo: String) {
    A_DEVOLVER("A devolver"),
    DEVOLVIDOS("Devolvidos")
}

fun statusDoBloco(rifas: List<Rifa>): StatusBloco {
    val pagas = rifas.count { it.estaPaga }
    return when {
        rifas.isNotEmpty() && pagas == rifas.size -> StatusBloco.PAGO
        pagas > 0 -> StatusBloco.PARCIAL
        rifas.any { it.vendedorId != null } -> StatusBloco.PENDENTE
        else -> StatusBloco.LIVRE
    }
}

internal fun rotuloDoStatus(status: StatusBloco): String = when (status) {
    StatusBloco.PAGO -> "pago"
    StatusBloco.PARCIAL -> "parcial"
    StatusBloco.PENDENTE -> "pendente"
    StatusBloco.LIVRE -> "livre"
}

internal fun rotuloPlural(status: StatusBloco?): String = when (status) {
    null -> "Todos"
    StatusBloco.LIVRE -> "Livres"
    StatusBloco.PENDENTE -> "Pendentes"
    StatusBloco.PARCIAL -> "Parciais"
    StatusBloco.PAGO -> "Pagos"
}

/** Bloco livre (sem vendedor) não entra em nenhum filtro de devolução. */
fun blocoAtendeDevolucao(filtro: FiltroDevolucao?, rifas: List<Rifa>, devolvido: Boolean): Boolean {
    val comVendedor = rifas.any { it.vendedorId != null }
    return when (filtro) {
        null -> true
        FiltroDevolucao.A_DEVOLVER -> comVendedor && !devolvido
        FiltroDevolucao.DEVOLVIDOS -> comVendedor && devolvido
    }
}

/** Busca por nome do vendedor (sem acentos), número do bloco ou número de uma rifa do bloco. */
fun blocoCorrespondeBusca(bloco: Int, nomeVendedor: String?, busca: String): Boolean {
    val termo = busca.trim()
    if (termo.isEmpty()) return true

    termo.toIntOrNull()?.let { numero ->
        val inicio = (bloco - 1) * RIFAS_POR_BLOCO + 1
        return numero == bloco || numero in inicio until inicio + RIFAS_POR_BLOCO
    }

    return nomeVendedor?.removerAcentos()?.contains(termo.removerAcentos(), ignoreCase = true) == true
}
