package com.example.chama

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.chama.data.AppDatabase
import com.example.chama.ui.BackupViewModel
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.RifasViewModel
import com.example.chama.ui.backupViewModelFactory
import com.example.chama.ui.rifasViewModelFactory
import com.example.chama.ui.mainViewModelFactory
import com.example.chama.ui.FinanceiroViewModel
import com.example.chama.ui.financeiroViewModelFactory
import com.example.chama.ui.EventosViewModel
import com.example.chama.ui.eventosViewModelFactory
import com.example.chama.ui.screens.TelaEvento
import com.example.chama.ui.screens.TelaCadastrosFinanceiros
import com.example.chama.ui.screens.TelaCaixa
import com.example.chama.ui.screens.TelaFinanceiro
import com.example.chama.ui.screens.TelaGestaoEventos
import com.example.chama.ui.screens.TelaListasPresencas
import com.example.chama.ui.screens.TelaPainelGerencial
import com.example.chama.ui.screens.TelaPrincipal
import com.example.chama.ui.screens.TelaRifas
import com.example.chama.ui.screens.TelaConfiguracoes
import com.example.chama.data.PreferenciasApp
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.domain.rifas.FiltroDevolucao
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.chama.ui.theme.CHAMATheme
import com.example.chama.utils.BackupAgendador
import com.example.chama.utils.agendadores.NotificacaoAgendador
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private var crismandoIdDestino by mutableStateOf<Long?>(null)
    private var abrirPainelPorNotificacao by mutableStateOf(false)

    // Obtido do ViewModelStore: a mesma instância sobrevive à rotação da tela
    private val viewModel: MainViewModel by viewModels {
        mainViewModelFactory(AppDatabase.getDatabase(applicationContext))
    }

    private val rifasViewModel: RifasViewModel by viewModels {
        rifasViewModelFactory(AppDatabase.getDatabase(applicationContext))
    }

    private val backupViewModel: BackupViewModel by viewModels {
        backupViewModelFactory(AppDatabase.getDatabase(applicationContext))
    }

    private val financeiroViewModel: FinanceiroViewModel by viewModels {
        financeiroViewModelFactory(AppDatabase.getDatabase(applicationContext))
    }

    private val eventosViewModel: EventosViewModel by viewModels {
        eventosViewModelFactory(AppDatabase.getDatabase(applicationContext))
    }

    // Preferências da tela de Configurações (fora do banco e do backup)
    private val preferencias by lazy {
        PreferenciasApp.de(getSharedPreferences("chama_preferencias", MODE_PRIVATE))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Criados já na Home, para as listas estarem carregadas quando a tela delas abrir
        val _ = listOf(viewModel, rifasViewModel)

        NotificacaoAgendador.agendarProximaExecucao(this)
        BackupAgendador.agendarProximaExecucao(this)
        processarIntentNotificacao(intent)

        setContent {
            CHAMATheme {
                val context = LocalContext.current

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!hasPermission) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val limiteFaltasAlerta by preferencias.limiteFaltasAlerta.collectAsStateWithLifecycle()

                    LaunchedEffect(abrirPainelPorNotificacao) {
                        if (abrirPainelPorNotificacao) {
                            navController.navigate(Tela.PainelGerencial.rota)
                            abrirPainelPorNotificacao = false
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Tela.Home.rota,
                        enterTransition = { fadeIn(animationSpec = tween(200)) },
                        exitTransition = { fadeOut(animationSpec = tween(200)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                        popExitTransition = { fadeOut(animationSpec = tween(200)) },
                        // O gesto de voltar tem transição própria; o padrão encolhe a tela que sai
                        predictivePopEnterTransition = { fadeIn(animationSpec = tween(200)) },
                        predictivePopExitTransition = { fadeOut(animationSpec = tween(200)) }
                    ) {
                        composable(Tela.Home.rota) {
                            TelaPrincipal(
                                onIrParaLista = { navController.navigate(Tela.ListaPresenca.rota) },
                                onIrParaPainelGerencial = { navController.navigate(Tela.PainelGerencial.rota) },
                                onIrParaFinanceiro = { navController.navigate(Tela.Financeiro.rota) },
                                onIrParaRifas = { navController.navigate(Tela.Rifas.comFiltros()) },
                                onIrParaGestaoEventos = { navController.navigate(Tela.GestaoEventos.rota) },
                                onIrParaConfiguracoes = { navController.navigate(Tela.Configuracoes.rota) }
                            )
                        }
                        composable(Tela.ListaPresenca.rota) {
                            TelaListasPresencas(viewModel = viewModel, rifasViewModel = rifasViewModel)
                        }
                        composable(Tela.PainelGerencial.rota) {
                            TelaPainelGerencial(
                                viewModel = viewModel,
                                rifasViewModel = rifasViewModel,
                                crismandoIdInicial = crismandoIdDestino,
                                limiteFaltasAlerta = limiteFaltasAlerta,
                                onVoltar = {
                                    crismandoIdDestino = null
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable(
                            route = Tela.Rifas.rota,
                            arguments = listOf(
                                navArgument(Tela.Rifas.ARG_STATUS) { type = NavType.StringType; nullable = true },
                                navArgument(Tela.Rifas.ARG_DEVOLUCAO) { type = NavType.StringType; nullable = true }
                            )
                        ) { entrada ->
                            val args = entrada.arguments
                            TelaRifas(
                                viewModel = rifasViewModel,
                                filtroStatusInicial = args?.getString(Tela.Rifas.ARG_STATUS)
                                    ?.let { nome -> StatusBloco.entries.find { it.name == nome } },
                                filtroDevolucaoInicial = args?.getString(Tela.Rifas.ARG_DEVOLUCAO)
                                    ?.let { nome -> FiltroDevolucao.entries.find { it.name == nome } }
                            )
                        }
                        composable(Tela.Configuracoes.rota) {
                            TelaConfiguracoes(
                                viewModel = backupViewModel,
                                preferencias = preferencias,
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                        composable(Tela.Financeiro.rota) {
                            TelaFinanceiro(
                                viewModel = financeiroViewModel,
                                rifasViewModel = rifasViewModel,
                                onIrParaRifas = { status, devolucao ->
                                    navController.navigate(Tela.Rifas.comFiltros(status, devolucao))
                                },
                                onIrParaCadastros = { navController.navigate(Tela.CadastrosFinanceiros.rota) },
                                onAbrirCaixa = { navController.navigate(Tela.Caixa.de(it)) },
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                        composable(Tela.CadastrosFinanceiros.rota) {
                            TelaCadastrosFinanceiros(
                                viewModel = financeiroViewModel,
                                hoje = viewModel.dataDeHoje,
                                onAbrirCaixa = { navController.navigate(Tela.Caixa.de(it)) },
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Tela.Caixa.rota,
                            arguments = listOf(navArgument(Tela.Caixa.ARG_CAIXA) { type = NavType.LongType })
                        ) { entrada ->
                            TelaCaixa(
                                viewModel = financeiroViewModel,
                                caixaId = entrada.arguments?.getLong(Tela.Caixa.ARG_CAIXA) ?: 0L,
                                hoje = viewModel.dataDeHoje,
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                        composable(Tela.GestaoEventos.rota) {
                            TelaGestaoEventos(
                                viewModel = eventosViewModel,
                                hoje = viewModel.dataDeHoje,
                                onAbrirEvento = { navController.navigate(Tela.Evento.de(it)) },
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Tela.Evento.rota,
                            arguments = listOf(navArgument(Tela.Evento.ARG_EVENTO) { type = NavType.LongType })
                        ) { entrada ->
                            TelaEvento(
                                viewModel = eventosViewModel,
                                mainViewModel = viewModel,
                                eventoId = entrada.arguments?.getLong(Tela.Evento.ARG_EVENTO) ?: 0L,
                                hoje = viewModel.dataDeHoje,
                                onVoltar = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        processarIntentNotificacao(intent)
    }

    private fun processarIntentNotificacao(intent: Intent?) {
        if (intent?.getBooleanExtra("abrir_painel_gerencial", false) == true) {
            val id = intent.getLongExtra("crismando_detalhes_id", -1L)
            crismandoIdDestino = if (id != -1L) id else null
            abrirPainelPorNotificacao = true
        }
    }
}

sealed class Tela(val rota: String) {
    object Home : Tela("home")
    object ListaPresenca : Tela("listaPresenca")
    object PainelGerencial : Tela("painelGerencial")
    /** Filtros opcionais na rota, usados pelos atalhos da aba Rifas do Financeiro. */
    object Rifas : Tela("rifas?status={status}&devolucao={devolucao}") {
        const val ARG_STATUS = "status"
        const val ARG_DEVOLUCAO = "devolucao"

        fun comFiltros(status: StatusBloco? = null, devolucao: FiltroDevolucao? = null): String {
            val params = listOfNotNull(
                status?.let { "$ARG_STATUS=${it.name}" },
                devolucao?.let { "$ARG_DEVOLUCAO=${it.name}" }
            )
            return if (params.isEmpty()) "rifas" else "rifas?" + params.joinToString("&")
        }
    }
    object GestaoEventos : Tela("gestaoEventos")
    object Evento : Tela("evento/{eventoId}") {
        const val ARG_EVENTO = "eventoId"
        fun de(eventoId: Long) = "evento/$eventoId"
    }
    object Configuracoes : Tela("configuracoes")
    object Financeiro : Tela("financeiro")
    object CadastrosFinanceiros : Tela("cadastrosFinanceiros")
    object Caixa : Tela("caixa/{caixaId}") {
        const val ARG_CAIXA = "caixaId"
        fun de(caixaId: Long) = "caixa/$caixaId"
    }
}
