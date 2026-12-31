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
import com.example.chama.BuildConfig
import com.example.chama.FiltroPresenca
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
import com.example.chama.data.dao.BackupDao
import com.example.chama.data.backup.BackupLegado
import com.example.chama.data.backup.BackupNormalizado
import com.example.chama.data.backup.DadosBackup
import com.example.chama.data.backup.ResumoBackup
import com.example.chama.data.backup.ServicoBackup
import com.example.chama.data.dao.PresencaColaboradorDao
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.utils.ModoPresenca
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.devolucoesValidas
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.data.model.PessoaVendedora
import com.example.chama.utils.DateProvider
import com.example.chama.utils.FileUtils
import com.example.chama.utils.GeneroUtils
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.PdfFichasGenerator
import com.example.chama.utils.PdfAcertoRifasGenerator
import com.example.chama.ui.components.rifas.montarAcertoRifas
import com.example.chama.utils.ZipBackupUtils
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

sealed interface StatusBlocoRifa {
    data object Vazio : StatusBlocoRifa
    data object Disponivel : StatusBlocoRifa
    data class Ocupado(val nomeResponsavel: String, val isMesmoCrismando: Boolean) : StatusBlocoRifa
    data class Inexistente(val ultimoBloco: Int) : StatusBlocoRifa
}

sealed interface VinculoBlocoResult {
    data object Sucesso : VinculoBlocoResult
    data class BlocoOcupado(val nomeResponsavel: String) : VinculoBlocoResult
    data class BlocoInexistente(val ultimoBloco: Int) : VinculoBlocoResult
    data class ErroGenerico(val mensagem: String) : VinculoBlocoResult
}

class MainViewModel(
    private val crismandoDao: CrismandoDao,
    private val presencaDao: PresencaDao,
    private val vendedorDao: VendedorDao,
    private val rifaDao: RifaDao,
    private val colaboradorDao: ColaboradorDao,
    private val presencaColaboradorDao: PresencaColaboradorDao,
    private val backupDao: BackupDao,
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

    /** Vendedores resolvidos direto do banco (fluxo frio, serve para leituras pontuais). */
    private val vendedoresDoBanco: Flow<List<PessoaVendedora>> = combine(
        vendedorDao.getAllVendedores(),
        crismandoDao.getAllCrismandos(),
        colaboradorDao.getAllColaboradores()
    ) { vendedores, crismandos, colaboradores ->
        val colaboradorPorId = colaboradores.associateBy { it.colaboradorId }
        val listaV = vendedores.filter { it.tipo != TipoVendedor.CRISMANDO }.map {
            val colaborador = it.colaboradorId?.let(colaboradorPorId::get)
            val nome = colaborador?.nome
                ?: it.nomeExterno
                ?: if (it.tipo == TipoVendedor.COLABORADOR) "Colaborador" else "Vendedor Externo"
            PessoaVendedora(it.vendedorId, nome, it.tipo, celular = colaborador?.celular ?: it.celularExterno)
        }
        val listaC = crismandos.map {
            // Crismando sem celular: a cobrança vai para o responsável
            val proprio = it.celular?.ifBlank { null }
            PessoaVendedora(
                id = it.crismandoId,
                nome = it.nome,
                tipo = TipoVendedor.CRISMANDO,
                celular = proprio ?: it.celularResponsavel?.ifBlank { null },
                celularDoResponsavel = proprio == null && !it.celularResponsavel.isNullOrBlank()
            )
        }
        (listaV + listaC).sortedBy { it.nome }
    }

    val listaVendedores: StateFlow<List<PessoaVendedora>> = vendedoresDoBanco
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listaVendedoresFiltrados: StateFlow<List<PessoaVendedora>> = combine(
        listaVendedores,
        snapshotFlow { filtroNomeSelecionado.value }
    ) { vendedores, busca ->
        if (busca.isBlank()) {
            vendedores
        } else {
            val buscaLimpa = busca.removerAcentos()
            vendedores.filter { v ->
                v.nome.removerAcentos().contains(buscaLimpa, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mapaVendedores: StateFlow<Map<Long, PessoaVendedora>> = listaVendedores
        .map { lista -> lista.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val mapaNomeVendedores: StateFlow<Map<Long, String>> = listaVendedores
        .map { lista ->
            lista.associateBy({ it.id }, { it.nome })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val listaRifas: StateFlow<List<Rifa>> = rifaDao.getRifas()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Blocos devolvidos por número, só as devoluções do vendedor atual de cada bloco. */
    val blocosDevolvidos: StateFlow<Map<Int, DevolucaoBloco>> =
        combine(rifaDao.getDevolucoes(), listaRifas) { devolucoes, rifas -> devolucoesValidas(devolucoes, rifas) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    var rifaSelecionada = mutableStateOf<Rifa?>(null)
        private set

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

    fun limparDatabase() {
        presencaDao.deleteAllPresencas()
        vendedorDao.deletarVendedoresCRISMANDO()
        crismandoDao.deleteAllCrismandos()
    }

    fun registrarVendedor(nome: String, tipoVendedor: TipoVendedor, celular: String? = null) {
        if (tipoVendedor == TipoVendedor.COLABORADOR) {
            salvarColaborador(Colaborador(nome = nome))
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val vendedor = Vendedor(
                vendedorId = Random.nextLong(1, Long.MAX_VALUE),
                tipo = tipoVendedor,
                nomeExterno = nome.trim(),
                celularExterno = NormalizacaoUtils.normalizarTelefone(celular)
            )
            vendedorDao.inserirVendedor(vendedor)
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

    fun selecionarRifa(rifa: Rifa?) {
        rifaSelecionada.value = if (rifaSelecionada.value?.numero == rifa?.numero)
            null else rifa
    }

    suspend fun checarStatusBloco(bloco: Int, crismandoIdAtual: Long): StatusBlocoRifa = withContext(ioDispatcher) {
        val ultimoBloco = rifaDao.getMaiorNumeroBloco()
        if (bloco > ultimoBloco || ultimoBloco == 0) {
            return@withContext StatusBlocoRifa.Inexistente(ultimoBloco)
        }

        val dono = rifaDao.buscarDonoDoBloco(bloco)
        return@withContext when {
            dono == null -> StatusBlocoRifa.Disponivel
            dono.vendedorId == crismandoIdAtual -> StatusBlocoRifa.Ocupado(dono.nomeVendedor, isMesmoCrismando = true)
            else -> StatusBlocoRifa.Ocupado(dono.nomeVendedor, isMesmoCrismando = false)
        }
    }

    fun vincularVendedorAoBloco(
        vendedorId: Long,
        bloco: Int,
        onResultado: (VinculoBlocoResult) -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val ultimoBloco = rifaDao.getMaiorNumeroBloco()
                if (bloco > ultimoBloco || ultimoBloco == 0) {
                    withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.BlocoInexistente(ultimoBloco)) }
                    return@launch
                }

                val dono = rifaDao.buscarDonoDoBloco(bloco)
                when {
                    dono == null -> {
                        rifaDao.desfazerDevolucao(bloco) // devolução antiga não vale para o novo vínculo
                        rifaDao.vincularVendedorAoBloco(vendedorId, bloco)
                        withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.Sucesso) }
                    }
                    dono.vendedorId == vendedorId -> {
                        withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.BlocoOcupado("este mesmo crismando")) }
                    }
                    else -> {
                        withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.BlocoOcupado(dono.nomeVendedor)) }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.ErroGenerico(e.localizedMessage ?: "Erro ao vincular")) }
            }
        }
    }

    /**
     * Define ou troca o vendedor do bloco (menu "Alterar vendedor" da tela de Rifas).
     * Diferente de [vincularVendedorAoBloco], não recusa bloco ocupado: os pagamentos
     * registrados ficam e só a devolução antiga é apagada. Trocar para o mesmo dono não faz nada.
     */
    fun trocarVendedorDoBloco(
        bloco: Int,
        novoVendedorId: Long,
        onResultado: (VinculoBlocoResult) -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val ultimoBloco = rifaDao.getMaiorNumeroBloco()
                if (bloco > ultimoBloco || ultimoBloco == 0) {
                    withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.BlocoInexistente(ultimoBloco)) }
                    return@launch
                }

                val dono = rifaDao.buscarDonoDoBloco(bloco)
                if (dono?.vendedorId != novoVendedorId) {
                    rifaDao.desfazerDevolucao(bloco) // devolução do dono antigo não vale para o novo
                    rifaDao.vincularVendedorAoBloco(novoVendedorId, bloco)
                }
                withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.Sucesso) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onResultado(VinculoBlocoResult.ErroGenerico(e.localizedMessage ?: "Erro ao trocar vendedor")) }
            }
        }
    }

    fun desvincularVendedorDoBloco(bloco: Int) {
        viewModelScope.launch(ioDispatcher) {
            rifaDao.desvincularVendedorDoBloco(bloco)
            rifaDao.desfazerDevolucao(bloco)
        }
    }

    /**
     * Marca (ou desfaz) a devolução física do bloco, sem mexer nos pagamentos.
     * Bloco sem vendedor não tem o que devolver.
     */
    fun marcarDevolucaoBloco(bloco: Int, devolvido: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            if (!devolvido) {
                rifaDao.desfazerDevolucao(bloco)
                return@launch
            }
            val vendedorId = listaRifas.value.firstOrNull { it.bloco == bloco && it.vendedorId != null }?.vendedorId
                ?: return@launch
            rifaDao.registrarDevolucao(DevolucaoBloco(bloco, vendedorId, dataDeHoje.toString()))
        }
    }

    fun alternarPagamentoRifa(rifa: Rifa) {
        viewModelScope.launch(ioDispatcher) {
            rifaDao.atualizarPagamentoBloco(rifa.bloco, !rifa.estaPaga)
        }
    }

    /** Pagamento por número: [numerosPagos] ficam pagos; as demais rifas do bloco, não pagas. */
    fun salvarPagamentosBloco(bloco: Int, numerosPagos: Set<Int>) {
        viewModelScope.launch(ioDispatcher) {
            val numerosDoBloco = listaRifas.value.filter { it.bloco == bloco }.map { it.numero }
            val (pagos, naoPagos) = numerosDoBloco.partition { it in numerosPagos }
            if (pagos.isNotEmpty()) rifaDao.atualizarPagamentoRifas(pagos, true)
            if (naoPagos.isNotEmpty()) rifaDao.atualizarPagamentoRifas(naoPagos, false)
        }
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

    fun gerarBlocosEmLote(quantidadeBlocos: Int) {
        if (quantidadeBlocos <= 0) return
        viewModelScope.launch(ioDispatcher) {
            val ultimoNumero = rifaDao.getMaiorNumeroRifa()
            val totalRifasParaCriar = quantidadeBlocos * 10

            val novasRifas = (1..totalRifasParaCriar).map { offset ->
                val num = ultimoNumero + offset
                val blocoCalculado = ((num - 1) / 10) + 1

                Rifa(
                    numero = num,
                    bloco = blocoCalculado,
                    estaPaga = false,
                    vendedorId = null
                )
            }
            rifaDao.inserirRifas(novasRifas)
        }
    }

    fun excluirUltimosBlocos(
        quantidadeBlocos: Int,
        forcar: Boolean = false,
        onResultado: (sucesso: Boolean, emUso: Int) -> Unit = { _, _ -> }
    ) {
        if (quantidadeBlocos <= 0) return
        viewModelScope.launch(ioDispatcher) {
            val emUso = rifaDao.contarRifasEmUsoNosUltimosBlocos(quantidadeBlocos)

            if (emUso > 0 && !forcar) {
                withContext(Dispatchers.Main) {
                    onResultado(false, emUso)
                }
                return@launch
            }

            rifaDao.excluirUltimosBlocos(quantidadeBlocos)
            rifaDao.limparDevolucoesInvalidas()
            withContext(Dispatchers.Main) {
                onResultado(true, 0)
            }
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

                val cabecalho = parseCsvLine(linhas[0])
                val colunas = parseCsvLine(linhas[1]) // Processa o único registro novo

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
     * Resumo do backup escolhido para a confirmação (data e contagens do manifest.json).
     * Null se não der para ler o arquivo: a tela mostra só o aviso de substituição.
     */
    suspend fun resumoDoBackup(context: Context, uri: Uri): String? = withContext(ioDispatcher) {
        runCatching {
            val manifest = ZipBackupUtils.lerTextoDoZip(context, uri, BackupNormalizado.MANIFEST)
            if (manifest == null) ResumoBackup.FORMATO_ANTIGO
            else ResumoBackup.doManifest(BackupNormalizado.lerManifest(manifest))
        }.getOrNull()
    }

    /**
     * Restaura um backup .zip, substituindo os dados atuais.
     * Formato novo (com manifest.json): um CSV por tabela, restaurado numa transação única.
     * Sem manifest: backups antigos (dados.csv + vendedores.csv).
     */
    fun importarBackupZip(
        context: Context,
        uri: Uri,
        onConcluido: (sucesso: Boolean, mensagem: String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch(ioDispatcher) {
            val resultado = runCatching {
                val conteudo = ZipBackupUtils.lerZip(context, uri)
                if (BackupNormalizado.MANIFEST in conteudo.textos) {
                    // Lê e valida tudo antes de apagar qualquer coisa
                    val dados = BackupNormalizado.lerArquivos(conteudo.textos, conteudo.fotos)
                    backupDao.substituirTudo(dados)
                    "Backup restaurado: ${dados.crismandos.size} crismandos e ${dados.colaboradores.size} colaboradores"
                } else {
                    importarBackupLegado(conteudo)
                }
            }
            resultado.exceptionOrNull()?.printStackTrace()
            val mensagem = resultado.getOrElse { e ->
                (e as? BackupNormalizado.BackupInvalidoException)?.message ?: "Não foi possível importar o backup"
            }
            withContext(Dispatchers.Main) { onConcluido(resultado.isSuccess, mensagem) }
        }
    }

    /** Backups gerados antes do formato normalizado: dados.csv (uma linha por crismando) e vendedores.csv. */
    private fun importarBackupLegado(conteudo: ZipBackupUtils.ConteudoZip): String {
        val textoDados = conteudo.textos["dados.csv"]
            ?: conteudo.textos.entries.firstOrNull { it.key.endsWith(".csv") && it.key != ARQUIVO_VENDEDORES_CSV }?.value
            ?: throw BackupNormalizado.BackupInvalidoException("Arquivo de backup sem dados")

        val fotosRestauradas = conteudo.fotos.entries.associate { (entrada, caminho) ->
            File(entrada).name.substringBeforeLast(".").removePrefix("perfil_") to caminho
        }

        val linhas = textoDados.lines().filter { it.isNotBlank() }
        if (linhas.size <= 1) throw BackupNormalizado.BackupInvalidoException("Arquivo de backup sem dados")

        val cabecalho = parseCsvLine(linhas[0])
        // Antes de mexer no banco: só a planilha completa do backup manual pode ser lida por posição
        BackupLegado.validarCabecalho(cabecalho)
        val datasLista = datasDoCabecalhoCsv(cabecalho)
        val linhasDados = linhas.drop(1).map { parseCsvLine(it) }

        val vendedoresBackup = conteudo.textos[ARQUIVO_VENDEDORES_CSV]?.let { vendedoresDoCsv(it.lines()) }

        // Crismandos do backup com ids novos (1, 2, 3...); o vendedor do crismando usa o mesmo id
        val lidos = linhasDados.mapNotNull { colunas ->
            val lido = crismandoDaLinhaCsv(colunas) ?: return@mapNotNull null
            val chaveFoto = FileUtils.gerarChaveCrismando(lido.nome, lido.dataNascimento)
            lido.copy(fotoUrl = fotosRestauradas[chaveFoto] ?: lido.fotoUrl) to colunas
        }
            // CPF é único no banco: como no import antigo (REPLACE), fica a última linha de cada CPF
            .withIndex().reversed().distinctBy { (i, par) -> par.first.cpf ?: "linha_$i" }.reversed()
            .mapIndexed { i, (_, par) -> par.first.copy(crismandoId = i + 1L) to par.second }

        val dados = montarDadosDoBackupLegado(
            atual = backupDao.lerTudo(),
            crismandos = lidos,
            datasLista = datasLista,
            temRifasPagas = cabecalho.any { it.trim().removePrefix("\uFEFF") == COLUNA_RIFAS_PAGAS_CSV },
            vendedoresBackup = vendedoresBackup,
            rifasPagasDaLinha = { colunas -> rifasPagasDaLinhaCsv(cabecalho, colunas) }
        )

        // Mesmo caminho do formato novo: apaga e regrava tudo numa transação única
        backupDao.substituirTudo(dados.consistente())
        return "Backup antigo restaurado: ${lidos.size} crismandos"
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

    /** Backup completo no formato normalizado (um CSV por tabela + manifest.json + fotos). */
    suspend fun exportarBackupCompletoZip(context: Context): File = withContext(ioDispatcher) {
        ServicoBackup.gerarZip(context, backupDao)
    }

    /**
     * Planilha legível (uma linha por crismando, uma coluna por encontro).
     * Era o dados.csv dos backups antigos; continua útil para consulta.
     */
    fun exportarBackupCompletoCSV(): String {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yy")

        val crismandos = listaCrismandosOriginal.value
        val todasPresencas = presencaDao.buscarTodasAsPresencasStatic()
        val rifas = listaRifas.value
        val datasIso = diasComChamada.value.sorted()
        val datasFormatadas = datasIso.map { dataIso ->
            runCatching { LocalDate.parse(dataIso).format(formatter) }.getOrDefault(dataIso)
        }

        val mapaPresencas = todasPresencas.associate { presenca ->
            Pair(presenca.crismandoId, presenca.data) to presenca.status
        }

        val mapaBlocosPorCrismando = rifas
            .filter { it.vendedorId != null }
            .groupBy { it.vendedorId!! }
            .mapValues { (_, rifasDoVendedor) ->
                rifasDoVendedor.map { it.bloco }.distinct().sorted()
            }

        val mapaRifasPagasPorCrismando = rifas
            .filter { it.vendedorId != null && it.estaPaga }
            .groupBy { it.vendedorId!! }
            .mapValues { (_, pagas) -> pagas.map { it.numero }.sorted() }

        val csv = StringBuilder()
        csv.append("\uFEFF") // BOM UTF-8

        // 22 campos base (índices 0 a 21) + Presenças (índice 22 em diante) + RifasPagas (última coluna).
        // RifasPagas fica no fim para manter compatibilidade com backups antigos, que não a têm.
        val colunasCabecalho = listOf(
            "Nome",                      // 0
            "FotoUrl",                   // 1
            "DataNascimento",            // 2
            "CPF",                       // 3
            "Celular",                   // 4
            "CidadeNascimento",          // 5
            "EstadoNascimento",          // 6
            "PaisNascimento",            // 7
            "Endereco",                  // 8
            "CEP",                       // 9
            "CidadeAtual",               // 10
            "NomePai",                   // 11
            "NomeMae",                   // 12
            "RelacionamentoResponsavel", // 13
            "CelularResponsavel",        // 14
            "IsBatizado",                // 15
            "BatizadoNaDiocese",         // 16
            "ParoquiaBatismo",           // 17
            "CidadeBatismo",             // 18
            "CertidaoBatismoEntregue",   // 19
            "TemPrimeiraComunhao",       // 20
            "BlocosRifa"                 // 21
        ) + datasFormatadas + COLUNA_RIFAS_PAGAS_CSV

        csv.append(colunasCabecalho.joinToString(",")).append("\n")

        crismandos.forEach { crismando ->
            val blocosDoCrismando = mapaBlocosPorCrismando[crismando.crismandoId] ?: emptyList()
            val textoBlocos = if (blocosDoCrismando.isNotEmpty()) {
                blocosDoCrismando.joinToString(";")
            } else {
                ""
            }

            val dadosCadastrais = listOf(
                escaparCsv(crismando.nome),
                escaparCsv(crismando.fotoUrl),
                escaparCsv(crismando.dataNascimento),
                escaparCsv(crismando.cpf?.filter { it.isDigit() }),
                escaparCsv(crismando.celular),
                escaparCsv(crismando.cidadeNascimento),
                escaparCsv(crismando.estadoNascimento),
                escaparCsv(crismando.paisNascimento ?: "Brasil"),
                escaparCsv(crismando.endereco),
                escaparCsv(crismando.cep?.filter { it.isDigit() }),
                escaparCsv(crismando.cidadeAtual ?: "Santo André"),
                escaparCsv(crismando.nomePai),
                escaparCsv(crismando.nomeMae),
                escaparCsv(crismando.relacionamentoResponsavel),
                escaparCsv(crismando.celularResponsavel),
                if (crismando.isBatizado) "S" else "N",
                if (crismando.batizadoNaDiocese) "S" else "N",
                escaparCsv(crismando.paroquiaBatismo),
                escaparCsv(crismando.cidadeBatismo),
                if (crismando.certidaoBatismoEntregue) "S" else "N",
                if (crismando.temPrimeiraComunhao) "S" else "N",
                escaparCsv(textoBlocos)
            )

            val statusPresencas = datasIso.map { dataStr ->
                val statusEnum = mapaPresencas[Pair(crismando.crismandoId, dataStr)] ?: StatusPresenca.FALTA
                when (statusEnum) {
                    StatusPresenca.PRESENTE -> "O"
                    StatusPresenca.JUSTIFICADO -> "J"
                    StatusPresenca.NAO_INSCRITO -> "-"
                    StatusPresenca.FALTA -> "F"
                }
            }

            val rifasPagas = mapaRifasPagasPorCrismando[crismando.crismandoId].orEmpty().joinToString(";")

            val linhaCompleta = (dadosCadastrais + statusPresencas + escaparCsv(rifasPagas)).joinToString(",")
            csv.append(linhaCompleta).append("\n")
        }

        return csv.toString()
    }

    /** Sanitiza e escapa uma célula CSV (RFC 4180). */
    private fun escaparCsv(valor: String?): String {
        val texto = valor?.trim() ?: ""
        return if (texto.contains(",") || texto.contains("\"") || texto.contains("\n") || texto.contains(";")) {
            "\"${texto.replace("\"", "\"\"")}\""
        } else {
            texto
        }
    }

    /**
     * Colaboradores e vendedores externos, com blocos e rifas pagas.
     * Fica num arquivo separado do dados.csv, que é uma linha por crismando.
     */
    fun exportarVendedoresCSV(): String {
        val colaboradores = colaboradorDao.buscarTodosStatic().associateBy { it.colaboradorId }
        val vendedores = vendedorDao.buscarTodosStatic().filter { it.tipo != TipoVendedor.CRISMANDO }
        val rifasPorVendedor = listaRifas.value.filter { it.vendedorId != null }.groupBy { it.vendedorId!! }
        val presencasPorColaborador = presencaColaboradorDao.buscarTodasStatic().groupBy { it.colaboradorId }

        val csv = StringBuilder("\uFEFF")
        csv.append(
            listOf("Tipo", "Nome", "Celular", "Email", "BlocosRifa", COLUNA_RIFAS_PAGAS_CSV, COLUNA_PRESENCAS_CSV)
                .joinToString(",")
        )
            .append("\n")

        vendedores.forEach { vendedor ->
            val colaborador = vendedor.colaboradorId?.let(colaboradores::get)
            val rifas = rifasPorVendedor[vendedor.vendedorId].orEmpty()
            val linha = listOf(
                vendedor.tipo.name,
                escaparCsv(colaborador?.nome ?: vendedor.nomeExterno),
                escaparCsv(colaborador?.celular ?: vendedor.celularExterno),
                escaparCsv(colaborador?.email),
                escaparCsv(rifas.map { it.bloco }.distinct().sorted().joinToString(";")),
                escaparCsv(rifas.filter { it.estaPaga }.map { it.numero }.sorted().joinToString(";")),
                // Presenças por encontro: "2026-03-15:PRESENTE;2026-03-22:FALTA"
                escaparCsv(
                    colaborador?.let { presencasPorColaborador[it.colaboradorId] }.orEmpty()
                        .sortedBy { it.data }
                        .joinToString(";") { "${it.data}:${it.status.name}" }
                )
            )
            csv.append(linha.joinToString(",")).append("\n")
        }
        return csv.toString()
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
        val cabecalho = parseCsvLine(naoVazias[0]).map { it.trim().removePrefix("\uFEFF") }
        fun List<String>.coluna(nome: String) = cabecalho.indexOf(nome).takeIf { it >= 0 }?.let { getOrNull(it)?.trim() }
        fun numeros(texto: String?) = texto.orEmpty().split(";", ",").mapNotNull { it.trim().toIntOrNull() }

        return naoVazias.drop(1).mapNotNull { linha ->
            val colunas = parseCsvLine(linha)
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

    // region Leitura de CSV (importação de backup e de crismando novo)

    private fun flagCsv(valor: String?, padrao: String): Boolean {
        val texto = valor?.trim() ?: padrao
        return texto.equals("S", ignoreCase = true) || texto == "1"
    }

    /** Monta o crismando a partir das colunas 0–20 do CSV; null se o nome estiver em branco. */
    private fun crismandoDaLinhaCsv(colunas: List<String>): Crismando? {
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

    private fun blocosDaLinhaCsv(colunas: List<String>): List<Int> =
        colunas.getOrNull(INDICE_BLOCOS_CSV)?.trim().orEmpty()
            .split(";", ",")
            .mapNotNull { it.trim().toIntOrNull() }

    /** Números de rifa pagos, lidos da coluna RifasPagas (procurada pelo nome; ausente em backups antigos). */
    private fun rifasPagasDaLinhaCsv(cabecalho: List<String>, colunas: List<String>): List<Int> {
        val indice = cabecalho.indexOfFirst { it.trim().removePrefix("\uFEFF") == COLUNA_RIFAS_PAGAS_CSV }
        if (indice < 0) return emptyList()
        return colunas.getOrNull(indice)?.trim().orEmpty()
            .split(";", ",")
            .mapNotNull { it.trim().toIntOrNull() }
    }

    private fun datasDoCabecalhoCsv(cabecalho: List<String>): List<String> {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yy")
        return cabecalho.drop(INDICE_INICIO_DATAS_CSV).mapNotNull { dataStr ->
            runCatching { LocalDate.parse(dataStr.trim(), formatter).toString() }.getOrNull()
        }
    }

    private fun statusDaSiglaCsv(valor: String?): StatusPresenca =
        when (valor?.trim()?.uppercase()) {
            "O", "P", "•" -> StatusPresenca.PRESENTE
            "J" -> StatusPresenca.JUSTIFICADO
            "-" -> StatusPresenca.NAO_INSCRITO
            else -> StatusPresenca.FALTA
        }

    private fun gerarRifas(de: Int, ate: Int): List<Rifa> = (de..ate).map { numero ->
        Rifa(
            numero = numero,
            bloco = ((numero - 1) / RIFAS_POR_BLOCO) + 1,
            estaPaga = false,
            vendedorId = null
        )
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

    // endregion

    private fun parseCsvLine(linha: String): List<String> {
        val colunas = mutableListOf<String>()
        var dentroDeAspas = false
        val sb = StringBuilder()

        for (ch in linha) {
            when {
                ch == '\"' -> dentroDeAspas = !dentroDeAspas
                ch == ',' && !dentroDeAspas -> {
                    colunas.add(sb.toString().trim().removeSurrounding("\""))
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        colunas.add(sb.toString().trim().removeSurrounding("\""))
        return colunas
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

    /** Planilha de acerto das rifas (PDF com caixas de marcação) para imprimir e compartilhar. */
    fun exportarAcertoRifasPdf(context: Context) {
        viewModelScope.launch(ioDispatcher) {
            // Lê do banco: o mapaVendedores só tem dados enquanto alguma tela o observa
            val vendedores = vendedoresDoBanco.first().associateBy { it.id }
            val rifas = rifaDao.getRifas().first()
            val devolvidos = devolucoesValidas(rifaDao.getDevolucoes().first(), rifas)
            val acerto = montarAcertoRifas(rifas, vendedores, devolvidos)
            val pdfFile = PdfAcertoRifasGenerator.gerarPdf(context, acerto, dataDeHoje)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", pdfFile)

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartilhar devolução de blocos"))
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

    private companion object {
        const val RIFAS_POR_BLOCO = 10
        const val INDICE_BLOCOS_CSV = 21
        const val INDICE_INICIO_DATAS_CSV = 22
        const val COLUNA_RIFAS_PAGAS_CSV = "RifasPagas"
        const val ARQUIVO_VENDEDORES_CSV = "vendedores.csv"
        const val COLUNA_PRESENCAS_CSV = "Presencas"
    }
}

/**
 * Filtro da tela de presenças: nome (sem acento) e situação no encontro.
 * Presente inclui justificados e não inscritos; ausente é só falta.
 */
fun <T> filtrarPorNomeEPresenca(
    lista: List<T>,
    nome: (T) -> String,
    status: (T) -> StatusPresenca,
    busca: String,
    filtro: FiltroPresenca
): List<T> {
    val buscaLimpa = busca.removerAcentos()
    val porNome = if (busca.isBlank()) lista
    else lista.filter { nome(it).removerAcentos().contains(buscaLimpa, ignoreCase = true) }
    return when (filtro) {
        FiltroPresenca.TODOS -> porNome
        FiltroPresenca.PRESENTES -> porNome.filter { status(it) != StatusPresenca.FALTA }
        FiltroPresenca.AUSENTES -> porNome.filter { status(it) == StatusPresenca.FALTA }
    }
}
