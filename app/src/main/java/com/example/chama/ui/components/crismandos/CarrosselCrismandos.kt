package com.example.chama.ui.components.crismandos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.domain.rifas.VinculoBlocoResult
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.RifasViewModel
import java.time.LocalDate
import kotlinx.coroutines.launch

data class BlocoItemUI(
    val numero: Int,
    val estaPago: Boolean,
    val rifasPagas: Int = if (estaPago) 10 else 0,
    val totalRifas: Int = 10,
    /** Rifas do bloco, usadas no diálogo de pagamento por número. */
    val rifas: List<Rifa> = emptyList()
) {
    /** Parte das rifas paga, mas não todas. */
    val parcial: Boolean get() = !estaPago && rifasPagas > 0
}

/** Posição no carrossel de detalhes e ações para ir ao anterior/próximo crismando. */
data class NavegacaoCrismandos(
    val posicao: Int,
    val total: Int,
    val onAnterior: () -> Unit,
    val onProximo: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetalhesCrismandoContainer(
    crismando: Crismando,
    viewModel: MainViewModel,
    rifasViewModel: RifasViewModel,
    onFechar: () -> Unit,
    modifier: Modifier = Modifier,
    listaCrismandos: List<Crismando> = emptyList(),
    onExcluidoComSucesso: () -> Unit = onFechar
) {
    var imagemExpandidaGlobal by remember { mutableStateOf(false) }

    if (listaCrismandos.isNotEmpty()) {
        val total = listaCrismandos.size
        val indexInicial = remember(crismando.crismandoId, listaCrismandos) {
            listaCrismandos.indexOfFirst { it.crismandoId == crismando.crismandoId }.coerceAtLeast(0)
        }

        val contagemVirtual = total * 1000
        val paginaInicialVirtual = (contagemVirtual / 2) - ((contagemVirtual / 2) % total) + indexInicial

        val pagerState = rememberPagerState(
            initialPage = paginaInicialVirtual,
            pageCount = { contagemVirtual }
        )
        val scope = rememberCoroutineScope()

        HorizontalPager(
            state = pagerState,
            modifier = modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            userScrollEnabled = !imagemExpandidaGlobal
        ) { paginaVirtual ->
            val indexReal = paginaVirtual % total
            val crismandoAtual = listaCrismandos[indexReal]

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                DetalhesCrismandoItemCarrossel(
                    crismando = crismandoAtual,
                    viewModel = viewModel,
                    rifasViewModel = rifasViewModel,
                    onFechar = onFechar,
                    onExcluidoComSucesso = onExcluidoComSucesso,
                    onImagemExpandidaMudou = { expandida ->
                        imagemExpandidaGlobal = expandida
                    },
                    navegacao = NavegacaoCrismandos(
                        posicao = indexReal + 1,
                        total = total,
                        onAnterior = { scope.launch { pagerState.animateScrollToPage(paginaVirtual - 1) } },
                        onProximo = { scope.launch { pagerState.animateScrollToPage(paginaVirtual + 1) } }
                    )
                )
            }
        }
    } else {
        DetalhesCrismandoItemCarrossel(
            crismando = crismando,
            viewModel = viewModel,
            rifasViewModel = rifasViewModel,
            onFechar = onFechar,
            onExcluidoComSucesso = onExcluidoComSucesso,
            modifier = modifier,
            onImagemExpandidaMudou = {}
        )
    }
}

@Composable
private fun DetalhesCrismandoItemCarrossel(
    crismando: Crismando,
    viewModel: MainViewModel,
    rifasViewModel: RifasViewModel,
    onFechar: () -> Unit,
    onExcluidoComSucesso: () -> Unit,
    modifier: Modifier = Modifier,
    onImagemExpandidaMudou: (Boolean) -> Unit,
    navegacao: NavegacaoCrismandos? = null
) {
    val listaRifas by rifasViewModel.listaRifas.collectAsStateWithLifecycle()
    val diasComChamada by viewModel.diasComChamada.collectAsStateWithLifecycle()
    val todasPresencas by viewModel.todasPresencas.collectAsStateWithLifecycle()

    val blocos = remember(listaRifas, crismando) {
        listaRifas
            .filter { it.vendedorId == crismando.crismandoId }
            .groupBy { it.bloco }
            .map { (bloco, rifas) ->
                BlocoItemUI(
                    numero = bloco,
                    estaPago = rifas.all { it.estaPaga },
                    rifasPagas = rifas.count { it.estaPaga },
                    totalRifas = rifas.size,
                    rifas = rifas.sortedBy { it.numero }
                )
            }
            .sortedBy { it.numero }
    }

    val dataDeHoje = viewModel.dataDeHoje
    val datasAteHoje = remember(diasComChamada) {
        diasComChamada.filter { runCatching { LocalDate.parse(it) <= dataDeHoje }.getOrDefault(false) }
    }

    val presencasDoCrismando = remember(todasPresencas, crismando, datasAteHoje) {
        todasPresencas.filter { it.crismandoId == crismando.crismandoId && it.data in datasAteHoje }
    }

    val totalEncontros = datasAteHoje.size
    val totalPresentes = presencasDoCrismando.count { it.status != StatusPresenca.FALTA }
    val totalFaltas = totalEncontros - totalPresentes
    val porcentagem = if (totalEncontros > 0) (totalPresentes.toFloat() / totalEncontros) * 100f else 100f

    DetalhesCrismando(
        modifier = modifier,
        crismando = crismando,
        blocosVinculados = blocos,
        totalFaltas = totalFaltas,
        totalPresentes = totalPresentes,
        totalEncontrosRealizados = totalEncontros,
        porcentagemPresenca = porcentagem,
        onFechar = onFechar,
        onExcluir = { c ->
            viewModel.excluirCrismando(c.crismandoId)
            onExcluidoComSucesso()
        },
        onAtualizar = { crismandoAtualizado ->
            viewModel.atualizarCrismando(crismandoAtualizado)
        },
        onSalvarEdicao = { crismandoAtualizado, onErro, onSucesso ->
            viewModel.atualizarCrismando(crismandoAtualizado, onSucesso = onSucesso, onErro = onErro)
        },
        onAbonarFaltas = {
            viewModel.abonarFaltasRetroativas(crismando.crismandoId)
        },
        onVerificarBloco = { bloco ->
            rifasViewModel.checarStatusBloco(bloco, crismando.crismandoId)
        },
        onVincularBloco = { crismandoId, numeroBloco, onError, onSuccess ->
            rifasViewModel.vincularVendedorAoBloco(crismandoId, numeroBloco) { resultado ->
                when (resultado) {
                    is VinculoBlocoResult.Sucesso -> onSuccess()
                    is VinculoBlocoResult.BlocoOcupado -> onError("Bloco em posse de ${resultado.nomeResponsavel}")
                    is VinculoBlocoResult.BlocoInexistente -> {
                        val msg = if (resultado.ultimoBloco > 0) {
                            "Último bloco existente: ${resultado.ultimoBloco}"
                        } else {
                            "Não há rifas cadastradas"
                        }
                        onError(msg)
                    }
                    is VinculoBlocoResult.ErroGenerico -> onError(resultado.mensagem)
                }
            }
        },
        onDesvincularBloco = { bloco ->
            rifasViewModel.desvincularVendedorDoBloco(bloco)
        },
        onSalvarPagamentosBloco = { bloco, numerosPagos ->
            rifasViewModel.salvarPagamentosBloco(bloco, numerosPagos)
        },
        onImagemExpandidaMudou = onImagemExpandidaMudou,
        navegacao = navegacao
    )
}
