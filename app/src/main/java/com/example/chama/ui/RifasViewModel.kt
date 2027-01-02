package com.example.chama.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chama.data.AppDatabase
import com.example.chama.data.dao.ColaboradorDao
import com.example.chama.data.dao.CrismandoDao
import com.example.chama.data.dao.RifaDao
import com.example.chama.data.dao.VendedorDao
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor
import com.example.chama.data.entity.devolucoesValidas
import com.example.chama.data.model.PessoaVendedora
import com.example.chama.domain.rifas.StatusBlocoRifa
import com.example.chama.domain.rifas.VinculoBlocoResult
import com.example.chama.domain.rifas.montarAcertoRifas
import com.example.chama.utils.DateProvider
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.PdfAcertoRifasGenerator
import com.example.chama.utils.TipoVendedor
import com.example.chama.utils.removerAcentos
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Rifas: blocos, pagamentos, devoluções e os vendedores (crismandos, colaboradores e externos). */
class RifasViewModel(
    private val rifaDao: RifaDao,
    private val vendedorDao: VendedorDao,
    private val crismandoDao: CrismandoDao,
    private val colaboradorDao: ColaboradorDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val dataDeHoje: LocalDate = DateProvider.dataDeHoje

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

    /** Busca da lista "Alterar vendedor". */
    var buscaVendedor = mutableStateOf("")
        private set

    fun alterarBuscaVendedor(texto: String) {
        buscaVendedor.value = texto
    }

    val listaVendedoresFiltrados: StateFlow<List<PessoaVendedora>> = combine(
        listaVendedores,
        snapshotFlow { buscaVendedor.value }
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

    /** Vendedor externo; crismandos e colaboradores viram vendedores no próprio cadastro. */
    fun registrarVendedorExterno(nome: String, celular: String? = null) {
        viewModelScope.launch(ioDispatcher) {
            val vendedor = Vendedor(
                vendedorId = Random.nextLong(1, Long.MAX_VALUE),
                tipo = TipoVendedor.EXTERNO,
                nomeExterno = nome.trim(),
                celularExterno = NormalizacaoUtils.normalizarTelefone(celular)
            )
            vendedorDao.inserirVendedor(vendedor)
        }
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
}

fun rifasViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        RifasViewModel(
            database.rifaDao(),
            database.vendedorDao(),
            database.crismandoDao(),
            database.colaboradorDao()
        )
    }
}
