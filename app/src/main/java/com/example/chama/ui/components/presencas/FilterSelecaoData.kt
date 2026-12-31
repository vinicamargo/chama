package com.example.chama.ui.components.presencas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.MainViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LocalePtBr = Locale("pt", "BR")
private val FormatoBarra = DateTimeFormatter.ofPattern("EEE, dd 'de' MMMM", LocalePtBr)
private val FormatoLista = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", LocalePtBr)
private val FormatoCurto = DateTimeFormatter.ofPattern("dd/MM", LocalePtBr)

/** Presentes e inscritos de um encontro (quem não estava inscrito não entra na conta). */
data class ResumoEncontro(val presentes: Int, val inscritos: Int)

fun resumoDoEncontro(presencas: List<Presenca>): ResumoEncontro {
    val inscritos = presencas.filter { it.status != StatusPresenca.NAO_INSCRITO }
    return ResumoEncontro(
        presentes = inscritos.count { it.status == StatusPresenca.PRESENTE },
        inscritos = inscritos.size
    )
}

/**
 * Barra de encontro: setas para o anterior/seguinte e toque na data para a lista completa
 * (mais recente primeiro, com presentes/inscritos de cada encontro).
 */
@Composable
fun FilterSelecaoData(
    viewModel: MainViewModel,
    modifier: Modifier
) {
    val diasDeCrismaStrings by viewModel.diasComChamada.collectAsState(initial = emptyList())
    val diaSelecionadoString by viewModel.diaSelecionado.collectAsState()
    val todasPresencas by viewModel.todasPresencas.collectAsState()

    // Encontros até hoje, do mais antigo para o mais recente
    val encontros = remember(diasDeCrismaStrings, viewModel.dataDeHoje) {
        diasDeCrismaStrings.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .filter { it <= viewModel.dataDeHoje }
            .sorted()
    }
    val resumoPorData = remember(todasPresencas) {
        todasPresencas.groupBy { it.data }.mapValues { (_, lista) -> resumoDoEncontro(lista) }
    }

    val dataSelecionada = remember(diaSelecionadoString) {
        runCatching { LocalDate.parse(diaSelecionadoString) }.getOrNull()
    }
    val indice = encontros.indexOf(dataSelecionada)
    val maisRecente = encontros.lastOrNull()
    val isEncontroAnterior = maisRecente != null && dataSelecionada != null && dataSelecionada != maisRecente

    var listaAberta by remember { mutableStateOf(false) }
    var larguraBarra by remember { mutableIntStateOf(0) }

    fun irPara(data: LocalDate) = viewModel.alterarData(data.toString())

    val corFundo = if (isEncontroAnterior) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest
    val corConteudo = if (isEncontroAnterior) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.onSizeChanged { larguraBarra = it.width }) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = corFundo,
                contentColor = corConteudo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.heightIn(min = 52.dp)
                ) {
                    val coresSeta = IconButtonDefaults.iconButtonColors(
                        contentColor = corConteudo,
                        disabledContentColor = corConteudo.copy(alpha = 0.3f)
                    )
                    IconButton(
                        onClick = { encontros.getOrNull(indice - 1)?.let(::irPara) },
                        enabled = indice > 0,
                        colors = coresSeta
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Encontro anterior")
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Escolher encontro",
                                    enabled = encontros.isNotEmpty()
                                ) { listaAberta = true }
                                .padding(vertical = 6.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Text(
                                    text = dataSelecionada?.format(FormatoBarra)?.capitalizar() ?: "Nenhum encontro",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (indice >= 0) {
                                    Text(
                                        text = "Encontro ${indice + 1} de ${encontros.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = corConteudo.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { encontros.getOrNull(indice + 1)?.let(::irPara) },
                        enabled = indice in 0 until encontros.lastIndex,
                        colors = coresSeta
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo encontro")
                    }
                }
            }

            ListaEncontros(
                aberta = listaAberta,
                encontros = encontros,
                selecionado = dataSelecionada,
                resumoPorData = resumoPorData,
                largura = with(LocalDensity.current) { larguraBarra.toDp() },
                onFechar = { listaAberta = false },
                onEscolher = {
                    listaAberta = false
                    irPara(it)
                }
            )
        }

        // Evita marcar presença num encontro antigo sem perceber
        if (isEncontroAnterior) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 2.dp)
            ) {
                Text(
                    text = "Encontro anterior",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { irPara(maisRecente) }) {
                    Icon(Icons.Default.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ir para o mais recente (${maisRecente.format(FormatoCurto)})")
                }
            }
        }
    }
}

@Composable
private fun ListaEncontros(
    aberta: Boolean,
    encontros: List<LocalDate>,
    selecionado: LocalDate?,
    resumoPorData: Map<String, ResumoEncontro>,
    largura: Dp,
    onFechar: () -> Unit,
    onEscolher: (LocalDate) -> Unit
) {
    DropdownMenu(
        expanded = aberta,
        onDismissRequest = onFechar,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(largura)
    ) {
        encontros.asReversed().forEachIndexed { i, data ->
            val numero = encontros.size - i
            val resumo = resumoPorData[data.toString()]
            val atual = data == selecionado
            DropdownMenuItem(
                leadingIcon = {
                    if (atual) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    else Spacer(modifier = Modifier.size(18.dp))
                },
                text = {
                    Column {
                        Text(
                            text = data.format(FormatoLista),
                            fontWeight = if (atual) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = "Encontro $numero",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                trailingIcon = {
                    if (resumo != null && resumo.inscritos > 0) {
                        Text(
                            text = "${resumo.presentes}/${resumo.inscritos}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics {
                                contentDescription = "${resumo.presentes} presentes de ${resumo.inscritos}"
                            }
                        )
                    }
                },
                onClick = { onEscolher(data) }
            )
        }
    }
}

private fun String.capitalizar(): String = replaceFirstChar { it.titlecase(LocalePtBr) }
