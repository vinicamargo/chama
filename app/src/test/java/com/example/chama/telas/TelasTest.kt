package com.example.chama.telas

import android.Manifest
import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.chama.BuildConfig
import com.example.chama.MainActivity
import com.example.chama.data.AppDatabase
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.utils.DateProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Usa o app como uma pessoa usaria: abre a [MainActivity] de verdade, com banco de verdade,
 * toca nos botões e confere o que aparece.
 *
 * Por serem mais lentos, ficam fora da execução padrão dos testes: rodam antes do push
 * (`.githooks/pre-push`) ou com `-PtestesDeTela`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", shadows = [SombraJanela::class])
class TelasTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private lateinit var tela: ActivityScenario<MainActivity>

    @Before
    fun preparar() {
        // Sem isto, o pedido de permissão de notificação cobriria a tela
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // O app agenda trabalhos ao abrir; aqui eles são aceitos, mas não executam
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        esquecerBancoAberto()
    }

    @After
    fun encerrar() {
        if (::tela.isInitialized) tela.close()
        esquecerBancoAberto()
    }

    @Test
    fun menuInicial_abreTodasAsAreasEVolta() {
        abrirApp()
        listOf(
            "Presenças" to "Nenhum crismando encontrado",
            "Painel" to "Painel Gerencial",
            "Financeiro" to "Nenhum lançamento ainda.",
            "Rifas" to "Nenhuma rifa cadastrada",
            "Eventos" to "Nenhum evento cadastrado."
        ).forEach { (area, conteudo) ->
            tocar(hasText(area))
            esperar(hasText(conteudo, substring = true))
            voltar()
            esperar(hasText(FRASE_DA_HOME))
        }
        tocar(hasContentDescription("Configurações"))
        esperar(hasText("Alerta de faltas"))
        voltar()
        esperar(hasText(FRASE_DA_HOME))
    }

    @Test
    fun versaoDoApp_apareceNaTelaInicialENasConfiguracoes() {
        abrirApp()
        esperar(hasText("v${BuildConfig.VERSION_NAME}"))

        tocar(hasContentDescription("Configurações"))
        esperar(hasText("Versão") and hasText(BuildConfig.VERSION_NAME))
    }

    @Test
    fun cadastrarCrismando_apareceNaLista() {
        abrirApp()
        tocar(hasText("Presenças"))
        cadastrarCrismando("Ana Souza")

        esperar(hasText("Crismandos (1)"))
        assertEquals(listOf("Ana Souza"), noBanco { it.crismandoDao().getAllCrismandosStatic().map { c -> c.nome } })
    }

    @Test
    fun fichaDoCrismando_cancelarDescartaOQueFoiDigitado() {
        abrirApp()
        tocar(hasText("Presenças"))
        cadastrarCrismando("Ana Souza")

        tocar(comAcao("Ver detalhes de Ana Souza"))
        tocar(hasText("Editar"))
        esperar(CAMPO_NOME).performTextReplacement("Nome Errado")
        esperar(CAMPO_NOME).assertTextContains("Nome Errado")
        tocar(hasText("Cancelar"))

        tocar(hasText("Editar"))
        esperar(CAMPO_NOME).assertTextContains("Ana Souza")
        assertEquals(listOf("Ana Souza"), noBanco { it.crismandoDao().getAllCrismandosStatic().map { c -> c.nome } })
    }

    @Test
    fun presencaMarcada_continuaMarcadaDepoisDeReabrirOApp() {
        noBanco {
            val id = it.crismandoDao().inserir(Crismando(nome = "Ana Souza"))
            val encontro = DateProvider.dataDeHoje.minusDays(7).toString()
            it.presencaDao().gerarListaPresenca(listOf(Presenca(crismandoId = id, data = encontro, status = StatusPresenca.FALTA)))
        }
        abrirApp()
        tocar(hasText("Presenças"))

        esperar(hasText("Ana Souza")).performTouchInput { doubleClick() }
        esperar(hasText("Ana Souza: ${StatusPresenca.PRESENTE.descricao}"))
        compose.waitUntil(ESPERA) {
            noBanco { it.presencaDao().buscarTodasAsPresencasStatic() }.count { it.status == StatusPresenca.PRESENTE } == 1
        }

        tela.close()
        esquecerBancoAberto()
        abrirApp()
        tocar(hasText("Presenças"))
        tocar(hasContentDescription("Mostrar filtros"))
        tocar(hasText("Todos"))
        esperar(hasText("Presentes (1)"))
    }

    @Test
    fun lancamento_mudaOSaldoEExcluirDevolve() {
        noBanco { it.financeiroDao().inserirCaixa(Caixa(nome = "Retiro")) }
        abrirApp()
        tocar(hasText("Financeiro"))
        esperar(hasText("Nubank  R$ 0,00"))

        tocar(hasContentDescription("Lançar"))
        esperar(hasText("Valor") and hasSetTextAction()).performTextInput("50")
        tocar(hasText("Caixa") and !hasText("Caixas"))
        tocar(hasText("Retiro") and comPapelDeItemDeMenu())
        tocar(hasText("Salvar"))

        esperar(hasText("Nubank  R$ 50,00"))

        tocar(comAcao("Editar lançamento"))
        tocar(hasText("Excluir"))
        esperar(hasText("Motivo") and hasSetTextAction()).performTextInput("Lançado em dobro")
        // O formulário continua atrás do diálogo, com o próprio "Excluir": vale o do diálogo, que vem depois
        tocar(hasText("Excluir"), ultimo = true)

        esperar(hasText("Nubank  R$ 0,00"))
        esperar(hasText("Excluído: Lançado em dobro", substring = true))
    }

    private fun abrirApp() {
        tela = ActivityScenario.launch(MainActivity::class.java)
        esperar(hasText(FRASE_DA_HOME))
    }

    private fun voltar() {
        tela.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    }

    private fun cadastrarCrismando(nome: String) {
        tocar(hasContentDescription("Mais opções"))
        tocar(hasText("Novo crismando"))
        esperar(CAMPO_NOME).performTextInput(nome)
        tocar(hasText("Salvar"))
        esperar(hasText(nome) and !hasSetTextAction())
    }

    /**
     * Espera aparecer na tela algo que atenda a [alvo]. Ignora o que existe mas está fora da vista,
     * como as páginas vizinhas do carrossel da ficha.
     */
    private fun esperar(alvo: SemanticsMatcher, ultimo: Boolean = false): SemanticsNodeInteraction {
        fun visiveis(): List<SemanticsNodeInteraction> {
            val nos = compose.onAllNodes(alvo)
            return nos.fetchSemanticsNodes(atLeastOneRootRequired = false).indices
                .map { nos[it] }
                .filter { it.isDisplayed() }
        }
        try {
            compose.waitUntil(ESPERA) { visiveis().isNotEmpty() }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("Não apareceu: ${alvo.description}\nNa tela: ${textosNaTela()}", e)
        }
        return visiveis().let { if (ultimo) it.last() else it.first() }
    }

    private fun tocar(alvo: SemanticsMatcher, ultimo: Boolean = false) {
        esperar(alvo, ultimo).performClick()
    }

    private fun textosNaTela(): List<String> =
        compose.onAllNodes(SemanticsMatcher("qualquer") { true }).fetchSemanticsNodes().flatMap { no ->
            no.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } +
                no.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        }

    private fun comAcao(rotulo: String) = SemanticsMatcher("ação \"$rotulo\"") {
        it.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == rotulo
    }

    /** Item de um menu aberto, para não confundir com o mesmo texto na tela de trás. */
    private fun comPapelDeItemDeMenu() = SemanticsMatcher("dentro de um menu") {
        generateSequence(it) { no -> no.parent }.any { no ->
            no.config.contains(SemanticsProperties.IsPopup)
        }
    }

    private fun <T> noBanco(ler: (AppDatabase) -> T): T = runBlocking {
        withContext(Dispatchers.IO) { ler(AppDatabase.getDatabase(app)) }
    }

    /** Fecha o banco do teste e limpa a instância única, como acontece quando o processo do app morre. */
    private fun esquecerBancoAberto() {
        val instancia = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (instancia.get(null) as AppDatabase?)?.close()
        instancia.set(null, null)
    }

    private companion object {
        const val ESPERA = 10_000L
        const val FRASE_DA_HOME = "Gerenciador da catequese de crisma"
        val CAMPO_NOME = hasText("Nome completo *") and hasSetTextAction()
    }
}
