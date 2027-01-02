package com.example.chama.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TipoEvento(val rotulo: String) {
    ROMARIA("Romaria"),
    RETIRO("Retiro"),
    OUTRO("Outro")
}

/**
 * Romaria, retiro ou outro encontro com inscrição. Os pagamentos das inscrições são
 * movimentações do financeiro ligadas por [Movimentacao.inscricaoId].
 */
@Entity(
    tableName = "eventos",
    foreignKeys = [
        ForeignKey(
            entity = Caixa::class,
            parentColumns = ["caixaId"],
            childColumns = ["caixaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("caixaId")]
)
data class Evento(
    @PrimaryKey(autoGenerate = true)
    val eventoId: Long = 0,
    val nome: String,
    val tipo: TipoEvento,
    /** ISO (yyyy-MM-dd). */
    val dataInicio: String,
    /** ISO; nulo quando o evento é de um dia só. */
    val dataFim: String? = null,
    val local: String? = null,
    /** Valor da inscrição, em centavos; nulo quando não há cobrança. */
    val valorCentavos: Long? = null,
    /** Caixa que recebe os pagamentos. */
    val caixaId: Long? = null,
    val quantidadeOnibus: Int = 0,
    val lugaresPorOnibus: Int? = null,
    val encerrado: Boolean = false
)

/**
 * Participante que não é crismando nem colaborador. O cadastro é reaproveitado entre eventos.
 */
@Entity(tableName = "externos")
data class Externo(
    @PrimaryKey(autoGenerate = true)
    val externoId: Long = 0,
    val nome: String,
    val celular: String? = null,
    val rg: String? = null,
    val contatoEmergenciaNome: String? = null,
    val contatoEmergenciaCelular: String? = null,
    val restricaoAlimentar: String? = null,
    val necessidadesEspeciais: String? = null
)

enum class TipoParticipante {
    CRISMANDO,
    COLABORADOR,
    EXTERNO
}

/**
 * Uma pessoa num evento. Só o id correspondente ao [tipo] é preenchido. Quem desiste não é
 * apagado: fica marcado em [desistiu], para não perder o histórico dos pagamentos.
 */
@Entity(
    tableName = "inscricoes",
    foreignKeys = [
        ForeignKey(
            entity = Evento::class,
            parentColumns = ["eventoId"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Crismando::class,
            parentColumns = ["crismandoId"],
            childColumns = ["crismandoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Colaborador::class,
            parentColumns = ["colaboradorId"],
            childColumns = ["colaboradorId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Externo::class,
            parentColumns = ["externoId"],
            childColumns = ["externoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // A mesma pessoa só se inscreve uma vez por evento (o SQLite aceita vários nulos num índice único)
    indices = [
        Index("eventoId"),
        Index("crismandoId"),
        Index("colaboradorId"),
        Index("externoId"),
        Index(value = ["eventoId", "crismandoId"], unique = true),
        Index(value = ["eventoId", "colaboradorId"], unique = true),
        Index(value = ["eventoId", "externoId"], unique = true)
    ]
)
data class Inscricao(
    @PrimaryKey(autoGenerate = true)
    val inscricaoId: Long = 0,
    val eventoId: Long,
    val tipo: TipoParticipante,
    val crismandoId: Long? = null,
    val colaboradorId: Long? = null,
    val externoId: Long? = null,
    /** De 1 até [Evento.quantidadeOnibus]; nulo enquanto não tem ônibus. */
    val onibus: Int? = null,
    /** Valor combinado só para esta pessoa; nulo usa o valor do evento. */
    val valorCombinadoCentavos: Long? = null,
    val desistiu: Boolean = false,
    val observacao: String? = null,
    /** Data e hora da inscrição, ISO. */
    val inscritoEm: String = "",
    /** Compareceu (chegada no retiro, embarque na romaria). Nada a ver com a presença nos encontros. */
    @ColumnInfo(defaultValue = "0")
    val presente: Boolean = false
) {
    /** Id da pessoa na tabela indicada pelo [tipo]. */
    val pessoaId: Long?
        get() = when (tipo) {
            TipoParticipante.CRISMANDO -> crismandoId
            TipoParticipante.COLABORADOR -> colaboradorId
            TipoParticipante.EXTERNO -> externoId
        }

    /** Quanto a pessoa deve pagar, em centavos; nulo quando não há cobrança. */
    fun valorDevidoCentavos(evento: Evento): Long? = valorCombinadoCentavos ?: evento.valorCentavos

    companion object {
        /** Inscrição nova com o id da pessoa na coluna certa. */
        fun de(eventoId: Long, tipo: TipoParticipante, pessoaId: Long, inscritoEm: String = "") = Inscricao(
            eventoId = eventoId,
            tipo = tipo,
            crismandoId = pessoaId.takeIf { tipo == TipoParticipante.CRISMANDO },
            colaboradorId = pessoaId.takeIf { tipo == TipoParticipante.COLABORADOR },
            externoId = pessoaId.takeIf { tipo == TipoParticipante.EXTERNO },
            inscritoEm = inscritoEm
        )
    }
}
