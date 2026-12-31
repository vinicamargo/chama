package com.example.chama.utils

enum class TipoVendedor(val rotulo: String) {
    CRISMANDO("Crismando"),
    COLABORADOR("Colaborador"),
    EXTERNO("Externo")
}

/** Quem aparece na tela de presenças. */
enum class ModoPresenca {
    CRISMANDOS, COLABORADORES
}
