package com.example.chama.data.backup

/** Leitura e escrita de CSV (RFC 4180), usadas pelo backup e pela importação de crismandos. */
internal object Csv {

    /** Texto inteiro → registros. Aceita aspas duplicadas e quebras de linha entre aspas. */
    fun ler(texto: String): List<List<String>> {
        val registros = mutableListOf<List<String>>()
        var campos = mutableListOf<String>()
        val atual = StringBuilder()
        var entreAspas = false
        var i = 0
        while (i < texto.length) {
            val ch = texto[i]
            when {
                entreAspas && ch == '"' && texto.getOrNull(i + 1) == '"' -> { atual.append('"'); i++ }
                ch == '"' -> entreAspas = !entreAspas
                !entreAspas && ch == ',' -> { campos.add(atual.toString()); atual.clear() }
                !entreAspas && (ch == '\n' || ch == '\r') -> {
                    if (ch == '\r' && texto.getOrNull(i + 1) == '\n') i++
                    campos.add(atual.toString()); atual.clear()
                    registros.add(campos); campos = mutableListOf()
                }
                else -> atual.append(ch)
            }
            i++
        }
        if (atual.isNotEmpty() || campos.isNotEmpty()) {
            campos.add(atual.toString())
            registros.add(campos)
        }
        return registros
    }

    /**
     * Uma única linha → campos, sem espaços nas pontas. Nas planilhas antigas, ler linha a linha
     * evita que uma aspa solta estrague o resto do arquivo.
     */
    fun lerLinha(linha: String): List<String> =
        ler(linha).firstOrNull()?.map { it.trim() } ?: listOf("")

    fun escapar(valor: String?): String {
        val texto = valor ?: return ""
        val precisaAspas = texto.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
            texto != texto.trim()
        return if (precisaAspas) "\"" + texto.replace("\"", "\"\"") + "\"" else texto
    }
}
