package com.example.chama.data.backup

import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Genero
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.TipoVendedor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupNormalizadoTest {

    private val crismandoCompleto = Crismando(
        crismandoId = 12L,
        nome = "José \"Zé\" da Silva, Jr.",
        dataNascimento = "2010-05-03",
        cpf = "12345678901",
        celular = "11912345678",
        fotoUrl = "/data/fotos/x.jpg",
        genero = Genero.MASCULINO,
        cidadeNascimento = "São Paulo",
        estadoNascimento = "SP",
        paisNascimento = "Brasil",
        endereco = "Rua A, 10\nApto 3",
        cep = "09000000",
        cidadeAtual = "Santo André",
        nomePai = "Pai",
        nomeMae = "Mãe",
        relacionamentoResponsavel = "Avó",
        celularResponsavel = "11999998888",
        isBatizado = true,
        batizadoNaDiocese = false,
        paroquiaBatismo = "Paróquia X",
        cidadeBatismo = "Mauá",
        certidaoBatismoEntregue = true,
        certidaoBatismoUrl = "content://certidao/1",
        temPrimeiraComunhao = true
    )

    private val dados = DadosBackup(
        crismandos = listOf(crismandoCompleto, Crismando(crismandoId = 13L, nome = "Maria", paisNascimento = null, cidadeAtual = null)),
        presencas = listOf(
            Presenca(12L, "2026-03-15", StatusPresenca.PRESENTE),
            Presenca(13L, "2026-03-15", StatusPresenca.NAO_INSCRITO)
        ),
        colaboradores = listOf(Colaborador(colaboradorId = 4L, nome = "Carla", celular = "11911112222", email = "carla@x.com")),
        presencasColaboradores = listOf(PresencaColaborador(4L, "2026-03-15", StatusPresenca.JUSTIFICADO)),
        vendedores = listOf(
            Vendedor(12L, TipoVendedor.CRISMANDO),
            Vendedor(-4L, TipoVendedor.COLABORADOR, colaboradorId = 4L),
            Vendedor(987654321L, TipoVendedor.EXTERNO, nomeExterno = "Pedro", celularExterno = "21987654321")
        ),
        rifas = listOf(
            Rifa(numero = 1, bloco = 1, vendedorId = 12L, estaPaga = true),
            Rifa(numero = 11, bloco = 2, vendedorId = 987654321L, nomeComprador = "Fulano, de Tal"),
            Rifa(numero = 21, bloco = 3)
        ),
        devolucoesBloco = listOf(DevolucaoBloco(bloco = 1, vendedorId = 12L, data = "2026-12-20"))
    )

    private fun gerar(d: DadosBackup = dados) =
        BackupNormalizado.gerarArquivos(d, versaoBanco = 14, versaoApp = "1.0", geradoEm = "2026-12-31T10:00:00")

    @Test
    fun idaEVolta_preservaTodosOsDadosEIds() {
        val fotos = mapOf(BackupNormalizado.entradaFoto(12L) to "/restaurado/crismando_12.jpg")

        val lido = BackupNormalizado.lerArquivos(gerar(), fotos)

        assertEquals(listOf(crismandoCompleto.copy(fotoUrl = "/restaurado/crismando_12.jpg"), dados.crismandos[1]), lido.crismandos)
        assertEquals(dados.presencas, lido.presencas)
        assertEquals(dados.colaboradores, lido.colaboradores)
        assertEquals(dados.presencasColaboradores, lido.presencasColaboradores)
        assertEquals(dados.vendedores.sortedBy { it.vendedorId }, lido.vendedores)
        assertEquals(dados.rifas, lido.rifas)
        assertEquals(dados.devolucoesBloco, lido.devolucoesBloco)
    }

    @Test
    fun backupSemArquivoDeDevolucoes_restauraSemDevolucoes() {
        // Backups anteriores ao banco v15 não têm devolucoes_bloco.csv nem a contagem no manifest
        val antigo = gerar(dados.copy(devolucoesBloco = emptyList())) - BackupNormalizado.DEVOLUCOES_BLOCO

        val lido = BackupNormalizado.lerArquivos(antigo)

        assertTrue(lido.devolucoesBloco.isEmpty())
        assertEquals(dados.rifas, lido.rifas)
    }

    @Test
    fun consistente_descartaDevolucaoDeQuemNaoEstaMaisComOBloco() {
        val d = dados.copy(
            devolucoesBloco = listOf(
                DevolucaoBloco(1, 12L, "2026-12-20"),       // dono atual: vale
                DevolucaoBloco(2, 12L, "2026-12-20"),       // bloco 2 é do Pedro: descarta
                DevolucaoBloco(3, 12L, "2026-12-20")        // bloco 3 sem vendedor: descarta
            )
        )

        assertEquals(listOf(DevolucaoBloco(1, 12L, "2026-12-20")), d.consistente().devolucoesBloco)
    }

    @Test
    fun gerarArquivos_temManifestEUmCsvPorTabela() {
        val arquivos = gerar()

        assertEquals(
            setOf("manifest.json", "crismandos.csv", "presencas.csv", "colaboradores.csv",
                "presencas_colaboradores.csv", "vendedores.csv", "rifas.csv", "devolucoes_bloco.csv"),
            arquivos.keys
        )
        val manifest = BackupNormalizado.lerManifest(arquivos.getValue(BackupNormalizado.MANIFEST))
        assertEquals(BackupNormalizado.VERSAO_FORMATO, manifest.versaoFormato)
        assertEquals(14, manifest.versaoBanco)
        assertEquals(3, manifest.contagens["rifas.csv"])
        assertTrue(arquivos.getValue(BackupNormalizado.RIFAS).removePrefix("\uFEFF").startsWith("numero,bloco,vendedorId,estaPaga,nomeComprador"))
    }

    @Test
    fun fotoSemArquivoExtraido_ficaSemFoto() {
        val lido = BackupNormalizado.lerArquivos(gerar(), fotosExtraidas = emptyMap())

        assertNull(lido.crismandos.first { it.crismandoId == 12L }.fotoUrl)
    }

    @Test
    fun versaoDeFormatoMaisNova_eRecusada() {
        val arquivos = gerar().toMutableMap()
        arquivos[BackupNormalizado.MANIFEST] = arquivos.getValue(BackupNormalizado.MANIFEST)
            .replace("\"versaoFormato\": 1", "\"versaoFormato\": 2")

        val erro = assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupNormalizado.lerArquivos(arquivos)
        }
        assertTrue(erro.message!!.contains("versão mais nova"))
    }

    @Test
    fun arquivoFaltandoOuTruncado_eRecusado() {
        val semRifas = gerar() - BackupNormalizado.RIFAS
        assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupNormalizado.lerArquivos(semRifas)
        }

        val truncado = gerar().toMutableMap()
        truncado[BackupNormalizado.PRESENCAS] = truncado.getValue(BackupNormalizado.PRESENCAS).lines().take(2).joinToString("\n")
        val erro = assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupNormalizado.lerArquivos(truncado)
        }
        assertTrue(erro.message!!.contains("incompleto"))
    }

    @Test
    fun manifestAusenteOuDeOutroFormato_eRecusado() {
        assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupNormalizado.lerArquivos(gerar() - BackupNormalizado.MANIFEST)
        }
        assertThrows(BackupNormalizado.BackupInvalidoException::class.java) {
            BackupNormalizado.lerManifest("""{"formato":"outro","versaoFormato":1}""")
        }
    }

    @Test
    fun colunasDesconhecidasSaoIgnoradas_eColunasNovasAusentesFicamVazias() {
        val arquivos = gerar().toMutableMap()
        arquivos[BackupNormalizado.VENDEDORES] =
            "vendedorId,tipo,nomeExterno,colaboradorId,campoDoFuturo\r\n" +
                "12,CRISMANDO,,,x\r\n-4,COLABORADOR,,4,y\r\n987654321,EXTERNO,Pedro,,z\r\n"

        val lido = BackupNormalizado.lerArquivos(arquivos)

        assertEquals(Vendedor(987654321L, TipoVendedor.EXTERNO, nomeExterno = "Pedro"), lido.vendedores[2])
    }

    @Test
    fun consistente_removeReferenciasQuebradas() {
        val quebrado = DadosBackup(
            crismandos = listOf(Crismando(crismandoId = 1L, nome = "A")),
            presencas = listOf(Presenca(1L, "2026-01-01"), Presenca(99L, "2026-01-01")),
            colaboradores = emptyList(),
            presencasColaboradores = listOf(PresencaColaborador(5L, "2026-01-01")),
            vendedores = listOf(Vendedor(1L, TipoVendedor.CRISMANDO), Vendedor(-5L, TipoVendedor.COLABORADOR, colaboradorId = 5L)),
            rifas = listOf(Rifa(1, 1, vendedorId = 1L), Rifa(2, 1, vendedorId = -5L))
        )

        val ok = quebrado.consistente()

        assertEquals(listOf(Presenca(1L, "2026-01-01")), ok.presencas)
        assertTrue(ok.presencasColaboradores.isEmpty())
        assertEquals(listOf(Vendedor(1L, TipoVendedor.CRISMANDO)), ok.vendedores)
        assertEquals(listOf(Rifa(1, 1, vendedorId = 1L), Rifa(2, 1, vendedorId = null)), ok.rifas)
    }

    @Test
    fun lerCsv_suportaAspasVirgulasEQuebrasDeLinha() {
        val linhas = BackupNormalizado.lerCsv("\uFEFFa,b\r\n\"x, \"\"y\"\"\",\"linha1\nlinha2\"\r\n1,\r\n")

        assertEquals(listOf(mapOf("a" to "x, \"y\"", "b" to "linha1\nlinha2"), mapOf("a" to "1", "b" to "")), linhas)
    }

    private val financeiro = DadosFinanceiros(
        contas = listOf(ContaFinanceira(1L, "Nubank"), ContaFinanceira(2L, "Espécie", ativa = false)),
        caixas = listOf(Caixa(1L, "Aparecida", metaCentavos = 720_000L), Caixa(2L, "Retiro", encerrado = true)),
        categorias = listOf(
            CategoriaFinanceira(1L, "Venda doces", TipoMovimentacao.ENTRADA, caixaId = 1L),
            CategoriaFinanceira(2L, "Ônibus", TipoMovimentacao.SAIDA, caixaId = 2L, ativa = false)
        ),
        movimentacoes = listOf(
            Movimentacao(
                movimentacaoId = 5L, data = "2026-03-01", tipo = TipoMovimentacao.ENTRADA, valorCentavos = 15_975L,
                contaId = 2L, caixaId = 1L, categoriaId = 1L, descricao = "Doces, na missa", observacao = "Dinheiro",
                atualizadaEm = "2026-03-01T10:00:00"
            ),
            Movimentacao(
                movimentacaoId = 6L, data = "2026-03-02", tipo = TipoMovimentacao.SAIDA, valorCentavos = 1_000L,
                contaId = 1L, transferenciaId = "t1", canceladaEm = "2026-03-03T09:00:00",
                motivoCancelamento = "Lançado em dobro", atualizadaEm = "2026-03-03T09:00:00"
            )
        )
    )

    @Test
    fun idaEVolta_preservaOFinanceiro() {
        val arquivos = gerar(dados.copy(financeiro = financeiro))

        val lido = BackupNormalizado.lerArquivos(arquivos)

        assertEquals(financeiro, lido.financeiro)
        assertEquals(2, BackupNormalizado.lerManifest(arquivos.getValue(BackupNormalizado.MANIFEST)).contagens[BackupNormalizado.MOVIMENTACOES])
    }

    @Test
    fun backupSemFinanceiro_naoMexeNoFinanceiroAtual() {
        // Backups anteriores ao banco v16 não têm os CSVs do financeiro: nulo faz a restauração manter o atual
        val lido = BackupNormalizado.lerArquivos(gerar())

        assertNull(lido.financeiro)
    }

    @Test
    fun financeiroConsistente_removeReferenciasQuebradas() {
        val quebrado = financeiro.copy(
            caixas = financeiro.caixas.take(1),
            movimentacoes = financeiro.movimentacoes + Movimentacao(
                movimentacaoId = 7L, data = "2026-03-04", tipo = TipoMovimentacao.ENTRADA, valorCentavos = 100L, contaId = 99L
            )
        ).consistente()

        // A categoria do caixa que sumiu vai junto
        assertEquals(listOf(1L), quebrado.categorias.map { it.categoriaId })
        assertEquals(listOf(5L, 6L), quebrado.movimentacoes.map { it.movimentacaoId })
        assertEquals(1L, quebrado.movimentacoes.first().caixaId)
        assertEquals(1L, quebrado.movimentacoes.first().categoriaId)
    }

    @Test
    fun backupDoFinanceiroV16_separaAsCategoriasPorCaixa() {
        // Até o banco v16 a categoria era solta, com tipo e caixa só como sugestão
        val arquivos = gerar(dados.copy(financeiro = financeiro)).toMutableMap()
        arquivos[BackupNormalizado.CATEGORIAS_FINANCEIRAS] =
            "categoriaId,nome,tipoPadrao,caixaPadraoId,ativa\r\n" +
                "1,Venda doces,,,true\r\n" +
                "2,Ônibus,SAIDA,2,true\r\n"

        val lido = BackupNormalizado.lerArquivos(arquivos).financeiro!!

        assertEquals(
            listOf(
                CategoriaFinanceira(1L, "Venda doces", TipoMovimentacao.ENTRADA, caixaId = 1L),
                CategoriaFinanceira(2L, "Ônibus", TipoMovimentacao.SAIDA, caixaId = 2L)
            ),
            lido.categorias
        )
        assertEquals(1L, lido.movimentacoes.first { it.movimentacaoId == 5L }.categoriaId)
    }
}
