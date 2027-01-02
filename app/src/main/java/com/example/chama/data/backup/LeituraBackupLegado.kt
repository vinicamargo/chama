package com.example.chama.data.backup

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.Vendedor
import com.example.chama.domain.rifas.RIFAS_POR_BLOCO
import com.example.chama.utils.FileUtils
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.TipoVendedor
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

private const val ARQUIVO_VENDEDORES_CSV = "vendedores.csv"
private const val COLUNA_PRESENCAS_CSV = "Presencas"

/**
 * Lê um backup gerado antes do formato normalizado: dados.csv (uma linha por crismando) e vendedores.csv.
 * O que o backup antigo não tem vem do estado [atual] do banco.
 *
 * [textos] são os arquivos do zip pelo nome; [fotos], a entrada do zip e o caminho já salvo no aparelho.
 * @throws BackupNormalizado.BackupInvalidoException com a mensagem para a tela
 */
fun lerBackupLegado(textos: Map<String, String>, fotos: Map<String, String>, atual: DadosBackup): DadosBackup {
    val textoDados = textos["dados.csv"]
        ?: textos.entries.firstOrNull { it.key.endsWith(".csv") && it.key != ARQUIVO_VENDEDORES_CSV }?.value
        ?: throw BackupNormalizado.BackupInvalidoException("Arquivo de backup sem dados")

    val fotosRestauradas = fotos.entries.associate { (entrada, caminho) ->
        File(entrada).name.substringBeforeLast(".").removePrefix("perfil_") to caminho
    }

    val linhas = textoDados.lines().filter { it.isNotBlank() }
    if (linhas.size <= 1) throw BackupNormalizado.BackupInvalidoException("Arquivo de backup sem dados")

    val cabecalho = Csv.lerLinha(linhas[0])
    // Antes de mexer no banco: só a planilha completa do backup manual pode ser lida por posição
    BackupLegado.validarCabecalho(cabecalho)
    val datasLista = datasDoCabecalhoCsv(cabecalho)
    val linhasDados = linhas.drop(1).map { Csv.lerLinha(it) }

    val vendedoresBackup = textos[ARQUIVO_VENDEDORES_CSV]?.let { vendedoresDoCsv(it.lines()) }

    // Crismandos do backup com ids novos (1, 2, 3...); o vendedor do crismando usa o mesmo id
    val lidos = linhasDados.mapNotNull { colunas ->
        val lido = crismandoDaLinhaCsv(colunas) ?: return@mapNotNull null
        val chaveFoto = FileUtils.gerarChaveCrismando(lido.nome, lido.dataNascimento)
        lido.copy(fotoUrl = fotosRestauradas[chaveFoto] ?: lido.fotoUrl) to colunas
    }
        // CPF é único no banco: como no import antigo (REPLACE), fica a última linha de cada CPF
        .withIndex().reversed().distinctBy { (i, par) -> par.first.cpf ?: "linha_$i" }.reversed()
        .mapIndexed { i, (_, par) -> par.first.copy(crismandoId = i + 1L) to par.second }

    return montarDadosDoBackupLegado(
        atual = atual,
        crismandos = lidos,
        datasLista = datasLista,
        temRifasPagas = cabecalho.any { it.trim().removePrefix("\uFEFF") == COLUNA_RIFAS_PAGAS_CSV },
        vendedoresBackup = vendedoresBackup,
        rifasPagasDaLinha = { colunas -> rifasPagasDaLinhaCsv(cabecalho, colunas) }
    )
}

/**
 * Monta o retrato completo do banco a partir do backup antigo, partindo do estado [atual]:
 * crismandos e presenças vêm do backup; colaboradores e externos só são substituídos se o
 * backup tiver vendedores.csv; as rifas mantêm os números e passam a ter os donos do backup.
 */
private fun montarDadosDoBackupLegado(
    atual: DadosBackup,
    crismandos: List<Pair<Crismando, List<String>>>,
    datasLista: List<String>,
    temRifasPagas: Boolean,
    vendedoresBackup: List<VendedorBackup>?,
    rifasPagasDaLinha: (List<String>) -> List<Int>
): DadosBackup {
    val colaboradores: List<Colaborador>
    val presencasColaboradores: List<PresencaColaborador>
    val vendedoresMantidos: List<Vendedor>
    // (vendedorId, blocos, rifas pagas), na ordem em que o import antigo vinculava
    val vinculos = mutableListOf<Triple<Long, List<Int>, List<Int>>>()

    if (vendedoresBackup != null) {
        // Backup com colaboradores e externos: substitui os atuais
        val novosColaboradores = mutableListOf<Colaborador>()
        val novasPresencas = mutableListOf<PresencaColaborador>()
        val novosVendedores = mutableListOf<Vendedor>()
        vendedoresBackup.forEach { backup ->
            val vendedorId = if (backup.tipo == TipoVendedor.COLABORADOR) {
                val colaborador = Colaborador(
                    colaboradorId = novosColaboradores.size + 1L,
                    nome = backup.nome,
                    celular = backup.celular,
                    email = backup.email
                )
                novosColaboradores += colaborador
                novasPresencas += backup.presencas.map { (data, status) ->
                    PresencaColaborador(colaborador.colaboradorId, data, status)
                }
                novosVendedores += Vendedor(colaborador.vendedorId, TipoVendedor.COLABORADOR, colaboradorId = colaborador.colaboradorId)
                colaborador.vendedorId
            } else {
                Random.nextLong(1, Long.MAX_VALUE).also { id ->
                    novosVendedores += Vendedor(
                        vendedorId = id,
                        tipo = backup.tipo,
                        nomeExterno = backup.nome,
                        celularExterno = NormalizacaoUtils.normalizarTelefone(backup.celular)
                    )
                }
            }
            vinculos += Triple(vendedorId, backup.blocos, backup.rifasPagas)
        }
        colaboradores = novosColaboradores
        presencasColaboradores = novasPresencas
        vendedoresMantidos = novosVendedores
    } else {
        colaboradores = atual.colaboradores
        presencasColaboradores = atual.presencasColaboradores
        vendedoresMantidos = atual.vendedores.filter { it.tipo != TipoVendedor.CRISMANDO }
    }

    val presencas = mutableListOf<Presenca>()
    crismandos.forEach { (crismando, colunas) ->
        vinculos += Triple(crismando.crismandoId, blocosDaLinhaCsv(colunas), rifasPagasDaLinha(colunas))
        val presencasColunas = colunas.drop(INDICE_INICIO_DATAS_CSV)
        presencas += datasLista.mapIndexed { i, dataIso ->
            Presenca(crismando.crismandoId, dataIso, statusDaSiglaCsv(presencasColunas.getOrNull(i)))
        }
    }

    // Rifas atuais sem os donos que saem (os ids novos podem coincidir com os antigos)
    val idsMantidos = if (vendedoresBackup == null) vendedoresMantidos.map { it.vendedorId }.toSet() else emptySet()
    val rifas = atual.rifas.associateBy { it.numero }.mapValues { (_, rifa) ->
        val dono = rifa.vendedorId?.takeIf { it in idsMantidos }
        // Backup com pagamentos: o estado das rifas passa a ser exatamente o do backup
        rifa.copy(vendedorId = dono, estaPaga = rifa.estaPaga && !temRifasPagas)
    }.toMutableMap()

    val maiorBloco = vinculos.maxOfOrNull { it.second.maxOrNull() ?: 0 } ?: 0
    gerarRifas(1, maiorBloco * RIFAS_POR_BLOCO).forEach { if (it.numero !in rifas) rifas[it.numero] = it }

    val blocosVinculados = mutableSetOf<Int>()
    vinculos.forEach { (vendedorId, blocos, pagas) ->
        blocosVinculados += blocos
        val pagasDosBlocos = pagas.filter { ((it - 1) / RIFAS_POR_BLOCO) + 1 in blocos }.toSet()
        rifas.entries.forEach { entrada ->
            val rifa = entrada.value
            if (rifa.bloco in blocos) {
                entrada.setValue(rifa.copy(vendedorId = vendedorId, estaPaga = rifa.estaPaga || rifa.numero in pagasDosBlocos))
            }
        }
    }

    return DadosBackup(
        crismandos = crismandos.map { it.first },
        presencas = presencas,
        colaboradores = colaboradores,
        presencasColaboradores = presencasColaboradores,
        vendedores = crismandos.map { Vendedor(it.first.crismandoId, TipoVendedor.CRISMANDO) } + vendedoresMantidos,
        rifas = rifas.values.sortedBy { it.numero },
        // Bloco que mudou de dono no import perde a devolução antiga
        devolucoesBloco = atual.devolucoesBloco.filter { it.bloco !in blocosVinculados }
    )
}

private data class VendedorBackup(
    val tipo: TipoVendedor,
    val nome: String,
    val celular: String?,
    val email: String?,
    val blocos: List<Int>,
    val rifasPagas: List<Int>,
    val presencas: List<Pair<String, StatusPresenca>> = emptyList()
)

private fun vendedoresDoCsv(linhas: List<String>): List<VendedorBackup> {
    val naoVazias = linhas.filter { it.isNotBlank() }
    if (naoVazias.size <= 1) return emptyList()
    val cabecalho = Csv.lerLinha(naoVazias[0]).map { it.trim().removePrefix("\uFEFF") }
    fun List<String>.coluna(nome: String) = cabecalho.indexOf(nome).takeIf { it >= 0 }?.let { getOrNull(it)?.trim() }
    fun numeros(texto: String?) = texto.orEmpty().split(";", ",").mapNotNull { it.trim().toIntOrNull() }

    return naoVazias.drop(1).mapNotNull { linha ->
        val colunas = Csv.lerLinha(linha)
        val tipo = runCatching { TipoVendedor.valueOf(colunas.coluna("Tipo").orEmpty()) }.getOrNull()
            ?.takeIf { it != TipoVendedor.CRISMANDO } ?: return@mapNotNull null
        val nome = colunas.coluna("Nome").orEmpty().ifBlank { return@mapNotNull null }
        VendedorBackup(
            tipo = tipo,
            nome = nome,
            celular = colunas.coluna("Celular")?.ifBlank { null },
            email = colunas.coluna("Email")?.ifBlank { null },
            blocos = numeros(colunas.coluna("BlocosRifa")),
            rifasPagas = numeros(colunas.coluna(COLUNA_RIFAS_PAGAS_CSV)),
            presencas = presencasDoCsv(colunas.coluna(COLUNA_PRESENCAS_CSV))
        )
    }
}

/** "2026-03-15:PRESENTE;2026-03-22:FALTA" → pares (data, status); itens inválidos são ignorados. */
private fun presencasDoCsv(texto: String?): List<Pair<String, StatusPresenca>> =
    texto.orEmpty().split(";").mapNotNull { item ->
        val data = item.substringBefore(":", "").trim()
        val status = runCatching { StatusPresenca.valueOf(item.substringAfter(":", "").trim()) }.getOrNull()
        if (data.isBlank() || status == null || runCatching { LocalDate.parse(data) }.isFailure) null
        else data to status
    }
