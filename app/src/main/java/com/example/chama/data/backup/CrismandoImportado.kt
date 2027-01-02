package com.example.chama.data.backup

import android.content.Context
import android.net.Uri
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.StatusPresenca

/** Crismando lido de um CSV no formato da planilha antiga, ainda fora do banco. */
data class CrismandoImportado(
    val crismando: Crismando,
    val blocos: List<Int>,
    val rifasPagas: List<Int>,
    /** Status por data ISO do encontro. */
    val presencas: Map<String, StatusPresenca>
)

/** Lê o arquivo escolhido; null se não houver crismando nele. Bloqueante: chame fora da thread principal. */
fun lerCrismandoDoCsv(context: Context, uri: Uri): CrismandoImportado? {
    val linhas = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readLines() }
    return crismandoDasLinhasCsv(linhas.orEmpty())
}

/** A primeira linha é o cabeçalho e a segunda, o crismando; as demais são ignoradas. */
internal fun crismandoDasLinhasCsv(linhas: List<String>): CrismandoImportado? {
    val preenchidas = linhas.filter { it.isNotBlank() }
    if (preenchidas.size <= 1) return null

    val cabecalho = Csv.lerLinha(preenchidas[0])
    val colunas = Csv.lerLinha(preenchidas[1])
    val crismando = crismandoDaLinhaCsv(colunas)?.copy(fotoUrl = "") ?: return null
    val siglas = colunas.drop(INDICE_INICIO_DATAS_CSV)

    return CrismandoImportado(
        crismando = crismando,
        blocos = blocosDaLinhaCsv(colunas),
        rifasPagas = rifasPagasDaLinhaCsv(cabecalho, colunas),
        presencas = datasDoCabecalhoCsv(cabecalho)
            .mapIndexed { i, data -> data to statusDaSiglaCsv(siglas.getOrNull(i)) }
            .toMap()
    )
}
