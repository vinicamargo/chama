package com.example.chama.domain.pessoas

/** "11912345678" → "(11) 91234-5678"; outros formatos ficam como estão. */
fun formatarCelular(digitos: String): String = when (digitos.length) {
    11 -> "(${digitos.take(2)}) ${digitos.substring(2, 7)}-${digitos.takeLast(4)}"
    10 -> "(${digitos.take(2)}) ${digitos.substring(2, 6)}-${digitos.takeLast(4)}"
    else -> digitos
}
