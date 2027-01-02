package com.example.chama.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Evento
import com.example.chama.ui.EventosViewModel
import com.example.chama.ui.components.eventos.SheetEvento
import com.example.chama.domain.eventos.eventosAbertos
import com.example.chama.domain.eventos.eventosEncerrados
import com.example.chama.domain.eventos.contagemInscritos
import com.example.chama.domain.eventos.inscritosPorEvento
import com.example.chama.domain.eventos.periodoEvento
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/** Romarias, retiros e outros encontros: os próximos e, se pedido, os encerrados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaGestaoEventos(
    viewModel: EventosViewModel,
    hoje: LocalDate,
    onAbrirEvento: (Long) -> Unit,
    onVoltar: () -> Unit
) {
    val eventos by viewModel.eventos.collectAsStateWithLifecycle()
    val inscricoes by viewModel.inscricoes.collectAsStateWithLifecycle()
    val inscritos = remember(inscricoes) { inscritosPorEvento(inscricoes) }
    val abertos = remember(eventos) { eventosAbertos(eventos) }
    val encerrados = remember(eventos) { eventosEncerrados(eventos) }
    var mostrarEncerrados by rememberSaveable { mutableStateOf(false) }
    var criando by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Eventos", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { criando = true },
                // O Material esconde o texto do botão dos leitores de tela; o nome vai no ícone
                icon = { Icon(Icons.Default.Add, contentDescription = "Novo evento") },
                text = { Text("Novo evento") }
            )
        }
    ) { innerPadding ->
        if (eventos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Nenhum evento cadastrado.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                item(key = "titulo-proximos") { TituloSecao("Próximos") }
                if (abertos.isEmpty()) {
                    item(key = "sem-proximos") {
                        Text(
                            "Nenhum evento em aberto.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                items(abertos, key = { it.eventoId }) {
                    ItemEvento(it, inscritos[it.eventoId] ?: 0) { onAbrirEvento(it.eventoId) }
                }
                if (encerrados.isNotEmpty()) {
                    item(key = "alternar-encerrados") {
                        TextButton(
                            onClick = { mostrarEncerrados = !mostrarEncerrados },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(if (mostrarEncerrados) "Ocultar encerrados" else "Mostrar encerrados")
                        }
                    }
                }
                if (mostrarEncerrados && encerrados.isNotEmpty()) {
                    item(key = "titulo-encerrados") { TituloSecao("Encerrados") }
                    items(encerrados, key = { it.eventoId }) {
                        ItemEvento(it, inscritos[it.eventoId] ?: 0) { onAbrirEvento(it.eventoId) }
                    }
                }
            }
        }
    }

    if (criando) {
        SheetEvento(
            original = null,
            hoje = hoje,
            onSalvar = {
                viewModel.salvarEvento(it)
                criando = false
            },
            onFechar = { criando = false }
        )
    }
}

@Composable
private fun TituloSecao(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun ItemEvento(evento: Evento, inscritos: Int, onClick: () -> Unit) {
    ListItem(
        overlineContent = { Text(evento.tipo.rotulo) },
        headlineContent = { Text(evento.nome, fontWeight = FontWeight.SemiBold) },
        supportingContent = {
            Text(listOfNotNull(periodoEvento(evento), evento.local).joinToString(" · "))
        },
        trailingContent = { Text(contagemInscritos(evento.tipo, inscritos)) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
