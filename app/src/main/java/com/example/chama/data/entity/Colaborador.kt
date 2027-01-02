package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Pessoa da equipe (catequistas, coordenação, apoio).
 *
 * Tem ID próprio e estável, independente do vendedor de rifas. O [email] é opcional e
 * deve servir, no futuro, para ligar o colaborador a uma conta de usuário do app.
 */
@Entity(tableName = "colaboradores")
data class Colaborador(
    @PrimaryKey(autoGenerate = true)
    val colaboradorId: Long = 0,
    val nome: String,
    val celular: String? = null,
    val email: String? = null,
    /** Documento, usado nas listas de viagem. */
    val rg: String? = null,
    val restricaoAlimentar: String? = null,
    val necessidadesEspeciais: String? = null,
    val contatoEmergenciaNome: String? = null,
    val contatoEmergenciaCelular: String? = null
) {
    /** ID usado na tabela de vendedores; negativo para nunca colidir com IDs de crismandos. */
    val vendedorId: Long get() = vendedorIdDoColaborador(colaboradorId)

    companion object {
        fun vendedorIdDoColaborador(colaboradorId: Long): Long = -colaboradorId
    }
}
