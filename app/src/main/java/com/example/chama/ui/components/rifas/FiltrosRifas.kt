package com.example.chama.ui.components.rifas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.chama.domain.rifas.FiltroDevolucao
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.domain.rifas.rotuloPlural
import com.example.chama.ui.components.common.BotaoExpandirFiltros
import com.example.chama.ui.components.common.CampoBuscaCompacto
import com.example.chama.ui.components.common.DropdownFiltroCompacto
import com.example.chama.ui.components.common.TituloFiltro

/**
 * Só a busca fica sempre visível; a seta abre os filtros de pagamento e de devolução,
 * lado a lado. Os dois são independentes e se combinam.
 */
@Composable
fun FiltrosRifas(
    total: Int,
    contagem: Map<StatusBloco, Int>,
    filtroStatus: StatusBloco?,
    onFiltroStatus: (StatusBloco?) -> Unit,
    totalDevolucao: Int,
    contagemDevolucao: Map<FiltroDevolucao, Int>,
    filtroDevolucao: FiltroDevolucao?,
    onFiltroDevolucao: (FiltroDevolucao?) -> Unit,
    busca: String,
    onBusca: (String) -> Unit
) {
    // Chegando com filtro (ex.: atalho do Painel), o painel de filtros já abre
    var filtrosAbertos by rememberSaveable { mutableStateOf(filtroStatus != null || filtroDevolucao != null) }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CampoBuscaCompacto(busca = busca, onBusca = onBusca, modifier = Modifier.weight(1f))

            BotaoExpandirFiltros(
                aberto = filtrosAbertos,
                filtroAtivo = filtroStatus != null || filtroDevolucao != null,
                onClick = { filtrosAbertos = !filtrosAbertos }
            )
        }

        AnimatedVisibility(visible = filtrosAbertos) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    TituloFiltro("Pagamento")
                    DropdownFiltroCompacto(
                        opcoes = listOf(null, StatusBloco.LIVRE, StatusBloco.PENDENTE, StatusBloco.PARCIAL, StatusBloco.PAGO),
                        selecionado = filtroStatus,
                        rotulo = ::rotuloPlural,
                        contagem = { status -> status?.let { contagem[it] ?: 0 } ?: total },
                        onSelecionar = onFiltroStatus,
                        modifier = Modifier.fillMaxWidth(),
                        preencherLargura = true
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    TituloFiltro("Devolução")
                    DropdownFiltroCompacto(
                        opcoes = listOf(null) + FiltroDevolucao.entries,
                        selecionado = filtroDevolucao,
                        rotulo = { it?.rotulo ?: "Todos" },
                        contagem = { filtro -> filtro?.let { contagemDevolucao[it] ?: 0 } ?: totalDevolucao },
                        onSelecionar = onFiltroDevolucao,
                        modifier = Modifier.fillMaxWidth(),
                        preencherLargura = true
                    )
                }
            }
        }
    }
}
