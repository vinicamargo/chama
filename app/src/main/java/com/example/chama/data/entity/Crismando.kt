package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.chama.utils.DateProvider
import java.time.LocalDate
import java.time.Period

enum class Genero {
    MASCULINO,
    FEMININO
}

@Entity(
    tableName = "crismandos",
    indices = [
        Index(value = ["cpf"], unique = true)
    ]
)
data class Crismando(
    @PrimaryKey(autoGenerate = true)
    val crismandoId: Long = 0L,

    val nome: String,
    val dataNascimento: String? = null,
    val cpf: String? = null,
    val celular: String? = null,
    val fotoUrl: String? = null,
    val genero: Genero? = null,

    // Naturalidade e Origem
    val cidadeNascimento: String? = null,
    val estadoNascimento: String? = null,
    val paisNascimento: String? = "Brasil",

    val endereco: String? = null,
    val cep: String? = null,
    val cidadeAtual: String? = "Santo André",

    val nomePai: String? = null,
    val nomeMae: String? = null,
    val relacionamentoResponsavel: String? = null,
    val celularResponsavel: String? = null,

    val isBatizado: Boolean = false,
    val batizadoNaDiocese: Boolean = true,
    val paroquiaBatismo: String? = null,
    val cidadeBatismo: String? = null,
    val certidaoBatismoEntregue: Boolean = false,
    val certidaoBatismoUrl: String? = null,
    val temPrimeiraComunhao: Boolean = false,

    // Eventos (o contato de emergência é o responsável, acima)
    /** Documento, usado nas listas de viagem. */
    val rg: String? = null,
    val restricaoAlimentar: String? = null,
    val necessidadesEspeciais: String? = null
) {
    val idade: Int?
        get() = runCatching {
            dataNascimento?.let { Period.between(LocalDate.parse(it), DateProvider.dataDeHoje).years }
        }.getOrNull()

    /**
     * Quem foi batizado na Diocese de Santo André não precisa entregar a certidão (#19).
     * A marcação é manual, conferida um a um pela coordenação a partir da paróquia de batismo.
     */
    val certidaoBatismoDispensada: Boolean
        get() = isBatizado && batizadoNaDiocese

    /** Certidão em dia: entregue ou dispensada. Quem não é batizado nunca está em dia. */
    val certidaoBatismoRegular: Boolean
        get() = isBatizado && (certidaoBatismoEntregue || batizadoNaDiocese)

    /** Batizado fora da diocese que ainda não entregou a certidão. */
    val certidaoBatismoPendente: Boolean
        get() = isBatizado && !certidaoBatismoRegular

    val batismoPendenteDocumentacao: Boolean
        get() {
            if (!isBatizado) return false
            return if (batizadoNaDiocese) {
                paroquiaBatismo.isNullOrBlank()
            } else {
                !certidaoBatismoEntregue && certidaoBatismoUrl.isNullOrBlank()
            }
        }
}