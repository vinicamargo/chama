package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Registro de que o bloco de rifa voltou fisicamente às mãos da coordenação.
 * É independente do pagamento: um bloco pode estar pago e ainda não devolvido, e vice-versa.
 *
 * Guarda o [vendedorId] de quem devolveu: se o bloco mudar de dono, o registro deixa de valer
 * (ver [devolucoesValidas]).
 */
@Entity(tableName = "devolucoes_bloco")
data class DevolucaoBloco(
    @PrimaryKey
    val bloco: Int,
    val vendedorId: Long,
    /** Data da devolução, ISO (yyyy-MM-dd). */
    val data: String
)

/**
 * Devoluções que ainda valem, por bloco: só as do vendedor que está com o bloco agora.
 * Bloco desvinculado, passado para outra pessoa ou excluído perde a devolução antiga.
 */
fun devolucoesValidas(devolucoes: List<DevolucaoBloco>, rifas: List<Rifa>): Map<Int, DevolucaoBloco> {
    val donoDoBloco = rifas.filter { it.vendedorId != null }.associate { it.bloco to it.vendedorId }
    return devolucoes.filter { donoDoBloco[it.bloco] == it.vendedorId }.associateBy { it.bloco }
}
