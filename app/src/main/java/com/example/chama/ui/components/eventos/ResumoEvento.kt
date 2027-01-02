package com.example.chama.ui.components.eventos

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.TipoEvento
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.utils.PdfPassageirosGenerator
import com.example.chama.domain.eventos.Participante
import com.example.chama.domain.eventos.ResumoFinanceiroEvento
import com.example.chama.domain.eventos.SituacaoPagamento
import com.example.chama.domain.eventos.cuidados
import com.example.chama.domain.eventos.listaCozinha
import com.example.chama.domain.eventos.listaPagamentos
import com.example.chama.domain.eventos.listaPassageiros
import com.example.chama.domain.eventos.ocupacaoOnibus
import com.example.chama.domain.eventos.onibusDe
import com.example.chama.domain.eventos.participantesComCuidados
import com.example.chama.domain.eventos.pedeRg
import com.example.chama.domain.eventos.periodoEvento
import com.example.chama.domain.eventos.rotulo
import com.example.chama.domain.eventos.rotuloInscritos
import com.example.chama.domain.eventos.temCozinha
import com.example.chama.domain.eventos.tituloListaDeQuemVai
import com.example.chama.ui.theme.sucesso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class ListaEvento(val rotulo: String, val dadosSensiveis: Boolean) {
    PASSAGEIROS("Lista de passageiros", true),
    COZINHA("Lista da cozinha", true),
    PAGAMENTOS("Lista de pagamentos", false)
}

/** Os números do evento, os cuidados com cada um e as listas para compartilhar. */
@Composable
fun ResumoEvento(
    evento: Evento,
    participantes: List<Participante>,
    /** Pela inscricaoId. */
    situacoes: Map<Long, SituacaoPagamento>,
    /** Nulo quando o evento não cobra. */
    financeiro: ResumoFinanceiroEvento?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val romaria = evento.tipo == TipoEvento.ROMARIA
    val cozinha = temCozinha(evento.tipo)
    var confirmando by remember { mutableStateOf<ListaEvento?>(null) }
    val vao = participantes.filter { !it.inscricao.desistiu }
    val comCuidados = participantesComCuidados(participantes)

    /** A lista de quem vai muda de nome no retiro (retirantes). */
    fun rotuloDaLista(lista: ListaEvento) =
        if (lista == ListaEvento.PASSAGEIROS) tituloListaDeQuemVai(evento.tipo) else lista.rotulo

    fun compartilhar(lista: ListaEvento) {
        if (lista == ListaEvento.PASSAGEIROS && romaria) {
            scope.launch {
                val pdf = withContext(Dispatchers.IO) {
                    PdfPassageirosGenerator.gerarPdf(context, evento, participantes)
                }
                compartilharPdf(context, rotuloDaLista(lista), pdf)
            }
            return
        }
        val texto = when (lista) {
            ListaEvento.PASSAGEIROS -> listaPassageiros(evento, participantes)
            ListaEvento.COZINHA -> listaCozinha(evento, participantes)
            ListaEvento.PAGAMENTOS -> listaPagamentos(evento, participantes, situacoes, financeiro ?: return)
        }
        compartilharTexto(context, rotuloDaLista(lista), texto)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            listOfNotNull(evento.tipo.rotulo, periodoEvento(evento), evento.local).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CardResumo("${rotuloInscritos(evento.tipo)}: ${vao.size}") {
            TipoParticipante.entries.forEach { tipo ->
                LinhaResumo(tipo.rotulo, vao.count { it.inscricao.tipo == tipo }.toString())
            }
            LinhaResumo("Presentes", "${vao.count { it.inscricao.presente }} de ${vao.size}")
            LinhaResumo("Desistentes", (participantes.size - vao.size).toString())
        }

        if (evento.quantidadeOnibus > 0) {
            CardResumo("Ônibus") {
                val lugares = evento.lugaresPorOnibus
                ocupacaoOnibus(vao.map { it.inscricao }, evento.quantidadeOnibus).forEach { (numero, ocupados) ->
                    val presentes = vao.count {
                        it.inscricao.presente && onibusDe(it.inscricao, evento.quantidadeOnibus) == numero
                    }
                    val lotacao = listOfNotNull(ocupados, lugares).joinToString("/")
                    LinhaResumo("Ônibus $numero", "$lotacao · $presentes ${if (presentes == 1) "presente" else "presentes"}")
                    if (lugares != null && lugares > 0) {
                        LinearProgressIndicator(
                            progress = { (ocupados.toFloat() / lugares).coerceAtMost(1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                LinhaResumo(
                    "Sem ônibus",
                    vao.count { onibusDe(it.inscricao, evento.quantidadeOnibus) == null }.toString()
                )
            }
        }

        financeiro?.let {
            CardResumo("Pagamentos") {
                LinhaResumo("Esperado", formatarReais(it.esperadoCentavos))
                Row {
                    Text("Arrecadado", modifier = Modifier.weight(1f))
                    Text(formatarReais(it.arrecadadoCentavos), color = MaterialTheme.colorScheme.sucesso, fontWeight = FontWeight.SemiBold)
                }
                LinhaResumo("Faltando", formatarReais(it.faltandoCentavos))
                LinhaResumo("Pessoas com pagamento pendente", it.pendentes.toString())
            }
        }

        if (cozinha) {
            CardResumo("Cozinha e cuidados") {
                if (comCuidados.isEmpty()) {
                    Text("Ninguém com restrição alimentar ou necessidade especial.")
                }
                comCuidados.forEach {
                    Column {
                        Text(it.nome, fontWeight = FontWeight.SemiBold)
                        Text(cuidados(it), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        CardResumo("Compartilhar") {
            ListaEvento.entries
                .filter { it != ListaEvento.PAGAMENTOS || financeiro != null }
                .filter { it != ListaEvento.COZINHA || cozinha }
                .forEach { lista ->
                    BotaoContorno(
                        onClick = { if (lista.dadosSensiveis) confirmando = lista else compartilhar(lista) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Text(rotuloDaLista(lista), modifier = Modifier.padding(start = 8.dp))
                    }
                }
        }
    }

    confirmando?.let { lista ->
        AlertDialog(
            onDismissRequest = { confirmando = null },
            title = { Text(rotuloDaLista(lista)) },
            text = {
                val dados = when (lista) {
                    ListaEvento.COZINHA -> "saúde"
                    else -> if (pedeRg(evento.tipo)) "RG e contatos" else "contatos"
                }
                Text("Esta lista tem dados pessoais ($dados) de menores. Compartilhe só com quem precisa.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmando = null
                    compartilhar(lista)
                }) { Text("Compartilhar") }
            },
            dismissButton = { TextButton(onClick = { confirmando = null }) { Text("Cancelar") } }
        )
    }
}

private fun compartilharTexto(context: Context, titulo: String, texto: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    context.startActivity(Intent.createChooser(intent, titulo))
}

private fun compartilharPdf(context: Context, titulo: String, arquivo: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", arquivo)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, titulo))
}

@Composable
private fun CardResumo(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            conteudo()
        }
    }
}

@Composable
private fun LinhaResumo(rotulo: String, valor: String) {
    Row {
        Text(rotulo, modifier = Modifier.weight(1f))
        Text(valor, fontWeight = FontWeight.SemiBold)
    }
}
