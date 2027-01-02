package com.example.chama.data.backup

import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.domain.rifas.RIFAS_POR_BLOCO
import com.example.chama.utils.GeneroUtils
import com.example.chama.utils.NormalizacaoUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Linhas da planilha antiga (uma por crismando), lidas por posição.
// Usada na restauração do backup antigo e na importação de um crismando novo.

/** Coluna com os blocos de rifa; as anteriores são as do cadastro (ver [BackupLegado.COLUNAS_BASE]). */
private const val INDICE_BLOCOS_CSV = 21

/** Daqui em diante, uma coluna por encontro. */
internal const val INDICE_INICIO_DATAS_CSV = 22

internal const val COLUNA_RIFAS_PAGAS_CSV = "RifasPagas"

private fun flagCsv(valor: String?, padrao: String): Boolean {
    val texto = valor?.trim() ?: padrao
    return texto.equals("S", ignoreCase = true) || texto == "1"
}

/** Monta o crismando a partir das colunas 0–20 do CSV; null se o nome estiver em branco. */
internal fun crismandoDaLinhaCsv(colunas: List<String>): Crismando? {
    fun texto(i: Int) = colunas.getOrNull(i)?.trim()?.ifBlank { null }
    fun digitos(i: Int) = colunas.getOrNull(i)?.filter { it.isDigit() }?.ifBlank { null }

    val nome = NormalizacaoUtils.normalizarNome(colunas.getOrNull(0))
    if (nome.isBlank()) return null

    return Crismando(
        crismandoId = 0L,
        nome = nome,
        fotoUrl = texto(1),
        dataNascimento = NormalizacaoUtils.normalizarDataNascimento(colunas.getOrNull(2)),
        cpf = digitos(3),
        celular = NormalizacaoUtils.normalizarTelefone(colunas.getOrNull(4)),
        genero = GeneroUtils.inferirGenero(nomeCompleto = nome),
        cidadeNascimento = texto(5),
        estadoNascimento = texto(6),
        paisNascimento = texto(7) ?: "Brasil",
        endereco = texto(8),
        cep = digitos(9),
        cidadeAtual = texto(10) ?: "Santo André",
        nomePai = NormalizacaoUtils.normalizarNome(colunas.getOrNull(11)).ifBlank { null },
        nomeMae = NormalizacaoUtils.normalizarNome(colunas.getOrNull(12)).ifBlank { null },
        relacionamentoResponsavel = texto(13),
        celularResponsavel = NormalizacaoUtils.normalizarTelefone(colunas.getOrNull(14)),
        isBatizado = flagCsv(colunas.getOrNull(15), "S"),
        batizadoNaDiocese = flagCsv(colunas.getOrNull(16), "S"),
        paroquiaBatismo = texto(17),
        cidadeBatismo = texto(18),
        certidaoBatismoEntregue = flagCsv(colunas.getOrNull(19), "N"),
        temPrimeiraComunhao = flagCsv(colunas.getOrNull(20), "S")
    )
}

internal fun blocosDaLinhaCsv(colunas: List<String>): List<Int> =
    colunas.getOrNull(INDICE_BLOCOS_CSV)?.trim().orEmpty()
        .split(";", ",")
        .mapNotNull { it.trim().toIntOrNull() }

/** Números de rifa pagos, lidos da coluna RifasPagas (procurada pelo nome; ausente em backups antigos). */
internal fun rifasPagasDaLinhaCsv(cabecalho: List<String>, colunas: List<String>): List<Int> {
    val indice = cabecalho.indexOfFirst { it.trim().removePrefix("\uFEFF") == COLUNA_RIFAS_PAGAS_CSV }
    if (indice < 0) return emptyList()
    return colunas.getOrNull(indice)?.trim().orEmpty()
        .split(";", ",")
        .mapNotNull { it.trim().toIntOrNull() }
}

internal fun datasDoCabecalhoCsv(cabecalho: List<String>): List<String> {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yy")
    return cabecalho.drop(INDICE_INICIO_DATAS_CSV).mapNotNull { dataStr ->
        runCatching { LocalDate.parse(dataStr.trim(), formatter).toString() }.getOrNull()
    }
}

internal fun statusDaSiglaCsv(valor: String?): StatusPresenca =
    when (valor?.trim()?.uppercase()) {
        "O", "P", "•" -> StatusPresenca.PRESENTE
        "J" -> StatusPresenca.JUSTIFICADO
        "-" -> StatusPresenca.NAO_INSCRITO
        else -> StatusPresenca.FALTA
    }

internal fun gerarRifas(de: Int, ate: Int): List<Rifa> = (de..ate).map { numero ->
    Rifa(
        numero = numero,
        bloco = ((numero - 1) / RIFAS_POR_BLOCO) + 1,
        estaPaga = false,
        vendedorId = null
    )
}
