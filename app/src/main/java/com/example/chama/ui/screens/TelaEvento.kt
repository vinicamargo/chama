package com.example.chama.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.chama.ui.EventosViewModel
import com.example.chama.ui.components.eventos.SheetEvento
import com.example.chama.ui.components.eventos.periodoEvento
import java.time.LocalDate

/** Um evento. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaEvento(viewModel: EventosViewModel, eventoId: Long, hoje: LocalDate, onVoltar: () -> Unit) {
    val eventos by viewModel.eventos.collectAsState()
    val evento = eventos.find { it.eventoId == eventoId }
    var editando by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(evento?.nome.orEmpty(), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    if (evento != null) {
                        IconButton(onClick = { editando = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar evento")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (evento == null) return@Scaffold
        ListItem(
            headlineContent = { Text(periodoEvento(evento)) },
            supportingContent = { Text(listOfNotNull(evento.tipo.rotulo, evento.local).joinToString(" · ")) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }

    if (editando && evento != null) {
        SheetEvento(
            original = evento,
            hoje = hoje,
            onSalvar = {
                viewModel.salvarEvento(it, evento)
                editando = false
            },
            onFechar = { editando = false }
        )
    }
}
