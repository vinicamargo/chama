package com.example.chama.ui.components.eventos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.components.financeiro.SeletorOpcao
import com.example.chama.domain.eventos.PessoaDisponivel
import com.example.chama.domain.eventos.chaveBusca
import com.example.chama.domain.eventos.opcoesDeOnibus
import com.example.chama.domain.eventos.pedeRg
import com.example.chama.domain.eventos.primeiroOnibusComVaga
import com.example.chama.domain.eventos.rotulo
import com.example.chama.domain.eventos.temCozinha
import kotlinx.coroutines.launch

/**
 * Escolha de quem entra no evento. A marcação vale entre as abas, e o lote todo vai para o mesmo ônibus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetInscrever(
    evento: Evento,
    /** Inscrições deste evento. */
    inscricoes: List<Inscricao>,
    disponiveis: List<PessoaDisponivel>,
    nomesExternos: List<String>,
    /** Cria o externo e devolve o id, para já deixá-lo marcado. */
    onAdicionarExterno: suspend (Externo) -> Long,
    onInscrever: (pessoas: List<Pair<TipoParticipante, Long>>, onibus: Int?) -> Unit,
    onFechar: () -> Unit
) {
    var aba by remember { mutableStateOf(TipoParticipante.CRISMANDO) }
    var busca by remember { mutableStateOf("") }
    var marcados by remember { mutableStateOf(emptySet<Pair<TipoParticipante, Long>>()) }
    var onibus by remember { mutableStateOf(primeiroOnibusComVaga(evento, inscricoes)) }
    var criandoExterno by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val estado = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    val termo = chaveBusca(busca)
    val lista = disponiveis.filter { it.tipo == aba && termo in chaveBusca(it.nome) }

    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Inscrever", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TipoParticipante.entries.forEachIndexed { i, tipo ->
                    SegmentedButton(
                        selected = aba == tipo,
                        onClick = { aba = tipo },
                        shape = SegmentedButtonDefaults.itemShape(i, TipoParticipante.entries.size),
                        icon = {}
                    ) { Text(if (tipo == TipoParticipante.COLABORADOR) "Colaboradores" else "${tipo.rotulo}s", maxLines = 1) }
                }
            }
            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it },
                placeholder = { Text("Buscar por nome") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (aba == TipoParticipante.EXTERNO) {
                TextButton(onClick = { criandoExterno = true }) { Text("+ Novo externo") }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (lista.isEmpty()) {
                    item {
                        Text(
                            "Ninguém para inscrever aqui.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                items(lista, key = { "${it.tipo}-${it.pessoaId}" }) { pessoa ->
                    val chave = pessoa.tipo to pessoa.pessoaId
                    val marcado = chave in marcados
                    ListItem(
                        headlineContent = { Text(pessoa.nome) },
                        leadingContent = { Checkbox(checked = marcado, onCheckedChange = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.toggleable(value = marcado) {
                            marcados = if (it) marcados + chave else marcados - chave
                        }
                    )
                }
            }
            if (evento.quantidadeOnibus > 0) {
                SeletorOpcao(
                    rotulo = "Ônibus",
                    opcoes = opcoesDeOnibus(evento, inscricoes),
                    selecionado = onibus,
                    onSelecionar = { onibus = it }
                )
            }
            Button(
                onClick = { onInscrever(marcados.toList(), onibus) },
                enabled = marcados.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Inscrever (${marcados.size})") }
        }
    }

    if (criandoExterno) {
        DialogExterno(
            outrosNomes = nomesExternos,
            onSalvar = { externo ->
                criandoExterno = false
                busca = ""
                scope.launch {
                    val id = onAdicionarExterno(externo)
                    marcados = marcados + (TipoParticipante.EXTERNO to id)
                }
            },
            onFechar = { criandoExterno = false },
            comRg = pedeRg(evento.tipo),
            comCuidados = temCozinha(evento.tipo)
        )
    }
}
