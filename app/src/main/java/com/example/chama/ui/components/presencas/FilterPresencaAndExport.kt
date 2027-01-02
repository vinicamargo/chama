package com.example.chama.ui.components.presencas

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.example.chama.domain.presencas.FiltroPresenca
import com.example.chama.ui.MainViewModel
import com.example.chama.utils.ModoPresenca
import com.example.chama.ui.components.common.BotaoExpandirFiltros
import com.example.chama.ui.components.common.CampoBuscaCompacto
import com.example.chama.ui.components.common.DropdownFiltroCompacto
import com.example.chama.ui.components.common.TituloFiltro
import com.example.chama.pdf.PdfPresencaGenerator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.chama.pdf.PdfFichasGenerator
import com.example.chama.pdf.compartilharPdf
import kotlinx.coroutines.withContext

@Composable
fun FilterPresencaAndExport(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val filtroSelecionado by viewModel.filtroPresencaSelecionado
    val textoBusca by viewModel.filtroNomeSelecionado
    val modoColaboradores = viewModel.modoPresenca.value == ModoPresenca.COLABORADORES
    val presentesCrismandos by viewModel.totalPresentes.collectAsStateWithLifecycle()
    val ausentesCrismandos by viewModel.totalAusentes.collectAsStateWithLifecycle()
    val presentesColaboradores by viewModel.totalPresentesColaboradores.collectAsStateWithLifecycle()
    val totalColaboradores = viewModel.listaColaboradores.collectAsStateWithLifecycle().value.size
    // Total da turma no chip "Todos": permite conferir presentes + ausentes = total
    // sem adicionar nenhuma linha nova na tela.
    val totalTurma = viewModel.listaCrismandosOriginal.collectAsStateWithLifecycle().value.size
    // Contagens da lista exibida (crismandos ou colaboradores)
    val totalCrismandos = if (modoColaboradores) totalColaboradores else totalTurma
    val totalPresentes = if (modoColaboradores) presentesColaboradores else presentesCrismandos
    val totalAusentes = if (modoColaboradores) totalColaboradores - presentesColaboradores else ausentesCrismandos

    var filtrosAbertos by rememberSaveable { mutableStateOf(false) }

    // Mesmo padrão da tela de Rifas: só a busca fica sempre visível; a seta abre os filtros
    Column(modifier = modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // O filtro de nome é aplicado junto com Presentes/Ausentes no ViewModel
        CampoBuscaCompacto(
            busca = textoBusca,
            onBusca = { viewModel.alterarFiltroNome(it) },
            placeholder = "Filtrar por nome",
            modifier = Modifier.weight(1f)
        )

        BotaoExpandirFiltros(
            aberto = filtrosAbertos,
            filtroAtivo = filtroSelecionado != FiltroPresenca.TODOS,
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
                TituloFiltro("Situação")
                // "Todos" mostra o total da turma: dá para conferir presentes + ausentes = total
                DropdownFiltroCompacto(
                    opcoes = FiltroPresenca.entries,
                    selecionado = filtroSelecionado,
                    rotulo = ::rotuloFiltroPresenca,
                    contagem = { filtro ->
                        when (filtro) {
                            FiltroPresenca.TODOS -> totalCrismandos
                            FiltroPresenca.PRESENTES -> totalPresentes
                            FiltroPresenca.AUSENTES -> totalAusentes
                        }
                    },
                    onSelecionar = { viewModel.alterarFiltroPresenca(it) },
                    modifier = Modifier.fillMaxWidth(),
                    preencherLargura = true
                )
            }
            // Meia largura, alinhado com o painel de filtros da tela de Rifas
            Spacer(modifier = Modifier.weight(1f))
        }
    }
    }
}

/** Gera o Diário de Presenças (PDF) dos crismandos e abre o compartilhamento. */
fun exportarDiarioPresencas(viewModel: MainViewModel, context: Context) {
    viewModel.viewModelScope.launch(Dispatchers.IO) {
        val presencasAtualizadas = viewModel.obterTodasPresencasAtualizadas()

        val pdfFile = PdfPresencaGenerator.gerarPdfPresencas(
            context = context,
            crismandos = viewModel.listaCrismandosOriginal.value,
            diasComChamada = viewModel.diasComChamada.value,
            todasPresencas = presencasAtualizadas,
            dataLimite = viewModel.dataDeHoje
        )

        withContext(Dispatchers.Main) { compartilharPdf(context, "Compartilhar Diário de Presenças", pdfFile) }
    }
}

/** Gera as fichas dos crismandos (PDF) e abre o compartilhamento. */
fun exportarFichas(viewModel: MainViewModel, context: Context) {
    viewModel.viewModelScope.launch(Dispatchers.IO) {
        val pdf = PdfFichasGenerator.gerarPdfFichas(context, viewModel.listaCrismandosOriginal.value)
        withContext(Dispatchers.Main) { compartilharPdf(context, "Compartilhar Fichas em PDF", pdf) }
    }
}

private fun rotuloFiltroPresenca(filtro: FiltroPresenca): String = when (filtro) {
    FiltroPresenca.TODOS -> "Todos"
    FiltroPresenca.PRESENTES -> "Presentes"
    FiltroPresenca.AUSENTES -> "Ausentes"
}
