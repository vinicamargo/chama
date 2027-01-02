package com.example.chama.ui.components.crismandos.dialog

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import com.example.chama.data.entity.Crismando
import com.example.chama.domain.pessoas.FormularioCrismando
import com.example.chama.ui.components.crismandos.CamposCrismando

/** Cadastro de crismando. A edição é feita na própria ficha (DetalhesCrismando), com os mesmos campos. */
@Composable
fun DialogNovoCrismando(
    corDestaque: Color = MaterialTheme.colorScheme.primary,
    /** Salva e responde com null (deu certo, o diálogo fecha) ou com a mensagem de erro do CPF. */
    onSalvar: (crismando: Crismando, onResultado: (erro: String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var formulario by remember { mutableStateOf(FormularioCrismando.novo()) }
    var erroCpf by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    // O campo de CPF fica no topo: rola até ele para o aviso aparecer
    LaunchedEffect(erroCpf) {
        if (erroCpf != null) scrollState.animateScrollTo(0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        // O formulário é mais alto que a tela: encolhe entre a barra de status e o teclado,
        // para Salvar e Cancelar continuarem visíveis
        modifier = Modifier.safeDrawingPadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = {
            Text(
                text = "Novo Crismando",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            CamposCrismando(
                formulario = formulario,
                onAlterar = { novo ->
                    if (novo.cpf != formulario.cpf) erroCpf = null
                    formulario = novo
                },
                erroCpf = erroCpf,
                corDestaque = corDestaque,
                modifier = Modifier.verticalScroll(scrollState)
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (formulario.podeSalvar) {
                        onSalvar(formulario.aplicarEm(Crismando(nome = ""))) { erro ->
                            if (erro == null) onDismiss() else erroCpf = erro
                        }
                    }
                }
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold, color = corDestaque)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
