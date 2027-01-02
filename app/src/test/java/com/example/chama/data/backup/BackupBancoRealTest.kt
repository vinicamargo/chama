package com.example.chama.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.chama.data.AppDatabase
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Genero
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.data.entity.Vendedor
import com.example.chama.ui.BackupViewModel
import com.example.chama.utils.TipoVendedor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Exporta e importa o backup com um banco SQLite de verdade, pelo mesmo caminho da tela de Configurações. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupBancoRealTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var banco: AppDatabase

    private val dados = DadosBackup(
        crismandos = listOf(
            Crismando(
                crismandoId = 12, nome = "José \"Zé\" D'Ávila, Jr.", dataNascimento = "2010-05-03", cpf = "12345678901",
                celular = "11912345678", genero = Genero.MASCULINO, endereco = "Rua A, 10\nApto 3", nomeMae = "Mãe",
                isBatizado = true, batizadoNaDiocese = false, paroquiaBatismo = "Paróquia X", certidaoBatismoEntregue = true,
                temPrimeiraComunhao = true, rg = "111", restricaoAlimentar = "glúten", necessidadesEspeciais = "rampa"
            ),
            Crismando(crismandoId = 13, nome = "Maria")
        ),
        presencas = listOf(
            Presenca(12, "2026-03-15", StatusPresenca.PRESENTE),
            Presenca(13, "2026-03-15", StatusPresenca.JUSTIFICADO)
        ),
        colaboradores = listOf(Colaborador(colaboradorId = 4, nome = "Carla", celular = "11911112222", contatoEmergenciaNome = "Beto")),
        presencasColaboradores = listOf(PresencaColaborador(4, "2026-03-15", StatusPresenca.PRESENTE)),
        vendedores = listOf(
            Vendedor(-4, TipoVendedor.COLABORADOR, colaboradorId = 4),
            Vendedor(12, TipoVendedor.CRISMANDO),
            Vendedor(987654321, TipoVendedor.EXTERNO, nomeExterno = "Pedro", celularExterno = "21987654321")
        ),
        rifas = listOf(
            Rifa(numero = 1, bloco = 1, vendedorId = 12, estaPaga = true, nomeComprador = "Fulano, de Tal"),
            Rifa(numero = 11, bloco = 2, vendedorId = -4),
            Rifa(numero = 21, bloco = 3)
        ),
        devolucoesBloco = listOf(DevolucaoBloco(bloco = 1, vendedorId = 12, data = "2026-12-20")),
        financeiro = DadosFinanceiros(
            contas = listOf(ContaFinanceira(1, "Nubank"), ContaFinanceira(2, "Espécie", ativa = false)),
            caixas = listOf(Caixa(1, "Retiro", metaCentavos = 500_000), Caixa(2, "Aparecida", encerrado = true)),
            categorias = listOf(
                CategoriaFinanceira(1, "Inscrição", TipoMovimentacao.ENTRADA, caixaId = 1),
                CategoriaFinanceira(2, "Ônibus", TipoMovimentacao.SAIDA, caixaId = 2, ativa = false)
            ),
            movimentacoes = listOf(
                movimentacao(1, TipoMovimentacao.ENTRADA, 15_000).copy(caixaId = 1, categoriaId = 1, inscricaoId = 1),
                movimentacao(2, TipoMovimentacao.SAIDA, 100).copy(caixaId = 1, transferenciaId = "t1"),
                movimentacao(3, TipoMovimentacao.ENTRADA, 100).copy(contaId = 2, caixaId = 2, transferenciaId = "t1"),
                movimentacao(4, TipoMovimentacao.SAIDA, 777)
                    .copy(caixaId = 2, categoriaId = 2, canceladaEm = "2026-12-02T10:00:00", motivoCancelamento = "valor errado")
            )
        ),
        eventos = DadosEventos(
            eventos = listOf(
                Evento(
                    eventoId = 1, nome = "Retiro", tipo = TipoEvento.RETIRO, dataInicio = "2027-06-26", local = "Salão",
                    valorCentavos = 15_000, caixaId = 1, quantidadeOnibus = 2, lugaresPorOnibus = 40
                )
            ),
            externos = listOf(Externo(externoId = 1, nome = "Ana", restricaoAlimentar = "leite")),
            inscricoes = listOf(
                Inscricao(1, 1, TipoParticipante.CRISMANDO, crismandoId = 12, onibus = 1, inscritoEm = "2026-12-01T09:00:00", presente = true),
                Inscricao(2, 1, TipoParticipante.COLABORADOR, colaboradorId = 4, valorCombinadoCentavos = 5_000),
                Inscricao(3, 1, TipoParticipante.EXTERNO, externoId = 1, desistiu = true, observacao = "viagem")
            )
        )
    )

    private fun movimentacao(id: Long, tipo: TipoMovimentacao, centavos: Long) = Movimentacao(
        movimentacaoId = id, data = "2026-12-01", tipo = tipo, valorCentavos = centavos, contaId = 1,
        descricao = "Lançamento $id", observacao = "Pix", atualizadaEm = "2026-12-01T09:00:00"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        banco = novoBanco()
    }

    @After
    fun tearDown() {
        banco.close()
        Dispatchers.resetMain()
    }

    private fun novoBanco() = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    private fun importar(zip: File): Pair<Boolean, String> {
        var resultado: Pair<Boolean, String>? = null
        BackupViewModel(banco.backupDao(), dispatcher).importarBackupZip(context, Uri.fromFile(zip)) { sucesso, mensagem ->
            resultado = sucesso to mensagem
        }
        return checkNotNull(resultado) { "a importação não terminou" }
    }

    private fun zip(textos: Map<String, String>): File = File.createTempFile("backup", ".zip", context.cacheDir).also { arquivo ->
        ZipOutputStream(arquivo.outputStream()).use { saida ->
            textos.forEach { (nome, texto) ->
                saida.putNextEntry(ZipEntry(nome))
                saida.write(texto.toByteArray())
                saida.closeEntry()
            }
        }
    }

    private fun arquivosDoBackup(d: DadosBackup = dados) =
        BackupNormalizado.gerarArquivos(d, versaoBanco = 19, versaoApp = "1.1.0", geradoEm = "2026-12-31T10:00:00")

    @Test
    fun exportarEImportarEmOutroBanco_trazTudoIgual() = runBlocking {
        banco.backupDao().substituirTudo(dados)
        assertEquals("o banco de origem não guardou tudo", dados, banco.backupDao().lerTudo())
        val zip = BackupViewModel(banco.backupDao(), dispatcher).exportarBackupCompletoZip(context)
        banco.close()

        // Celular novo, já com outros dados nos mesmos ids
        banco = novoBanco()
        banco.backupDao().substituirTudo(
            DadosBackup(
                crismandos = listOf(Crismando(crismandoId = 12, nome = "Outra pessoa"), Crismando(crismandoId = 99, nome = "Sobra")),
                rifas = listOf(Rifa(numero = 500, bloco = 50)),
                financeiro = DadosFinanceiros(contas = listOf(ContaFinanceira(1, "Outra conta")))
            )
        )

        assertTrue(importar(zip).first)
        assertEquals(dados, banco.backupDao().lerTudo())
    }

    @Test
    fun backupCorrompido_mantemOsDadosAtuais() {
        banco.backupDao().substituirTudo(dados)
        val semNome = arquivosDoBackup().mapValues { (nome, texto) ->
            if (nome == BackupNormalizado.CRISMANDOS) texto.replace("Maria", "") else texto
        }

        assertFalse(importar(zip(semNome)).first)
        assertFalse(importar(zip(arquivosDoBackup() - BackupNormalizado.RIFAS)).first)
        assertEquals(dados, banco.backupDao().lerTudo())
    }

    @Test
    fun erroNoMeioDaRestauracao_desfazTudo() {
        banco.backupDao().substituirTudo(dados)
        // O último passo falha: o lançamento aponta para uma conta que não existe
        val quebrado = dados.copy(
            crismandos = listOf(Crismando(crismandoId = 1, nome = "Novo")),
            financeiro = dados.financeiro!!.copy(movimentacoes = listOf(movimentacao(9, TipoMovimentacao.SAIDA, 1).copy(contaId = 77))),
            eventos = DadosEventos()
        )

        assertThrows(android.database.sqlite.SQLiteConstraintException::class.java) {
            banco.backupDao().substituirTudo(quebrado)
        }
        assertEquals(dados, banco.backupDao().lerTudo())
    }

    @Test
    fun backupSemFinanceiroNemEventos_mantemOsAtuaisLigados() {
        banco.backupDao().substituirTudo(dados)
        // Anterior à v16: tem só pessoas, presenças e rifas
        val antigo = dados.copy(financeiro = null, eventos = null, rifas = listOf(Rifa(numero = 1, bloco = 1, vendedorId = 12)))

        assertTrue(importar(zip(arquivosDoBackup(antigo))).first)

        val depois = banco.backupDao().lerTudo()
        assertEquals(antigo.rifas, depois.rifas)
        assertEquals(dados.financeiro, depois.financeiro)
        assertEquals(dados.eventos, depois.eventos)
    }

    @Test
    fun formatoAntigoSemManifest_trocaATurmaEMantemFinanceiroEEventos() {
        banco.backupDao().substituirTudo(dados)
        val colunas = BackupLegado.COLUNAS_BASE
        val lucas = colunas.map { mapOf("Nome" to "Lucas", "DataNascimento" to "2010-01-01", "BlocosRifa" to "1")[it].orEmpty() }
        val csv = (colunas + "2026-09-20").joinToString(",") + "\n" + (lucas + "•").joinToString(",") + "\n"

        assertTrue(importar(zip(mapOf("dados.csv" to csv))).first)

        val depois = banco.backupDao().lerTudo()
        val novo = depois.crismandos.single()
        assertEquals("Lucas", novo.nome)
        assertEquals(novo.crismandoId, depois.rifas.first { it.bloco == 1 }.vendedorId)
        assertEquals(dados.colaboradores, depois.colaboradores)
        // José saiu da turma e perde a inscrição; Carla e a externa ficam
        assertEquals(dados.eventos!!.inscricoes.drop(1), depois.eventos!!.inscricoes)
        // O pagamento do José continua no caixa, só sem o vínculo com a inscrição
        assertEquals(
            dados.financeiro!!.movimentacoes.map { it.copy(inscricaoId = null) },
            depois.financeiro!!.movimentacoes
        )
    }
}
