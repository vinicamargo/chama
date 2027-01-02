package com.example.chama.domain.rifas

sealed interface StatusBlocoRifa {
    data object Vazio : StatusBlocoRifa
    data object Disponivel : StatusBlocoRifa
    data class Ocupado(val nomeResponsavel: String, val isMesmoCrismando: Boolean) : StatusBlocoRifa
    data class Inexistente(val ultimoBloco: Int) : StatusBlocoRifa
}

sealed interface VinculoBlocoResult {
    data object Sucesso : VinculoBlocoResult
    data class BlocoOcupado(val nomeResponsavel: String) : VinculoBlocoResult
    data class BlocoInexistente(val ultimoBloco: Int) : VinculoBlocoResult
    data class ErroGenerico(val mensagem: String) : VinculoBlocoResult
}

/** Texto do aviso quando a troca de vendedor do bloco falha; null quando deu certo. */
internal fun mensagemFalhaVinculo(resultado: VinculoBlocoResult): String? = when (resultado) {
    VinculoBlocoResult.Sucesso -> null
    is VinculoBlocoResult.BlocoOcupado -> "Bloco em posse de ${resultado.nomeResponsavel}"
    is VinculoBlocoResult.BlocoInexistente -> "Bloco inexistente (último bloco: ${resultado.ultimoBloco})"
    is VinculoBlocoResult.ErroGenerico -> "Não foi possível alterar o vendedor: ${resultado.mensagem}"
}
