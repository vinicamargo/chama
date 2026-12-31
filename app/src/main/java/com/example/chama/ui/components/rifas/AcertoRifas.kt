package com.example.chama.ui.components.rifas

import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Rifa
import com.example.chama.data.model.PessoaVendedora

/** Uma linha da planilha de acerto: um bloco com o vendedor e as rifas em ordem. */
data class LinhaAcertoBloco(
    val bloco: Int,
    val vendedor: String?,
    val celular: String?,
    val rifas: List<Rifa>,
    val precoRifa: Double = PRECO_RIFA,
    /** Data ISO da devolução física do bloco; null se ainda está com o vendedor. */
    val devolvidoEm: String? = null
) {
    val devolvido: Boolean get() = devolvidoEm != null
    val pagas: Int get() = rifas.count { it.estaPaga }
    val pendentes: Int get() = rifas.size - pagas
    val valorPendente: Double get() = pendentes * precoRifa
}

/** Planilha de acerto completa, com os totais gerais. */
data class AcertoRifas(
    val linhas: List<LinhaAcertoBloco>,
    val precoRifa: Double = PRECO_RIFA
) {
    val totalBlocos: Int get() = linhas.size

    /** Blocos que estão com alguém: são os que entram na planilha de devolução. */
    val linhasComVendedor: List<LinhaAcertoBloco> get() = linhas.filter { it.vendedor != null }
    val blocosComVendedor: Int get() = linhasComVendedor.size

    /** Blocos com vendedor que ainda não voltaram: vão para a planilha de devolução. */
    val linhasADevolver: List<LinhaAcertoBloco> get() = linhasComVendedor.filter { !it.devolvido }
    val totalRifas: Int get() = linhas.sumOf { it.rifas.size }
    val rifasPagas: Int get() = linhas.sumOf { it.pagas }
    val valorRecebido: Double get() = rifasPagas * precoRifa

    /** Pendente só conta blocos que estão com alguém; bloco parado não é dívida. */
    val rifasPendentes: Int get() = linhas.filter { it.vendedor != null }.sumOf { it.pendentes }
    val valorPendente: Double get() = rifasPendentes * precoRifa
}

/**
 * Agrupa as rifas por bloco e resolve o vendedor de cada um.
 * Vendedor que não está mais no mapa aparece como "Vendedor removido" para não sumir do acerto.
 */
fun montarAcertoRifas(
    rifas: List<Rifa>,
    vendedores: Map<Long, PessoaVendedora>,
    devolucoes: Map<Int, DevolucaoBloco> = emptyMap(),
    precoRifa: Double = PRECO_RIFA
): AcertoRifas {
    val linhas = rifas
        .groupBy { it.bloco }
        .toSortedMap()
        .map { (bloco, rifasDoBloco) ->
            val vendedorId = rifasDoBloco.firstNotNullOfOrNull { it.vendedorId }
            val pessoa = vendedorId?.let { vendedores[it] }
            LinhaAcertoBloco(
                bloco = bloco,
                vendedor = when {
                    vendedorId == null -> null
                    pessoa != null -> pessoa.nome
                    else -> "Vendedor removido"
                },
                celular = pessoa?.celular,
                rifas = rifasDoBloco.sortedBy { it.numero },
                precoRifa = precoRifa,
                devolvidoEm = devolucoes[bloco]?.takeIf { it.vendedorId == vendedorId }?.data
            )
        }
    return AcertoRifas(linhas, precoRifa)
}
