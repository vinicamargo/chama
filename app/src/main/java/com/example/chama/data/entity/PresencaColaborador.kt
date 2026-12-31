package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Presença de um colaborador num encontro. As datas são as mesmas dos encontros dos crismandos;
 * sem registro para a data, o colaborador conta como falta.
 */
@Entity(
    tableName = "presencas_colaboradores",
    primaryKeys = ["colaboradorId", "data"],
    foreignKeys = [
        ForeignKey(
            entity = Colaborador::class,
            parentColumns = ["colaboradorId"],
            childColumns = ["colaboradorId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PresencaColaborador(
    val colaboradorId: Long,
    val data: String,
    val status: StatusPresenca = StatusPresenca.FALTA
)
