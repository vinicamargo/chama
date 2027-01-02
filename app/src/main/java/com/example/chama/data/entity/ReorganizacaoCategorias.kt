package com.example.chama.data.entity

/** Categoria como era até o banco v16: solta, com tipo e caixa só como sugestão. */
data class CategoriaAntiga(
    val categoriaId: Long,
    val nome: String,
    val tipoPadrao: TipoMovimentacao?,
    val caixaPadraoId: Long?,
    val ativa: Boolean
)

/** O que interessa de cada lançamento para saber onde uma categoria antiga foi usada. */
data class UsoCategoria(val movimentacaoId: Long, val categoriaId: Long, val tipo: TipoMovimentacao, val caixaId: Long?)

data class Reorganizacao(
    val categorias: List<CategoriaFinanceira>,
    /** Nova categoria de cada lançamento que mudou (nulo: fica sem categoria). */
    val categoriaDoLancamento: Map<Long, Long?>
)

/**
 * Passa as categorias antigas para o modelo por caixa (banco v17): cada par caixa + tipo em que uma
 * categoria foi usada vira uma categoria daquele caixa. O primeiro par mantém o id original; os demais
 * ganham ids novos. Sem uso, vale a sugestão (caixa e tipo padrão), se houver; senão a categoria some.
 * Lançamento sem caixa perde a categoria, porque ela precisa de um caixa.
 */
fun reorganizarCategoriasPorCaixa(antigas: List<CategoriaAntiga>, usos: List<UsoCategoria>): Reorganizacao {
    var proximoId = (antigas.maxOfOrNull { it.categoriaId } ?: 0L) + 1
    val novas = mutableListOf<CategoriaFinanceira>()
    val idPorPar = mutableMapOf<Triple<Long, Long, TipoMovimentacao>, Long>()
    val usosPorCategoria = usos.groupBy { it.categoriaId }

    antigas.sortedBy { it.categoriaId }.forEach { antiga ->
        val pares = usosPorCategoria[antiga.categoriaId].orEmpty()
            .sortedBy { it.movimentacaoId }
            .mapNotNull { uso -> uso.caixaId?.let { it to uso.tipo } }
            .distinct()
            .ifEmpty {
                if (antiga.caixaPadraoId != null && antiga.tipoPadrao != null) listOf(antiga.caixaPadraoId to antiga.tipoPadrao)
                else emptyList()
            }
        pares.forEachIndexed { i, (caixaId, tipo) ->
            val id = if (i == 0) antiga.categoriaId else proximoId++
            novas += CategoriaFinanceira(id, antiga.nome, tipo, caixaId, antiga.ativa)
            idPorPar[Triple(antiga.categoriaId, caixaId, tipo)] = id
        }
    }

    val categoriaDoLancamento = usos.mapNotNull { uso ->
        val nova = uso.caixaId?.let { idPorPar[Triple(uso.categoriaId, it, uso.tipo)] }
        (uso.movimentacaoId to nova).takeIf { nova != uso.categoriaId }
    }.toMap()
    return Reorganizacao(novas, categoriaDoLancamento)
}
