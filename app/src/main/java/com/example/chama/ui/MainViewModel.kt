package com.example.chama.ui

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chama.domain.presencas.FiltroPresenca
import com.example.chama.data.entity.Crismando
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.Vendedor
import com.example.chama.utils.TipoVendedor
import com.example.chama.utils.removerAcentos
import com.example.chama.data.dao.PresencaDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.backup.Csv
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.utils.ModoPresenca
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.utils.DateProvider
import com.example.chama.utils.GeneroUtils
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.PdfFichasGenerator
import com.example.chama.data.backup.INDICE_INICIO_DATAS_CSV
import com.example.chama.data.backup.blocosDaLinhaCsv
import com.example.chama.data.backup.crismandoDaLinhaCsv
import com.example.chama.data.backup.datasDoCabecalhoCsv
import com.example.chama.data.backup.gerarRifas
import com.example.chama.data.backup.rifasPagasDaLinhaCsv
import com.example.chama.data.backup.statusDaSiglaCsv
import com.example.chama.domain.presencas.filtrarPorNomeEPresenca
import com.example.chama.domain.rifas.RIFAS_POR_BLOCO
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Crismandos, colaboradores e presenças. Rifas e backup têm os seus próprios ViewModels. */
class MainViewModel(
    private val crismandoDao: CrismandoDao,
    private val presencaDao: PresencaDao,
    private val vendedorDao: VendedorDao,
    private val rifaDao: RifaDao,
    private val colaboradorDao: ColaboradorDao,
    private val presencaColaboradorDao: PresencaColaboradorDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val dataDeHoje: LocalDate = DateProvider.dataDeHoje

    val diaSelecionado = MutableStateFlow("")

    val diasComChamada: StateFlow<List<String>> = presencaDao.buscarDiasComPresencas()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            diasComChamada.collect { dias ->
                if (dias.isNotEmpty()) {
                    val ultimoDomingo = dataDeHoje
                        .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                        .toString()

                    val diasOrdenados = dias.sorted()

                    if (diaSelecionado.value.isBlank() || diaSelecionado.value !in dias) {
                        diaSelecionado.value = if (dias.contains(ultimoDomingo)) {
                            ultimoDomingo
                        } else {
                            // Sem chamada no último domingo (feriado, recesso): abre no encontro
                            // mais recente até hoje, e não no primeiro do ano.
                            diasOrdenados.lastOrNull { it <= dataDeHoje.toString() }
                                ?: diasOrdenados.first()
                        }
                    }
                }
            }
        }
    }

    var filtroNomeSelecionado = mutableStateOf("")
        private set

    var filtroPresencaSelecionado = mutableStateOf(FiltroPresenca.TODOS)
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    val presencasDoDia: StateFlow<List<Presenca>> = diaSelecionado
        .flatMapLatest { data ->
            presencaDao.buscarPresencasPorData(data)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listaCrismandosOriginal: StateFlow<List<Crismando>> = crismandoDao.getAllCrismandos()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val listaCrismandosFiltrada: StateFlow<List<Crismando>> = combine(
        listaCrismandosOriginal,
        snapshotFlow { filtroNomeSelecionado.value },
        snapshotFlow { filtroPresencaSelecionado.value },
        presencasDoDia
    ) { original, busca, filtro, presencas ->
        val porNome = if (busca.isBlank()) original else {
            original.filter {
                val nomeLimpo = it.nome.removerAcentos()
                val buscaLimpa = busca.removerAcentos()

                nomeLimpo.contains(buscaLimpa, ignoreCase = true)
            }
        }
        when (filtro) {
            FiltroPresenca.TODOS -> porNome
            FiltroPresenca.PRESENTES -> porNome.filter { c ->
                presencas.any { it.crismandoId == c.crismandoId && it.status != StatusPresenca.FALTA }
            }
            FiltroPresenca.AUSENTES -> porNome.filter { c ->
                val p = presencas.find { it.crismandoId == c.crismandoId }
                p == null || p.status == StatusPresenca.FALTA
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var crismandoSelecionado = mutableStateOf<Crismando?>(null)
        private set

    val totalPresentes: StateFlow<Int> = combine(
        listaCrismandosOriginal,
        presencasDoDia
    ) { crismandos, presencas ->
        crismandos.count { c ->
            presencas.any { p -> p.crismandoId == c.crismandoId && p.status != StatusPresenca.FALTA }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalAusentes: StateFlow<Int> = combine(
        listaCrismandosOriginal,
        totalPresentes
    ) { todos, presentes ->
        todos.size - presentes
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val listaColaboradores: StateFlow<List<Colaborador>> = colaboradorDao.getAllColaboradores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // region Presença de colaboradores

    /** Lista exibida na tela de presenças: crismandos ou colaboradores. */
    var modoPresenca = mutableStateOf(ModoPresenca.CRISMANDOS)
        private set

    fun alterarModoPresenca(modo: ModoPresenca) {
        if (modoPresenca.value == modo) return
        modoPresenca.value = modo
        filtroNomeSelecionado.value = ""
        crismandoSelecionado.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val presencasColaboradoresDoDia: StateFlow<List<PresencaColaborador>> = diaSelecionado
        .flatMapLatest { data -> presencaColaboradorDao.buscarPorData(data) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todasPresencasColaboradores: StateFlow<List<PresencaColaborador>> = presencaColaboradorDao.buscarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listaColaboradoresFiltrada: StateFlow<List<Colaborador>> = combine(
        listaColaboradores,
        snapshotFlow { filtroNomeSelecionado.value },
        snapshotFlow { filtroPresencaSelecionado.value },
        presencasColaboradoresDoDia
    ) { colaboradores, busca, filtro, presencas ->
        val statusPorId = presencas.associate { it.colaboradorId to it.status }
        filtrarPorNomeEPresenca(
            lista = colaboradores,
            nome = { it.nome },
            status = { statusPorId[it.colaboradorId] ?: StatusPresenca.FALTA },
            busca = busca,
            filtro = filtro
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalPresentesColaboradores: StateFlow<Int> = combine(
        listaColaboradores,
        presencasColaboradoresDoDia
    ) { colaboradores, presencas ->
        val ids = colaboradores.map { it.colaboradorId }.toSet()
        presencas.count { it.colaboradorId in ids && it.status != StatusPresenca.FALTA }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun definirStatusPresencaColaborador(colaboradorId: Long, data: String, novoStatus: StatusPresenca) {
        if (data.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            presencaColaboradorDao.definir(PresencaColaborador(colaboradorId, data, novoStatus))
        }
    }

    // endregion

    /**
     * Cadastra o crismando. CPF repetido não altera o registro existente:
     * nada é salvo e [onErro] recebe a mensagem para o formulário.
     */
    fun registrarCrismando(
        crismando: Crismando,
        onSucesso: () -> Unit = {},
        onErro: (String) -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            val normalizado = crismando.copy(cpf = normalizarCpf(crismando.cpf))
            val crismandoComGenero = if (normalizado.genero == null) {
                normalizado.copy(genero = GeneroUtils.inferirGenero(normalizado.nome))
            } else {
                normalizado
            }

            val novoId = try {
                crismandoDao.inserir(crismandoComGenero)
            } catch (e: SQLiteConstraintException) {
                val mensagem = mensagemCpfDuplicado(crismandoComGenero.cpf)
                withContext(Dispatchers.Main) { onErro(mensagem) }
                return@launch
            }

            vendedorDao.inserirVendedor(
                Vendedor(
                    vendedorId = novoId,
                    tipo = TipoVendedor.CRISMANDO
                )
            )

            val todosDiasCrisma = diasComChamada.value
            val listaPresencaInicial = todosDiasCrisma.map { data ->
                Presenca(
                    crismandoId = novoId,
                    data = data,
                    status = StatusPresenca.FALTA
                )
            }
            presencaDao.gerarListaPresenca(listaPresencaInicial)
            withContext(Dispatchers.Main) { onSucesso() }
        }
    }

    /** CPF só com dígitos; vazio vira null (o índice único não compara nulls, mas compararia ""). */
    private fun normalizarCpf(cpf: String?): String? = cpf?.filter { it.isDigit() }?.ifBlank { null }

    /** Mensagem para CPF repetido, com o nome de quem já usa o CPF quando for possível encontrá-lo. */
    private fun mensagemCpfDuplicado(cpf: String?): String {
        val nomeExistente = cpf?.let { runCatching { crismandoDao.buscarPorCpf(it) }.getOrNull()?.nome }
        return if (nomeExistente.isNullOrBlank()) "Já existe um crismando com este CPF"
        else "Já existe um crismando com este CPF: $nomeExistente"
    }

    fun alterarFiltroNome(novoTexto: String) {
        filtroNomeSelecionado.value = novoTexto
        crismandoSelecionado.value = null
    }

    fun alterarFiltroPresenca(novoFiltro: FiltroPresenca) {
        filtroPresencaSelecionado.value = novoFiltro
    }

    fun alterarData(novaData: String) {
        diaSelecionado.value = novaData
    }

    fun selecionarCrismando(crismando: Crismando?) {
        crismandoSelecionado.value = if (crismandoSelecionado.value?.crismandoId == crismando?.crismandoId)
            null else crismando
    }

    fun definirStatusPresenca(id: Long, data: String, novoStatus: StatusPresenca) {
        viewModelScope.launch(ioDispatcher) {
            presencaDao.atualizarPresenca(id, data, novoStatus)
        }
    }

    val todasPresencas: StateFlow<List<Presenca>> = presencaDao.buscarTodasAsPresencas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun obterTodasPresencasAtualizadas(): List<Presenca> {
        return withContext(ioDispatcher) {
            presencaDao.buscarTodasAsPresencasStatic()
        }
    }

    /** Cria (colaboradorId 0) ou atualiza o colaborador. Um colaborador novo já vira vendedor. */
    fun salvarColaborador(colaborador: Colaborador) {
        val normalizado = colaborador.copy(
            nome = NormalizacaoUtils.normalizarNome(colaborador.nome),
            celular = colaborador.celular?.let { NormalizacaoUtils.normalizarTelefone(it) }?.ifBlank { null },
            email = colaborador.email?.trim()?.lowercase()?.ifBlank { null }
        )
        if (normalizado.nome.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            if (normalizado.colaboradorId == 0L) {
                inserirColaboradorComVendedor(normalizado)
            } else {
                colaboradorDao.atualizar(normalizado)
            }
        }
    }

    /** Remove o colaborador; os blocos dele voltam a ficar livres, mantendo os pagamentos. */
    fun excluirColaborador(colaborador: Colaborador) {
        viewModelScope.launch(ioDispatcher) {
            rifaDao.desvincularRifasDoVendedor(colaborador.vendedorId)
            rifaDao.limparDevolucoesInvalidas()
            colaboradorDao.deletar(colaborador.colaboradorId)
        }
    }

    private fun inserirColaboradorComVendedor(colaborador: Colaborador): Long {
        val novoId = colaboradorDao.inserir(colaborador.copy(colaboradorId = 0))
        vendedorDao.inserirVendedor(
            Vendedor(
                vendedorId = Colaborador.vendedorIdDoColaborador(novoId),
                tipo = TipoVendedor.COLABORADOR,
                colaboradorId = novoId
            )
        )
        return novoId
    }

    /** Atualiza o crismando. CPF de outro crismando não derruba o app: nada muda e [onErro] recebe a mensagem. */
    fun atualizarCrismando(
        crismando: Crismando,
        onSucesso: () -> Unit = {},
        onErro: (String) -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            val normalizado = crismando.copy(cpf = normalizarCpf(crismando.cpf))
            try {
                crismandoDao.atualizar(normalizado)
            } catch (e: SQLiteConstraintException) {
                val mensagem = mensagemCpfDuplicado(normalizado.cpf)
                withContext(Dispatchers.Main) { onErro(mensagem) }
                return@launch
            }
            withContext(Dispatchers.Main) { onSucesso() }
        }
    }

    fun excluirCrismando(crismandoId: Long) {
        viewModelScope.launch(ioDispatcher) {
            rifaDao.desvincularRifasDoVendedor(crismandoId)
            rifaDao.limparDevolucoesInvalidas()
            presencaDao.deletarPresencasPorCrismando(crismandoId)
            vendedorDao.deletarVendedorPorId(crismandoId)
            crismandoDao.deletarCrismando(crismandoId)
        }
    }

    fun importarNovoCrismandoCsv(
        context: Context,
        uri: Uri,
        onSucesso: (Long) -> Unit = {},
        onError: (Exception) -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            var cpfImportado: String? = null
            try {
                val linhas = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader().readLines().filter { it.isNotBlank() }
                } ?: emptyList()

                if (linhas.size <= 1) return@launch

                val cabecalho = Csv.lerLinha(linhas[0])
                val colunas = Csv.lerLinha(linhas[1]) // Processa o único registro novo

                val crismando = crismandoDaLinhaCsv(colunas)?.copy(fotoUrl = "") ?: return@launch
                cpfImportado = crismando.cpf
                val blocosDoCrismando = blocosDaLinhaCsv(colunas)

                // Cria as rifas que faltarem até o maior bloco do novo crismando
                val maiorBlocoNecessario = blocosDoCrismando.maxOrNull() ?: 0
                if (maiorBlocoNecessario > 0) {
                    val maiorRifaAtual = rifaDao.getMaiorNumeroRifa() ?: 0
                    val totalRifasNecessarias = maiorBlocoNecessario * RIFAS_POR_BLOCO
                    if (totalRifasNecessarias > maiorRifaAtual) {
                        rifaDao.inserirRifas(gerarRifas(maiorRifaAtual + 1, totalRifasNecessarias))
                    }
                }

                val novoId = inserirCrismandoImportado(
                    crismando,
                    blocosDoCrismando,
                    rifasPagasDaLinhaCsv(cabecalho, colunas)
                )

                val datasCsv = datasDoCabecalhoCsv(cabecalho)
                val presencasCsv = colunas.drop(INDICE_INICIO_DATAS_CSV)
                val mapaPresencasImportadas = datasCsv.mapIndexed { i, dataIso ->
                    dataIso to statusDaSiglaCsv(presencasCsv.getOrNull(i))
                }.toMap()

                val listaPresencasFinal = diasComChamada.value.map { dataIso ->
                    Presenca(
                        crismandoId = novoId,
                        data = dataIso,
                        status = mapaPresencasImportadas[dataIso] ?: StatusPresenca.FALTA
                    )
                }

                if (listaPresencasFinal.isNotEmpty()) {
                    presencaDao.gerarListaPresenca(listaPresencasFinal)
                }

                withContext(Dispatchers.Main) { onSucesso(novoId) }

            } catch (e: SQLiteConstraintException) {
                // CPF já cadastrado: o crismando existente fica como está
                val mensagem = mensagemCpfDuplicado(cpfImportado)
                withContext(Dispatchers.Main) { onError(IllegalStateException(mensagem, e)) }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { onError(e) }
            }
        }
    }

    /**
     * Insere o crismando, registra-o como vendedor, vincula os blocos de rifa e marca como pagas
     * as rifas informadas (apenas as que pertencem aos blocos dele).
     */
    private fun inserirCrismandoImportado(
        crismando: Crismando,
        blocos: List<Int>,
        rifasPagas: List<Int> = emptyList()
    ): Long {
        val novoId = crismandoDao.inserir(crismando)
        vendedorDao.inserirVendedor(Vendedor(vendedorId = novoId, tipo = TipoVendedor.CRISMANDO))
        vincularBlocosEPagamentos(novoId, blocos, rifasPagas)
        return novoId
    }

    /** Vincula os blocos ao vendedor e marca como pagas as rifas informadas que pertencem a eles. */
    private fun vincularBlocosEPagamentos(vendedorId: Long, blocos: List<Int>, rifasPagas: List<Int>) {
        blocos.forEach { numBloco ->
            rifaDao.desfazerDevolucao(numBloco)
            rifaDao.vincularVendedorAoBloco(vendedorId, numBloco)
        }

        val pagasDosBlocos = rifasPagas.filter { ((it - 1) / RIFAS_POR_BLOCO) + 1 in blocos }.distinct()
        if (pagasDosBlocos.isNotEmpty()) {
            rifaDao.atualizarPagamentoRifas(pagasDosBlocos, true)
        }
    }

    fun exportarFichasPdf(context: Context) {
        viewModelScope.launch(ioDispatcher) {
            val crismandos = listaCrismandosOriginal.value.sortedBy { it.nome }

            // Gera o arquivo .pdf físico no cache
            val pdfFile = PdfFichasGenerator.gerarPdfFichas(context, crismandos)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                pdfFile
            )

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf" // ⬅️ Compartilha diretamente como PDF real
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartilhar Fichas em PDF"))
            }
        }
    }

    fun abonarFaltasRetroativas(crismandoId: Long) {
        viewModelScope.launch(ioDispatcher) {
            val dataLimite = dataDeHoje.toString()
            presencaDao.atualizarStatusRetroativo(
                crismandoId = crismandoId,
                dataLimite = dataLimite,
                novoStatus = StatusPresenca.NAO_INSCRITO,
                statusAtual = StatusPresenca.FALTA
            )
        }
    }
}
