package com.example.chama.data.backup

/**
 * Backup antigo (antes do formato normalizado): `dados.csv` com uma linha por crismando,
 * no layout da planilha do backup manual, e opcionalmente `vendedores.csv`.
 *
 * A leitura das linhas é por posição, então só o layout completo pode ser restaurado.
 * Kotlin puro, para validar o arquivo antes de qualquer alteração no banco.
 */
object BackupLegado {

    /** As 22 primeiras colunas da planilha (índices 0 a 21), na ordem em que são lidas. */
    val COLUNAS_BASE = listOf(
        "Nome",
        "FotoUrl",
        "DataNascimento",
        "CPF",
        "Celular",
        "CidadeNascimento",
        "EstadoNascimento",
        "PaisNascimento",
        "Endereco",
        "CEP",
        "CidadeAtual",
        "NomePai",
        "NomeMae",
        "RelacionamentoResponsavel",
        "CelularResponsavel",
        "IsBatizado",
        "BatizadoNaDiocese",
        "ParoquiaBatismo",
        "CidadeBatismo",
        "CertidaoBatismoEntregue",
        "TemPrimeiraComunhao",
        "BlocosRifa"
    )

    /**
     * Confere se o cabeçalho é o da planilha completa do backup manual (depois das colunas base
     * vêm as datas dos encontros e, por fim, RifasPagas). Recusa outros formatos, como o
     * `ID,Nome,DataNascimento,FotoUrl` dos backups automáticos antigos, que restaurariam a turma
     * com o ID no lugar do nome.
     *
     * @throws BackupNormalizado.BackupInvalidoException com a mensagem para a tela
     */
    fun validarCabecalho(cabecalho: List<String>) {
        val colunas = cabecalho.map { it.trim().removePrefix("\uFEFF").trim() }
        val compativel = colunas.size >= COLUNAS_BASE.size &&
            COLUNAS_BASE.indices.all { colunas[it].equals(COLUNAS_BASE[it], ignoreCase = true) }
        if (!compativel) {
            throw BackupNormalizado.BackupInvalidoException(
                "Formato de backup antigo não suportado. Use um backup gerado pelo botão de exportar do app."
            )
        }
    }
}
