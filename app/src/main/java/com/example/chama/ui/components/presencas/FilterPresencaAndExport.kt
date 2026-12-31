package com.example.chama.ui.components.presencas

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import com.example.chama.FiltroPresenca
import com.example.chama.ui.MainViewModel
import com.example.chama.utils.ModoPresenca
import com.example.chama.ui.components.common.AlturaFiltroCompacto
import com.example.chama.ui.components.common.CampoBuscaCompacto
import com.example.chama.ui.components.common.DropdownFiltroCompacto
import com.example.chama.utils.PdfPresencaGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun FilterPresencaAndExport(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val filtroSelecionado by viewModel.filtroPresencaSelecionado
    val textoBusca by viewModel.filtroNomeSelecionado
    val modoColaboradores = viewModel.modoPresenca.value == ModoPresenca.COLABORADORES
    val presentesCrismandos by viewModel.totalPresentes.collectAsState()
    val ausentesCrismandos by viewModel.totalAusentes.collectAsState()
    val presentesColaboradores by viewModel.totalPresentesColaboradores.collectAsState()
    val totalColaboradores = viewModel.listaColaboradores.collectAsState().value.size
    // Total da turma no chip "Todos": permite conferir presentes + ausentes = total
    // sem adicionar nenhuma linha nova na tela.
    val totalTurma = viewModel.listaCrismandosOriginal.collectAsState().value.size
    // Contagens da lista exibida (crismandos ou colaboradores)
    val totalCrismandos = if (modoColaboradores) totalColaboradores else totalTurma
    val totalPresentes = if (modoColaboradores) presentesColaboradores else presentesCrismandos
    val totalAusentes = if (modoColaboradores) totalColaboradores - presentesColaboradores else ausentesCrismandos

    var mostrarOpcoesExport by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Row(
        modifier = modifier.fillMaxWidth(),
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
            onSelecionar = { viewModel.alterarFiltroPresenca(it) }
        )

        // Botão que abre as opções de exportação
        FilledTonalIconButton(
            onClick = { mostrarOpcoesExport = true },
            shape = RoundedCornerShape(12.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color(0x9C1C6914),
                contentColor = Color.White
            ),
            modifier = Modifier.size(AlturaFiltroCompacto)
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Exportar Relatórios",
                modifier = Modifier.size(18.dp)
            )
        }
    }

    // Modal de escolha de exportação
    if (mostrarOpcoesExport) {
        AlertDialog(
            onDismissRequest = { mostrarOpcoesExport = false },
            title = {
                Text(
                    text = "Exportar Documentos",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Selecione o documento que deseja gerar e compartilhar:",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = {
                            mostrarOpcoesExport = false
                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                val presencasAtualizadas = viewModel.obterTodasPresencasAtualizadas()

                                val pdfFile = PdfPresencaGenerator.gerarPdfPresencas(
                                    context = context,
                                    crismandos = viewModel.listaCrismandosOriginal.value,
                                    diasComChamada = viewModel.diasComChamada.value,
                                    todasPresencas = presencasAtualizadas,
                                    dataLimite = viewModel.dataDeHoje
                                )

                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    pdfFile
                                )

                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, "Compartilhar Diário de Presenças")
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Diário de Presenças (PDF)")
                    }

                    // Opção 2: Fichas Cadastrais dos Crismandos (HTML/Impressão)
                    Button(
                        onClick = {
                            mostrarOpcoesExport = false
                            viewModel.exportarFichasPdf(context)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Fichas Cadastrais (PDF)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mostrarOpcoesExport = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun rotuloFiltroPresenca(filtro: FiltroPresenca): String = when (filtro) {
    FiltroPresenca.TODOS -> "Todos"
    FiltroPresenca.PRESENTES -> "Presentes"
    FiltroPresenca.AUSENTES -> "Ausentes"
}
