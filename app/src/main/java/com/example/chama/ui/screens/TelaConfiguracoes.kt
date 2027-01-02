package com.example.chama.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import com.example.chama.BuildConfig
import com.example.chama.data.PreferenciasApp
import com.example.chama.ui.BackupViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaConfiguracoes(
    viewModel: BackupViewModel,
    preferencias: PreferenciasApp,
    onVoltar: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val limiteFaltas by preferencias.limiteFaltasAlerta.collectAsStateWithLifecycle()

    // Arquivo escolhido aguardando confirmação (e o resumo lido do manifest, se houver)
    var backupPendente by remember { mutableStateOf<Pair<Uri, String?>?>(null) }
    val seletorBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { scope.launch { backupPendente = it to viewModel.resumoDoBackup(context, it) } }
    }

    backupPendente?.let { (uri, resumo) ->
        AlertDialog(
            onDismissRequest = { backupPendente = null },
            title = { Text("Importar backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (resumo != null) Text(resumo)
                    Text(
                        "Todos os dados atuais do aparelho (crismandos, presenças, colaboradores, rifas, financeiro e eventos) " +
                            "serão substituídos pelos do backup. Isso não pode ser desfeito.",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    backupPendente = null
                    viewModel.importarBackupZip(context, uri) { _, mensagem ->
                        Toast.makeText(context, mensagem, Toast.LENGTH_LONG).show()
                    }
                }) { Text("Substituir dados") }
            },
            dismissButton = {
                TextButton(onClick = { backupPendente = null }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            TituloSecao("Painel")
            ListItem(
                leadingContent = { Icon(Icons.Default.WarningAmber, contentDescription = null) },
                headlineContent = { Text("Alerta de faltas") },
                supportingContent = {
                    Text("O Painel avisa quando um crismando chega a $limiteFaltas ou mais faltas.")
                },
                trailingContent = {
                    SeletorNumero(
                        valor = limiteFaltas,
                        minimo = PreferenciasApp.LIMITE_FALTAS_MINIMO,
                        maximo = PreferenciasApp.LIMITE_FALTAS_MAXIMO,
                        rotulo = "faltas para o alerta",
                        onAlterar = preferencias::definirLimiteFaltasAlerta
                    )
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            TituloSecao("Backup")
            ListItem(
                leadingContent = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                headlineContent = { Text("Exportar backup") },
                supportingContent = {
                    Text(
                        "Gera um arquivo .zip com todos os dados do app (crismandos, presenças, " +
                            "colaboradores, rifas, devoluções, financeiro e eventos) para guardar ou enviar. " +
                            "Faça antes de trocar de aparelho."
                    )
                },
                modifier = Modifier.clickable {
                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                        val zip = viewModel.exportarBackupCompletoZip(context)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", zip)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Compartilhar backup (.zip)"))
                    }
                }
            )
            ListItem(
                leadingContent = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                headlineContent = { Text("Importar backup") },
                supportingContent = {
                    Text(
                        "Restaura um arquivo .zip exportado antes. Substitui todos os dados atuais " +
                            "do aparelho; você confirma antes de continuar."
                    )
                },
                modifier = Modifier.clickable {
                    seletorBackup.launch(
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")
                    )
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            TituloSecao("Sobre")
            ListItem(
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                headlineContent = { Text("Versão") },
                supportingContent = { Text(BuildConfig.VERSION_NAME) }
            )
        }
    }
}

@Composable
private fun TituloSecao(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** − valor + com limites; o leitor de tela anuncia o valor atual. */
@Composable
private fun SeletorNumero(
    valor: Int,
    minimo: Int,
    maximo: Int,
    rotulo: String,
    onAlterar: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onAlterar(valor - 1) }, enabled = valor > minimo) {
            Icon(Icons.Default.Remove, contentDescription = "Diminuir $rotulo")
        }
        Text(
            text = "$valor",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 24.dp)
                .semantics { contentDescription = "$valor $rotulo" }
        )
        IconButton(onClick = { onAlterar(valor + 1) }, enabled = valor < maximo) {
            Icon(Icons.Default.Add, contentDescription = "Aumentar $rotulo")
        }
    }
}
