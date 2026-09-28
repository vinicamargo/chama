package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.TypeConverter

enum class StatusPresenca(
    val sigla: String,
    val descricao: String,
    val contaComoOportunidade: Boolean
) {
    PRESENTE(sigla = "•", descricao = "Presente", contaComoOportunidade = true),
    FALTA(sigla = "F", descricao = "Falta", contaComoOportunidade = true),
    JUSTIFICADO(sigla = "J", descricao = "Falta Justificada", contaComoOportunidade = false),
    NAO_INSCRITO(sigla = "-", descricao = "Não Inscrito", contaComoOportunidade = false)
}

@Entity(
    tableName = "presencas",
    primaryKeys = ["crismandoId", "data"]
)
data class Presenca(
    val crismandoId: Long,
    val data: String,
    val status: StatusPresenca = StatusPresenca.FALTA
)

class PresencaConverters {
    @TypeConverter
    fun fromStatus(status: StatusPresenca): String = status.name

    @TypeConverter
    fun toStatus(value: String): StatusPresenca = runCatching {
        StatusPresenca.valueOf(value)
    }.getOrDefault(StatusPresenca.FALTA)
}