package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.chama.utils.TipoVendedor

/**
 * Quem pode ficar com blocos de rifa.
 *
 * - CRISMANDO: [vendedorId] é o próprio crismandoId.
 * - COLABORADOR: aponta para [colaboradorId]; o nome vem da tabela de colaboradores.
 * - EXTERNO: só tem [nomeExterno] e, opcionalmente, [celularExterno].
 */
@Entity(
    tableName = "vendedores",
    foreignKeys = [
        ForeignKey(
            entity = Colaborador::class,
            parentColumns = ["colaboradorId"],
            childColumns = ["colaboradorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["colaboradorId"], unique = true)]
)
data class Vendedor(
    @PrimaryKey
    val vendedorId: Long,
    val tipo: TipoVendedor,
    val nomeExterno: String? = null,
    val colaboradorId: Long? = null,
    val celularExterno: String? = null
)
