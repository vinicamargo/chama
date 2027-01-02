package com.example.chama.ui.components.rifas.sheet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chama.data.model.PessoaVendedora
import com.example.chama.ui.RifasViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ListaVendedoresSheet(
    viewModel: RifasViewModel,
    bloco: Int,
    onVendedorSelecionado: (Long?) -> Unit
){

    val vendedores by viewModel.listaVendedoresFiltrados.collectAsStateWithLifecycle()
    val textoBusca by viewModel.buscaVendedor

    var showDialog by remember { mutableStateOf(false) }
    var vendedorSelecionadoParaConfirmar by remember { mutableStateOf<PessoaVendedora?>(null) }

    val ultimaRifa = bloco * 10
    val sheetTitle = "Alterar vendedor do bloco $bloco\n(rifas ${ultimaRifa-9}-${ultimaRifa})"

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ){
        Text(
            text = sheetTitle,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp).fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 18.sp
        )

        OutlinedTextField(
            value = textoBusca,
            onValueChange = { viewModel.alterarBuscaVendedor(it) },
            label = { Text("Filtrar por nome") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                if (textoBusca.isNotEmpty()) {
                    IconButton(onClick = { viewModel.alterarBuscaVendedor("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Limpar campo"
                        )
                    }
                }
            }
        )

        Spacer(modifier = Modifier.padding(vertical = 8.dp))

        LazyColumn{
            items(vendedores){ v ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        .clickable {
                            vendedorSelecionadoParaConfirmar = v
                            showDialog = true
                        }
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp).padding(start = 12.dp)) {
                        Text(v.nome)
                        Text(
                            text = v.tipo.rotulo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                confirmButton = {
                    TextButton(onClick = {
                        onVendedorSelecionado(vendedorSelecionadoParaConfirmar!!.id)
                        showDialog = false
                    }) {
                        Text("Confirmar", color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text("Cancelar")
                    }
                },
                title = { Text("Confirmar alteração de vendedor") },
                text = { Text("Deseja vincular como vendedor ${vendedorSelecionadoParaConfirmar!!.nome} ao bloco?") }
            )
        }
    }

}