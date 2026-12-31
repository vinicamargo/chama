package com.example.chama.data.model

import com.example.chama.utils.TipoVendedor

/**
 * Quem pode ficar com blocos de rifa, já com nome e celular resolvidos.
 * [celularDoResponsavel] indica que o crismando não tem celular e o número é do responsável.
 */
data class PessoaVendedora (
    val id: Long,
    val nome: String,
    val tipo: TipoVendedor,
    val celular: String? = null,
    val celularDoResponsavel: Boolean = false
)
