package com.example.chama.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.entity.CONTAS_INICIAIS
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.utils.TipoVendedor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Roda as migrações num SQLite de verdade: cria o banco na versão antiga, com dados, e abre com o
 * Room, que confere o esquema final. O [MigracoesTest] confere só os comandos enviados.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MigracoesBancoRealTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Uma linha ou mais em cada tabela, com acento, aspas e nulos; cada versão usa as colunas que tem. */
    private val linhas: Linhas = mapOf(
        "crismandos" to listOf(
            mapOf(
                "crismandoId" to 12, "nome" to "José \"Zé\" D'Ávila", "dataNascimento" to "2010-05-03",
                "cpf" to "12345678901", "celular" to "11912345678", "fotoUrl" to "/fotos/x.jpg", "genero" to "MASCULINO",
                "cidadeNascimento" to "São Paulo", "estadoNascimento" to "SP", "paisNascimento" to "Brasil",
                "endereco" to "Rua A, 10\nApto 3", "cep" to "09000000", "cidadeAtual" to "Mauá", "nomePai" to "Pai",
                "nomeMae" to "Mãe", "relacionamentoResponsavel" to "Avó", "celularResponsavel" to "11999998888",
                "isBatizado" to 1, "batizadoNaDiocese" to 0, "paroquiaBatismo" to "Paróquia X", "cidadeBatismo" to "Mauá",
                "certidaoBatismoEntregue" to 1, "certidaoBatismoUrl" to "content://certidao/1", "temPrimeiraComunhao" to 1,
                "rg" to "111", "restricaoAlimentar" to "glúten", "necessidadesEspeciais" to "rampa"
            ),
            mapOf(
                "crismandoId" to 13, "nome" to "Maria", "isBatizado" to 0, "batizadoNaDiocese" to 1,
                "certidaoBatismoEntregue" to 0, "temPrimeiraComunhao" to 0
            )
        ),
        "presencas" to listOf(
            mapOf("crismandoId" to 12, "data" to "2026-03-15", "status" to "PRESENTE"),
            mapOf("crismandoId" to 13, "data" to "2026-03-15", "status" to "JUSTIFICADO")
        ),
        "colaboradores" to listOf(
            mapOf(
                "colaboradorId" to 4, "nome" to "Carla", "celular" to "11911112222", "email" to "carla@x.com", "rg" to "222",
                "contatoEmergenciaNome" to "Beto"
            )
        ),
        "presencas_colaboradores" to listOf(mapOf("colaboradorId" to 4, "data" to "2026-03-15", "status" to "FALTA")),
        "vendedores" to listOf(
            mapOf("vendedorId" to 12, "tipo" to "CRISMANDO"),
            mapOf("vendedorId" to -4, "tipo" to "COLABORADOR", "colaboradorId" to 4),
            mapOf("vendedorId" to 987654321L, "tipo" to "EXTERNO", "nomeExterno" to "Pedro", "celularExterno" to "21987654321")
        ),
        "rifas" to listOf(
            mapOf("numero" to 1, "bloco" to 1, "vendedorId" to 12, "estaPaga" to 1, "nomeComprador" to "Fulano"),
            mapOf("numero" to 11, "bloco" to 2, "vendedorId" to -4, "estaPaga" to 0),
            mapOf("numero" to 21, "bloco" to 3, "vendedorId" to 987654321L, "estaPaga" to 1),
            mapOf("numero" to 31, "bloco" to 4, "vendedorId" to null, "estaPaga" to 0)
        ),
        "devolucoes_bloco" to listOf(mapOf("bloco" to 1, "vendedorId" to 12, "data" to "2026-12-20")),
        "contas_financeiras" to listOf(
            mapOf("contaId" to 1, "nome" to "Nubank", "ativa" to 1),
            mapOf("contaId" to 2, "nome" to "Espécie", "ativa" to 1)
        ),
        "caixas" to listOf(
            mapOf("caixaId" to 1, "nome" to "Retiro", "metaCentavos" to 500000, "encerrado" to 0),
            mapOf("caixaId" to 2, "nome" to "Aparecida", "encerrado" to 1)
        ),
        // Colunas da v16 (tipoPadrao, caixaPadraoId) e da v17 em diante (tipo, caixaId)
        "categorias_financeiras" to listOf(
            mapOf(
                "categoriaId" to 1, "nome" to "Venda doces", "ativa" to 1,
                "tipoPadrao" to "ENTRADA", "caixaPadraoId" to null, "tipo" to "ENTRADA", "caixaId" to 1
            ),
            mapOf(
                "categoriaId" to 2, "nome" to "Ônibus", "ativa" to 0,
                "tipoPadrao" to "SAIDA", "caixaPadraoId" to 2, "tipo" to "SAIDA", "caixaId" to 2
            )
        ),
        "movimentacoes" to listOf(
            movimentacao(1, "ENTRADA", 15000, categoria = 1, caixa = 1, "inscricaoId" to 1),
            movimentacao(2, "SAIDA", 9990, categoria = 2, caixa = 2),
            movimentacao(3, "ENTRADA", 2500, categoria = null, caixa = null),
            movimentacao(4, "SAIDA", 100, categoria = null, caixa = 1, "transferenciaId" to "t1"),
            movimentacao(5, "ENTRADA", 100, categoria = null, caixa = 2, "transferenciaId" to "t1"),
            movimentacao(
                6, "SAIDA", 777, categoria = 2, caixa = 2,
                "canceladaEm" to "2026-12-02T10:00:00", "motivoCancelamento" to "valor errado"
            )
        ),
        "eventos" to listOf(
            mapOf(
                "eventoId" to 1, "nome" to "Retiro", "tipo" to "RETIRO", "dataInicio" to "2027-06-26", "local" to "Salão",
                "valorCentavos" to 15000, "caixaId" to 1, "quantidadeOnibus" to 2, "lugaresPorOnibus" to 40, "encerrado" to 0
            )
        ),
        "externos" to listOf(mapOf("externoId" to 1, "nome" to "Ana", "celular" to "11900001111", "restricaoAlimentar" to "leite")),
        "inscricoes" to listOf(
            inscricao(1, "CRISMANDO", "crismandoId" to 12, "onibus" to 1, "presente" to 1),
            inscricao(2, "COLABORADOR", "colaboradorId" to 4, "valorCombinadoCentavos" to 5000),
            inscricao(3, "EXTERNO", "externoId" to 1, "desistiu" to 1)
        )
    )

    private fun movimentacao(id: Int, tipo: String, centavos: Long, categoria: Int?, caixa: Int?, vararg outros: Pair<String, Any?>) =
        mapOf<String, Any?>(
            "movimentacaoId" to id, "tipo" to tipo, "valorCentavos" to centavos, "categoriaId" to categoria, "caixaId" to caixa,
            "data" to "2026-12-01", "contaId" to 1, "descricao" to "Lançamento $id", "observacao" to "Pix",
            "atualizadaEm" to "2026-12-01T09:00:00"
        ) + outros

    private fun inscricao(id: Int, tipo: String, vararg outros: Pair<String, Any?>) = mapOf<String, Any?>(
        "inscricaoId" to id, "eventoId" to 1, "tipo" to tipo, "desistiu" to 0, "presente" to 0, "inscritoEm" to "2026-12-01T09:00:00"
    ) + outros

    @After
    fun tearDown() {
        context.deleteDatabase(NOME)
    }

    private class Resultado(val antes: Linhas, val depois: Linhas, val dados: DadosBackup, val referenciasQuebradas: Int)

    /** Cria o banco na [versao], grava [linhas] e abre com o Room, que migra e confere o esquema. */
    private fun migrarDesde(versao: Int, linhas: Linhas = this.linhas): Resultado {
        val antigo = BancoAntigo(context, NOME, versao)
        val antes = antigo.inserir(linhas)
        antigo.fechar()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, NOME)
            .addMigrations(*MIGRACOES)
            .allowMainThreadQueries()
            .build()
        val dados = try {
            room.backupDao().lerTudo()
        } finally {
            room.close()
        }

        return SQLiteDatabase.openDatabase(context.getDatabasePath(NOME).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            assertEquals(VERSAO_BANCO, db.version)
            val quebradas = db.rawQuery("PRAGMA foreign_key_check", null).use { it.count }
            Resultado(antes, BancoAntigo.lerTudo(db), dados, quebradas)
        }
    }

    /** Toda linha antiga continua lá, com os mesmos valores nas colunas que ainda existem. */
    private fun conferirQueNadaSumiu(
        r: Resultado,
        tabelas: Set<String> = r.antes.keys,
        colunasQueMudam: Map<String, Set<String>> = emptyMap()
    ) {
        tabelas.forEach { tabela ->
            val depois = r.depois.getValue(tabela)
            val antes = r.antes.getValue(tabela)
            assertTrue("$tabela sem dados no teste", antes.isNotEmpty())
            val colunas = antes.first().keys.intersect(depois.first().keys) - colunasQueMudam[tabela].orEmpty()
            assertEquals(
                tabela,
                antes.map { it.filterKeys(colunas::contains) }.toSet(),
                depois.map { it.filterKeys(colunas::contains) }.toSet()
            )
            assertEquals("quantidade em $tabela", antes.size, depois.size)
        }
        assertEquals("referências quebradas", 0, r.referenciasQuebradas)
    }

    @Test
    fun da11_ligaOsVendedoresAosColaboradoresSemPerderRifas() {
        val r = migrarDesde(
            11,
            linhas + ("vendedores" to listOf(
                mapOf("vendedorId" to 12, "tipo" to "CRISMANDO"),
                mapOf("vendedorId" to -4, "tipo" to "COLABORADOR", "nomeExterno" to " Carla "),
                mapOf("vendedorId" to 987654321L, "tipo" to "EXTERNO", "nomeExterno" to "Pedro")
            ))
        )

        conferirQueNadaSumiu(r, colunasQueMudam = mapOf("vendedores" to setOf("nomeExterno")))
        val carla = r.dados.colaboradores.single()
        assertEquals("Carla", carla.nome)
        val vendedores = r.dados.vendedores.associateBy { it.vendedorId }
        assertEquals(carla.colaboradorId, vendedores.getValue(-4L).colaboradorId)
        assertEquals("Pedro", vendedores.getValue(987654321L).nomeExterno)
        assertEquals(TipoVendedor.CRISMANDO, vendedores.getValue(12L).tipo)
    }

    @Test
    fun da12_nadaSome() = conferirQueNadaSumiu(migrarDesde(12))

    @Test
    fun da13_nadaSome() = conferirQueNadaSumiu(migrarDesde(13))

    @Test
    fun da14_nadaSome() = conferirQueNadaSumiu(migrarDesde(14))

    @Test
    fun da15_nadaSomeECriaAsContasIniciais() {
        val r = migrarDesde(15)

        conferirQueNadaSumiu(r)
        assertEquals(CONTAS_INICIAIS, r.dados.financeiro!!.contas.map { it.nome })
    }

    @Test
    fun da16_separaCategoriasPorCaixaSemMudarOsLancamentos() {
        val comUsoNosDoisCaixas = linhas + ("movimentacoes" to linhas.getValue("movimentacoes") +
            movimentacao(7, "ENTRADA", 333, categoria = 1, caixa = 2))

        val r = migrarDesde(16, comUsoNosDoisCaixas)

        // O destino das categorias muda de propósito; valores, contas, caixas e datas não
        conferirQueNadaSumiu(
            r,
            tabelas = r.antes.keys - "categorias_financeiras",
            colunasQueMudam = mapOf("movimentacoes" to setOf("categoriaId"))
        )
        val financeiro = r.dados.financeiro!!
        val categorias = financeiro.categorias.associateBy { it.categoriaId }
        val nomesAntes = mapOf(1L to "Venda doces", 2L to "Ônibus", 6L to "Ônibus", 7L to "Venda doces")
        financeiro.movimentacoes.forEach { m ->
            val categoria = m.categoriaId?.let(categorias::getValue)
            assertEquals("nome da categoria do lançamento ${m.movimentacaoId}", nomesAntes[m.movimentacaoId], categoria?.nome)
            if (categoria != null) {
                assertEquals(m.caixaId, categoria.caixaId)
                assertEquals(m.tipo, categoria.tipo)
            }
        }
        assertEquals(3, categorias.size)
    }

    @Test
    fun da17_recriaOsLancamentosIguais() {
        val r = migrarDesde(17)

        conferirQueNadaSumiu(r)
        val lancamentos = r.dados.financeiro!!.movimentacoes.associateBy { it.movimentacaoId }
        assertEquals("valor errado", lancamentos.getValue(6).motivoCancelamento)
        assertEquals(TipoMovimentacao.ENTRADA, lancamentos.getValue(1).tipo)
        assertNull(lancamentos.getValue(1).inscricaoId)
    }

    @Test
    fun da18_inscritosComecamSemPresenca() {
        val r = migrarDesde(18)

        conferirQueNadaSumiu(r)
        assertEquals(listOf(false, false, false), r.dados.eventos!!.inscricoes.map { it.presente })
    }

    @Test
    fun versaoAtual_abreSemMigrar() = conferirQueNadaSumiu(migrarDesde(VERSAO_BANCO))

    private companion object {
        const val NOME = "migracao_teste.db"
    }
}
