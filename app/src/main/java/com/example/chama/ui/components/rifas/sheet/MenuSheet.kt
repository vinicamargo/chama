package com.example.chama.ui.components.rifas.sheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Rifa
import com.example.chama.data.model.PessoaVendedora
import com.example.chama.ui.MainViewModel
import com.example.chama.ui.components.rifas.PRECO_RIFA
import com.example.chama.ui.components.rifas.formatarReais
import com.example.chama.ui.components.rifas.mensagemCobranca
import com.example.chama.utils.ContatoUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val VerdeWhatsApp = Color(0xFF25D366)
private val VerdeAcertado = Color(0xFF2E7D32)

private fun formatarData(iso: String): String =
    runCatching { LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) }.getOrDefault(iso)

@Composable
fun MenuSheet(
    viewModel: MainViewModel,
    onAlterarVendedor: () -> Unit,
    onRemoverVendedor: () -> Unit,
    onAlternarIsPago: () -> Unit,
    rifaSelecionada: Rifa,
    rifasPagas: Int = 0,
    totalRifas: Int = 10,
    devolvidoEm: String? = null,
    onAlternarDevolucao: () -> Unit = {}
) {
    val context = LocalContext.current
    val mapaVendedores by viewModel.mapaVendedores.collectAsState()
    val todasRifas by viewModel.listaRifas.collectAsState()

    val vendedor = rifaSelecionada.vendedorId?.let(mapaVendedores::get)
    // Pendências de todos os blocos do vendedor, não só deste
    val pendentesDoVendedor = remember(todasRifas, vendedor?.id) {
        vendedor?.let { v -> todasRifas.filter { it.vendedorId == v.id && !it.estaPaga } }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Gerenciar bloco ${rifaSelecionada.bloco}",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )

            if (vendedor != null && devolvidoEm != null && rifasPagas == totalRifas) {
                Text(
                    text = "Acertado: pago e devolvido",
                    style = MaterialTheme.typography.labelLarge,
                    color = VerdeAcertado,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (vendedor == null) {
                Text(
                    text = "Sem vendedor",
                    modifier = Modifier.padding(top = 12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (vendedor != null) {
            CartaoVendedor(
                vendedor = vendedor,
                modifier = Modifier.padding(top = 12.dp),
                onLigar = { ContatoUtils.ligar(context, it) },
                onWhatsApp = { ContatoUtils.abrirWhatsApp(context, it) }
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )

        MenuSheetItem(
            titulo = "${if (rifaSelecionada.vendedorId == null) "Vincular" else ("Alterar")} vendedor",
            subtitulo = "Vincular crismando, colaborador ou vendedor externo",
            onClick = onAlterarVendedor
        )

        if (vendedor != null) {
            MenuSheetItem(
                titulo = "Remover vendedor",
                subtitulo = "Remover vendedor vinculado",
                onClick = onRemoverVendedor
            )

            MenuSheetItem(
                titulo = "Registrar pagamento",
                subtitulo = when (rifasPagas) {
                    0 -> "Nenhuma rifa paga ainda"
                    totalRifas -> "Bloco totalmente pago"
                    else -> "$rifasPagas de $totalRifas rifas pagas"
                },
                onClick = onAlternarIsPago
            )

            MenuSheetItem(
                titulo = if (devolvidoEm == null) "Marcar como devolvido" else "Desfazer devolução",
                subtitulo = devolvidoEm?.let { "Devolvido em ${formatarData(it)}" }
                    ?: "O bloco voltou para a coordenação (não muda os pagamentos)",
                onClick = onAlternarDevolucao
            )

            if (pendentesDoVendedor.isNotEmpty()) {
                val celular = vendedor.celular
                val qtd = pendentesDoVendedor.size
                MenuSheetItem(
                    titulo = "Cobrar pelo WhatsApp",
                    subtitulo = if (celular == null) {
                        "Sem celular cadastrado"
                    } else {
                        "${if (qtd == 1) "1 rifa pendente" else "$qtd rifas pendentes"} · " +
                            formatarReais(qtd * PRECO_RIFA) +
                            if (vendedor.celularDoResponsavel) " · para o responsável" else ""
                    },
                    enabled = celular != null,
                    onClick = {
                        celular?.let {
                            ContatoUtils.abrirWhatsApp(
                                context,
                                it,
                                mensagemCobranca(vendedor.nome, pendentesDoVendedor, responsavel = vendedor.celularDoResponsavel)
                            )
                        }
                    }
                )
            }
        }
    }
}

/** Nome, tipo e celular do vendedor, com atalhos de WhatsApp e ligação. */
@Composable
private fun CartaoVendedor(
    vendedor: PessoaVendedora,
    onLigar: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val celular = vendedor.celular
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vendedor.nome,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                val detalhe = buildString {
                    append(vendedor.tipo.rotulo)
                    append(" · ")
                    if (celular == null) {
                        append("sem celular")
                    } else {
                        append(ContatoUtils.formatar(celular))
                        if (vendedor.celularDoResponsavel) append(" (responsável)")
                    }
                }
                Text(
                    text = detalhe,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (celular != null) {
                Spacer(modifier = Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = { onWhatsApp(celular) },
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = VerdeWhatsApp.copy(alpha = 0.15f),
                        contentColor = VerdeWhatsApp
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp de ${vendedor.nome}", modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = { onLigar(celular) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Ligar para ${vendedor.nome}", modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
