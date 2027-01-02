package com.example.chama.data.backup

import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaAntiga
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.UsoCategoria
import com.example.chama.data.entity.reorganizarCategoriasPorCaixa
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Genero
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.TipoVendedor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Backup normalizado: um CSV por tabela, com os ids originais, mais um `manifest.json`.
 *
 * Os CSVs são lidos pelo nome das colunas, então colunas novas (de versões futuras)
 * são ignoradas e colunas ausentes ficam vazias. Toda esta classe é Kotlin puro:
 * o zip e as fotos ficam em [com.example.chama.utils.ZipBackupUtils].
 */
object BackupNormalizado {

    const val FORMATO = "chama-backup"
    const val VERSAO_FORMATO = 1

    const val MANIFEST = "manifest.json"
    const val CRISMANDOS = "crismandos.csv"
    const val PRESENCAS = "presencas.csv"
    const val COLABORADORES = "colaboradores.csv"
    const val PRESENCAS_COLABORADORES = "presencas_colaboradores.csv"
    const val VENDEDORES = "vendedores.csv"
    const val RIFAS = "rifas.csv"

    /** Desde o banco v15; backups antigos não têm o arquivo e restauram sem devoluções. */
    const val DEVOLUCOES_BLOCO = "devolucoes_bloco.csv"

    /** Financeiro, desde o banco v16. Backup sem [CONTAS_FINANCEIRAS] restaura sem mexer no financeiro atual. */
    const val CONTAS_FINANCEIRAS = "contas_financeiras.csv"
    const val CAIXAS = "caixas.csv"
    const val CATEGORIAS_FINANCEIRAS = "categorias_financeiras.csv"
    const val MOVIMENTACOES = "movimentacoes.csv"

    /** Eventos, desde o banco v18. Backup sem [EVENTOS] restaura sem mexer nos eventos atuais. */
    const val EVENTOS = "eventos.csv"
    const val EXTERNOS = "externos.csv"
    const val INSCRICOES = "inscricoes.csv"

    const val PASTA_FOTOS = "fotos/"

    /** Nome da foto do crismando dentro do zip. */
    fun entradaFoto(crismandoId: Long) = "${PASTA_FOTOS}crismando_$crismandoId.jpg"

    class BackupInvalidoException(mensagem: String) : Exception(mensagem)

    data class Manifest(
        val versaoFormato: Int,
        val versaoBanco: Int,
        val versaoApp: String,
        val geradoEm: String,
        val contagens: Map<String, Int>
    )

    // region Escrita

    /**
     * Gera os arquivos de texto do backup.
     * [temFoto] diz se a foto do crismando vai para o zip (coluna `foto` aponta para ela).
     */
    fun gerarArquivos(
        dados: DadosBackup,
        versaoBanco: Int,
        versaoApp: String,
        geradoEm: String,
        temFoto: (Crismando) -> Boolean = { !it.fotoUrl.isNullOrBlank() }
    ): Map<String, String> {
        val tabelas = linkedMapOf(
            CRISMANDOS to csv(
                listOf(
                    "crismandoId", "nome", "dataNascimento", "cpf", "celular", "genero",
                    "cidadeNascimento", "estadoNascimento", "paisNascimento",
                    "endereco", "cep", "cidadeAtual",
                    "nomePai", "nomeMae", "relacionamentoResponsavel", "celularResponsavel",
                    "isBatizado", "batizadoNaDiocese", "paroquiaBatismo", "cidadeBatismo",
                    "certidaoBatismoEntregue", "certidaoBatismoUrl", "temPrimeiraComunhao", "foto",
                    "rg", "restricaoAlimentar", "necessidadesEspeciais"
                ),
                dados.crismandos.sortedBy { it.crismandoId }.map { c ->
                    listOf(
                        c.crismandoId.toString(), c.nome, c.dataNascimento, c.cpf, c.celular, c.genero?.name,
                        c.cidadeNascimento, c.estadoNascimento, c.paisNascimento,
                        c.endereco, c.cep, c.cidadeAtual,
                        c.nomePai, c.nomeMae, c.relacionamentoResponsavel, c.celularResponsavel,
                        c.isBatizado.toString(), c.batizadoNaDiocese.toString(), c.paroquiaBatismo, c.cidadeBatismo,
                        c.certidaoBatismoEntregue.toString(), c.certidaoBatismoUrl, c.temPrimeiraComunhao.toString(),
                        if (temFoto(c)) entradaFoto(c.crismandoId) else null,
                        c.rg, c.restricaoAlimentar, c.necessidadesEspeciais
                    )
                }
            ),
            PRESENCAS to csv(
                listOf("crismandoId", "data", "status"),
                dados.presencas.sortedWith(compareBy({ it.data }, { it.crismandoId })).map {
                    listOf(it.crismandoId.toString(), it.data, it.status.name)
                }
            ),
            COLABORADORES to csv(
                listOf(
                    "colaboradorId", "nome", "celular", "email", "rg", "restricaoAlimentar", "necessidadesEspeciais",
                    "contatoEmergenciaNome", "contatoEmergenciaCelular"
                ),
                dados.colaboradores.sortedBy { it.colaboradorId }.map {
                    listOf(
                        it.colaboradorId.toString(), it.nome, it.celular, it.email, it.rg, it.restricaoAlimentar,
                        it.necessidadesEspeciais, it.contatoEmergenciaNome, it.contatoEmergenciaCelular
                    )
                }
            ),
            PRESENCAS_COLABORADORES to csv(
                listOf("colaboradorId", "data", "status"),
                dados.presencasColaboradores.sortedWith(compareBy({ it.data }, { it.colaboradorId })).map {
                    listOf(it.colaboradorId.toString(), it.data, it.status.name)
                }
            ),
            VENDEDORES to csv(
                listOf("vendedorId", "tipo", "nomeExterno", "colaboradorId", "celularExterno"),
                dados.vendedores.sortedBy { it.vendedorId }.map {
                    listOf(it.vendedorId.toString(), it.tipo.name, it.nomeExterno, it.colaboradorId?.toString(), it.celularExterno)
                }
            ),
            RIFAS to csv(
                listOf("numero", "bloco", "vendedorId", "estaPaga", "nomeComprador"),
                dados.rifas.sortedBy { it.numero }.map {
                    listOf(it.numero.toString(), it.bloco.toString(), it.vendedorId?.toString(), it.estaPaga.toString(), it.nomeComprador)
                }
            ),
            DEVOLUCOES_BLOCO to csv(
                listOf("bloco", "vendedorId", "data"),
                dados.devolucoesBloco.sortedBy { it.bloco }.map {
                    listOf(it.bloco.toString(), it.vendedorId.toString(), it.data)
                }
            )
        )
        dados.financeiro?.let { f ->
            tabelas[CONTAS_FINANCEIRAS] = csv(
                listOf("contaId", "nome", "ativa"),
                f.contas.sortedBy { it.contaId }.map { listOf(it.contaId.toString(), it.nome, it.ativa.toString()) }
            )
            tabelas[CAIXAS] = csv(
                listOf("caixaId", "nome", "metaCentavos", "encerrado"),
                f.caixas.sortedBy { it.caixaId }.map {
                    listOf(it.caixaId.toString(), it.nome, it.metaCentavos?.toString(), it.encerrado.toString())
                }
            )
            tabelas[CATEGORIAS_FINANCEIRAS] = csv(
                listOf("categoriaId", "nome", "tipo", "caixaId", "ativa"),
                f.categorias.sortedBy { it.categoriaId }.map {
                    listOf(it.categoriaId.toString(), it.nome, it.tipo.name, it.caixaId.toString(), it.ativa.toString())
                }
            )
            tabelas[MOVIMENTACOES] = csv(
                listOf(
                    "movimentacaoId", "data", "tipo", "valorCentavos", "contaId", "caixaId", "categoriaId",
                    "descricao", "observacao", "transferenciaId", "canceladaEm", "motivoCancelamento", "atualizadaEm",
                    "inscricaoId"
                ),
                f.movimentacoes.sortedBy { it.movimentacaoId }.map {
                    listOf(
                        it.movimentacaoId.toString(), it.data, it.tipo.name, it.valorCentavos.toString(),
                        it.contaId.toString(), it.caixaId?.toString(), it.categoriaId?.toString(),
                        it.descricao, it.observacao, it.transferenciaId, it.canceladaEm, it.motivoCancelamento, it.atualizadaEm,
                        it.inscricaoId?.toString()
                    )
                }
            )
        }

        dados.eventos?.let { e ->
            tabelas[EVENTOS] = csv(
                listOf(
                    "eventoId", "nome", "tipo", "dataInicio", "dataFim", "local", "valorCentavos", "caixaId",
                    "quantidadeOnibus", "lugaresPorOnibus", "encerrado"
                ),
                e.eventos.sortedBy { it.eventoId }.map {
                    listOf(
                        it.eventoId.toString(), it.nome, it.tipo.name, it.dataInicio, it.dataFim, it.local,
                        it.valorCentavos?.toString(), it.caixaId?.toString(), it.quantidadeOnibus.toString(),
                        it.lugaresPorOnibus?.toString(), it.encerrado.toString()
                    )
                }
            )
            tabelas[EXTERNOS] = csv(
                listOf(
                    "externoId", "nome", "celular", "rg", "contatoEmergenciaNome", "contatoEmergenciaCelular",
                    "restricaoAlimentar", "necessidadesEspeciais"
                ),
                e.externos.sortedBy { it.externoId }.map {
                    listOf(
                        it.externoId.toString(), it.nome, it.celular, it.rg, it.contatoEmergenciaNome,
                        it.contatoEmergenciaCelular, it.restricaoAlimentar, it.necessidadesEspeciais
                    )
                }
            )
            tabelas[INSCRICOES] = csv(
                listOf(
                    "inscricaoId", "eventoId", "tipo", "crismandoId", "colaboradorId", "externoId", "onibus",
                    "valorCombinadoCentavos", "desistiu", "observacao", "inscritoEm", "presente"
                ),
                e.inscricoes.sortedBy { it.inscricaoId }.map {
                    listOf(
                        it.inscricaoId.toString(), it.eventoId.toString(), it.tipo.name, it.crismandoId?.toString(),
                        it.colaboradorId?.toString(), it.externoId?.toString(), it.onibus?.toString(),
                        it.valorCombinadoCentavos?.toString(), it.desistiu.toString(), it.observacao, it.inscritoEm,
                        it.presente.toString()
                    )
                }
            )
        }

        val manifest = buildJsonObject {
            put("formato", FORMATO)
            put("versaoFormato", VERSAO_FORMATO)
            put("versaoBanco", versaoBanco)
            put("versaoApp", versaoApp)
            put("geradoEm", geradoEm)
            putJsonObject("contagens") {
                put(CRISMANDOS, dados.crismandos.size)
                put(PRESENCAS, dados.presencas.size)
                put(COLABORADORES, dados.colaboradores.size)
                put(PRESENCAS_COLABORADORES, dados.presencasColaboradores.size)
                put(VENDEDORES, dados.vendedores.size)
                put(RIFAS, dados.rifas.size)
                put(DEVOLUCOES_BLOCO, dados.devolucoesBloco.size)
                dados.financeiro?.let { f ->
                    put(CONTAS_FINANCEIRAS, f.contas.size)
                    put(CAIXAS, f.caixas.size)
                    put(CATEGORIAS_FINANCEIRAS, f.categorias.size)
                    put(MOVIMENTACOES, f.movimentacoes.size)
                }
                dados.eventos?.let { e ->
                    put(EVENTOS, e.eventos.size)
                    put(EXTERNOS, e.externos.size)
                    put(INSCRICOES, e.inscricoes.size)
                }
            }
        }

        return linkedMapOf(MANIFEST to Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), manifest)) + tabelas
    }

    private fun csv(cabecalho: List<String>, linhas: List<List<String?>>): String = buildString {
        append('\uFEFF') // BOM: acentos corretos ao abrir no Excel
        append(cabecalho.joinToString(",") { escapar(it) }).append("\r\n")
        linhas.forEach { linha -> append(linha.joinToString(",") { escapar(it) }).append("\r\n") }
    }

    internal fun escapar(valor: String?): String {
        val texto = valor ?: return ""
        val precisaAspas = texto.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
            texto != texto.trim()
        return if (precisaAspas) "\"" + texto.replace("\"", "\"\"") + "\"" else texto
    }

    // endregion

    // region Leitura

    fun lerManifest(texto: String): Manifest {
        val json = runCatching { Json.parseToJsonElement(texto).jsonObject }
            .getOrElse { throw BackupInvalidoException("manifest.json ilegível") }
        if (json["formato"]?.jsonPrimitive?.content != FORMATO) {
            throw BackupInvalidoException("Arquivo não é um backup do CHAMA")
        }
        return Manifest(
            versaoFormato = json["versaoFormato"]?.jsonPrimitive?.intOrNull
                ?: throw BackupInvalidoException("manifest.json sem versão"),
            versaoBanco = json["versaoBanco"]?.jsonPrimitive?.intOrNull ?: 0,
            versaoApp = json["versaoApp"]?.jsonPrimitive?.content.orEmpty(),
            geradoEm = json["geradoEm"]?.jsonPrimitive?.content.orEmpty(),
            contagens = json["contagens"]?.jsonObject?.mapValues { it.value.jsonPrimitive.int }.orEmpty()
        )
    }

    /**
     * Lê os arquivos do backup e valida contra o manifest antes de qualquer alteração no banco.
     * [fotosExtraidas] mapeia a entrada do zip (ex: fotos/crismando_3.jpg) para o arquivo salvo no aparelho.
     */
    fun lerArquivos(arquivos: Map<String, String>, fotosExtraidas: Map<String, String> = emptyMap()): DadosBackup {
        val manifest = lerManifest(
            arquivos[MANIFEST] ?: throw BackupInvalidoException("manifest.json não encontrado")
        )
        if (manifest.versaoFormato > VERSAO_FORMATO) {
            throw BackupInvalidoException("Backup feito numa versão mais nova do app. Atualize o CHAMA para restaurá-lo.")
        }

        fun tabela(nome: String): List<Map<String, String>> {
            val texto = arquivos[nome]
            if (texto == null) {
                if ((manifest.contagens[nome] ?: 0) > 0) throw BackupInvalidoException("$nome não encontrado no backup")
                return emptyList()
            }
            return lerCsv(texto)
        }

        // Financeiro (v16+). Categorias no formato da v16 (soltas) passam para os caixas como na migração 16 → 17.
        val linhasCategorias = tabela(CATEGORIAS_FINANCEIRAS)
        val financeiro = if (CONTAS_FINANCEIRAS !in arquivos) null else {
            val movimentacoes = tabela(MOVIMENTACOES).map { m ->
                Movimentacao(
                    movimentacaoId = m.long("movimentacaoId"),
                    data = m.obrigatorio("data"),
                    tipo = m.tipoMovimentacao("tipo"),
                    valorCentavos = m.long("valorCentavos"),
                    contaId = m.long("contaId"),
                    caixaId = m.texto("caixaId")?.trim()?.toLongOrNull(),
                    categoriaId = m.texto("categoriaId")?.trim()?.toLongOrNull(),
                    descricao = m.texto("descricao"),
                    observacao = m.texto("observacao"),
                    transferenciaId = m.texto("transferenciaId"),
                    canceladaEm = m.texto("canceladaEm"),
                    motivoCancelamento = m.texto("motivoCancelamento"),
                    atualizadaEm = m.texto("atualizadaEm").orEmpty(),
                    inscricaoId = m.texto("inscricaoId")?.trim()?.toLongOrNull()
                )
            }
            val formatoNovo = linhasCategorias.isEmpty() || "caixaId" in linhasCategorias.first()
            val (categorias, movimentacoesFinais) = if (formatoNovo) {
                linhasCategorias.map { m ->
                    CategoriaFinanceira(
                        categoriaId = m.long("categoriaId"),
                        nome = m.obrigatorio("nome"),
                        tipo = m.tipoMovimentacao("tipo"),
                        caixaId = m.long("caixaId"),
                        ativa = m.booleano("ativa", true)
                    )
                } to movimentacoes
            } else {
                val reorganizacao = reorganizarCategoriasPorCaixa(
                    antigas = linhasCategorias.map { m ->
                        CategoriaAntiga(
                            categoriaId = m.long("categoriaId"),
                            nome = m.obrigatorio("nome"),
                            tipoPadrao = m.texto("tipoPadrao")?.let { t -> TipoMovimentacao.entries.firstOrNull { it.name == t } },
                            caixaPadraoId = m.texto("caixaPadraoId")?.trim()?.toLongOrNull(),
                            ativa = m.booleano("ativa", true)
                        )
                    },
                    usos = movimentacoes.mapNotNull { mov ->
                        mov.categoriaId?.let { UsoCategoria(mov.movimentacaoId, it, mov.tipo, mov.caixaId) }
                    }
                )
                reorganizacao.categorias to movimentacoes.map { mov ->
                    if (mov.movimentacaoId in reorganizacao.categoriaDoLancamento) {
                        mov.copy(categoriaId = reorganizacao.categoriaDoLancamento[mov.movimentacaoId])
                    } else mov
                }
            }
            DadosFinanceiros(
                contas = tabela(CONTAS_FINANCEIRAS).map { m ->
                    ContaFinanceira(contaId = m.long("contaId"), nome = m.obrigatorio("nome"), ativa = m.booleano("ativa", true))
                },
                caixas = tabela(CAIXAS).map { m ->
                    Caixa(
                        caixaId = m.long("caixaId"),
                        nome = m.obrigatorio("nome"),
                        metaCentavos = m.texto("metaCentavos")?.trim()?.toLongOrNull(),
                        encerrado = m.booleano("encerrado", false)
                    )
                },
                categorias = categorias,
                movimentacoes = movimentacoesFinais
            )
        }

        val eventos = if (EVENTOS !in arquivos) null else DadosEventos(
            eventos = tabela(EVENTOS).map { m ->
                Evento(
                    eventoId = m.long("eventoId"),
                    nome = m.obrigatorio("nome"),
                    // Tipo de uma versão futura entra como "Outro"
                    tipo = TipoEvento.entries.firstOrNull { it.name == m.texto("tipo") } ?: TipoEvento.OUTRO,
                    dataInicio = m.obrigatorio("dataInicio"),
                    dataFim = m.texto("dataFim"),
                    local = m.texto("local"),
                    valorCentavos = m.texto("valorCentavos")?.trim()?.toLongOrNull(),
                    caixaId = m.texto("caixaId")?.trim()?.toLongOrNull(),
                    quantidadeOnibus = m.texto("quantidadeOnibus")?.trim()?.toIntOrNull() ?: 0,
                    lugaresPorOnibus = m.texto("lugaresPorOnibus")?.trim()?.toIntOrNull(),
                    encerrado = m.booleano("encerrado", false)
                )
            },
            externos = tabela(EXTERNOS).map { m ->
                Externo(
                    externoId = m.long("externoId"),
                    nome = m.obrigatorio("nome"),
                    celular = m.texto("celular"),
                    rg = m.texto("rg"),
                    contatoEmergenciaNome = m.texto("contatoEmergenciaNome"),
                    contatoEmergenciaCelular = m.texto("contatoEmergenciaCelular"),
                    restricaoAlimentar = m.texto("restricaoAlimentar"),
                    necessidadesEspeciais = m.texto("necessidadesEspeciais")
                )
            },
            inscricoes = tabela(INSCRICOES).map { m ->
                Inscricao(
                    inscricaoId = m.long("inscricaoId"),
                    eventoId = m.long("eventoId"),
                    tipo = m.obrigatorio("tipo").let { t ->
                        TipoParticipante.entries.firstOrNull { it.name == t }
                            ?: throw BackupInvalidoException("Tipo de participante inválido: $t")
                    },
                    crismandoId = m.texto("crismandoId")?.trim()?.toLongOrNull(),
                    colaboradorId = m.texto("colaboradorId")?.trim()?.toLongOrNull(),
                    externoId = m.texto("externoId")?.trim()?.toLongOrNull(),
                    onibus = m.texto("onibus")?.trim()?.toIntOrNull(),
                    valorCombinadoCentavos = m.texto("valorCombinadoCentavos")?.trim()?.toLongOrNull(),
                    desistiu = m.booleano("desistiu", false),
                    observacao = m.texto("observacao"),
                    inscritoEm = m.texto("inscritoEm").orEmpty(),
                    presente = m.booleano("presente", false)
                )
            }
        )

        val dados = DadosBackup(
            crismandos = tabela(CRISMANDOS).map { m ->
                Crismando(
                    crismandoId = m.long("crismandoId"),
                    nome = m.obrigatorio("nome"),
                    dataNascimento = m.texto("dataNascimento"),
                    cpf = m.texto("cpf"),
                    celular = m.texto("celular"),
                    fotoUrl = m.texto("foto")?.let { fotosExtraidas[it] },
                    genero = m.texto("genero")?.let { g -> Genero.entries.firstOrNull { it.name == g } },
                    cidadeNascimento = m.texto("cidadeNascimento"),
                    estadoNascimento = m.texto("estadoNascimento"),
                    paisNascimento = m.texto("paisNascimento"),
                    endereco = m.texto("endereco"),
                    cep = m.texto("cep"),
                    cidadeAtual = m.texto("cidadeAtual"),
                    nomePai = m.texto("nomePai"),
                    nomeMae = m.texto("nomeMae"),
                    relacionamentoResponsavel = m.texto("relacionamentoResponsavel"),
                    celularResponsavel = m.texto("celularResponsavel"),
                    isBatizado = m.booleano("isBatizado", false),
                    batizadoNaDiocese = m.booleano("batizadoNaDiocese", true),
                    paroquiaBatismo = m.texto("paroquiaBatismo"),
                    cidadeBatismo = m.texto("cidadeBatismo"),
                    certidaoBatismoEntregue = m.booleano("certidaoBatismoEntregue", false),
                    certidaoBatismoUrl = m.texto("certidaoBatismoUrl"),
                    temPrimeiraComunhao = m.booleano("temPrimeiraComunhao", false),
                    rg = m.texto("rg"),
                    restricaoAlimentar = m.texto("restricaoAlimentar"),
                    necessidadesEspeciais = m.texto("necessidadesEspeciais")
                )
            },
            presencas = tabela(PRESENCAS).map { m ->
                Presenca(m.long("crismandoId"), m.obrigatorio("data"), m.status())
            },
            colaboradores = tabela(COLABORADORES).map { m ->
                Colaborador(
                    colaboradorId = m.long("colaboradorId"),
                    nome = m.obrigatorio("nome"),
                    celular = m.texto("celular"),
                    email = m.texto("email"),
                    rg = m.texto("rg"),
                    restricaoAlimentar = m.texto("restricaoAlimentar"),
                    necessidadesEspeciais = m.texto("necessidadesEspeciais"),
                    contatoEmergenciaNome = m.texto("contatoEmergenciaNome"),
                    contatoEmergenciaCelular = m.texto("contatoEmergenciaCelular")
                )
            },
            presencasColaboradores = tabela(PRESENCAS_COLABORADORES).map { m ->
                PresencaColaborador(m.long("colaboradorId"), m.obrigatorio("data"), m.status())
            },
            vendedores = tabela(VENDEDORES).map { m ->
                Vendedor(
                    vendedorId = m.long("vendedorId"),
                    tipo = m.obrigatorio("tipo").let { t ->
                        TipoVendedor.entries.firstOrNull { it.name == t }
                            ?: throw BackupInvalidoException("Tipo de vendedor inválido: $t")
                    },
                    nomeExterno = m.texto("nomeExterno"),
                    colaboradorId = m.texto("colaboradorId")?.toLongOrNull(),
                    celularExterno = m.texto("celularExterno")
                )
            },
            rifas = tabela(RIFAS).map { m ->
                Rifa(
                    numero = m.long("numero").toInt(),
                    bloco = m.long("bloco").toInt(),
                    vendedorId = m.texto("vendedorId")?.toLongOrNull(),
                    estaPaga = m.booleano("estaPaga", false),
                    nomeComprador = m.texto("nomeComprador")
                )
            },
            devolucoesBloco = tabela(DEVOLUCOES_BLOCO).map { m ->
                DevolucaoBloco(
                    bloco = m.long("bloco").toInt(),
                    vendedorId = m.long("vendedorId"),
                    data = m.obrigatorio("data")
                )
            },
            financeiro = financeiro,
            eventos = eventos
        )

        val lidas = mapOf(
            CRISMANDOS to dados.crismandos.size,
            PRESENCAS to dados.presencas.size,
            COLABORADORES to dados.colaboradores.size,
            PRESENCAS_COLABORADORES to dados.presencasColaboradores.size,
            VENDEDORES to dados.vendedores.size,
            RIFAS to dados.rifas.size,
            DEVOLUCOES_BLOCO to dados.devolucoesBloco.size
        ) + dados.financeiro?.let { f ->
            mapOf(
                CONTAS_FINANCEIRAS to f.contas.size,
                CAIXAS to f.caixas.size,
                CATEGORIAS_FINANCEIRAS to linhasCategorias.size,
                MOVIMENTACOES to f.movimentacoes.size
            )
        }.orEmpty() + dados.eventos?.let { e ->
            mapOf(EVENTOS to e.eventos.size, EXTERNOS to e.externos.size, INSCRICOES to e.inscricoes.size)
        }.orEmpty()
        manifest.contagens.forEach { (arquivo, esperado) ->
            val lido = lidas[arquivo] ?: return@forEach
            if (lido != esperado) {
                throw BackupInvalidoException("Backup incompleto: $arquivo tem $lido de $esperado registros")
            }
        }
        return dados.consistente()
    }

    private fun Map<String, String>.texto(coluna: String): String? = this[coluna]?.takeIf { it.isNotEmpty() }

    private fun Map<String, String>.obrigatorio(coluna: String): String =
        texto(coluna)?.takeIf { it.isNotBlank() } ?: throw BackupInvalidoException("Coluna obrigatória vazia: $coluna")

    private fun Map<String, String>.long(coluna: String): Long =
        obrigatorio(coluna).trim().toLongOrNull() ?: throw BackupInvalidoException("Número inválido em $coluna: ${this[coluna]}")

    private fun Map<String, String>.booleano(coluna: String, padrao: Boolean): Boolean =
        when (texto(coluna)?.trim()?.lowercase()) {
            null -> padrao
            "true", "1", "s", "sim" -> true
            else -> false
        }

    private fun Map<String, String>.tipoMovimentacao(coluna: String): TipoMovimentacao =
        obrigatorio(coluna).let { t ->
            TipoMovimentacao.entries.firstOrNull { it.name == t } ?: throw BackupInvalidoException("Tipo de movimentação inválido: $t")
        }

    private fun Map<String, String>.status(): StatusPresenca =
        obrigatorio("status").let { s ->
            StatusPresenca.entries.firstOrNull { it.name == s } ?: throw BackupInvalidoException("Status inválido: $s")
        }

    /** CSV (RFC 4180) com cabeçalho → uma lista de mapas coluna → valor. Aceita quebras de linha entre aspas. */
    internal fun lerCsv(texto: String): List<Map<String, String>> {
        val registros = parseCsv(texto.removePrefix("\uFEFF"))
        if (registros.isEmpty()) return emptyList()
        val cabecalho = registros.first().map { it.trim() }
        return registros.drop(1)
            .filter { linha -> linha.any { it.isNotEmpty() } }
            .map { linha -> cabecalho.indices.associate { i -> cabecalho[i] to (linha.getOrNull(i) ?: "") } }
    }

    private fun parseCsv(texto: String): List<List<String>> {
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

    // endregion
}
