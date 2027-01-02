package com.example.chama.ui.components.painel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.domain.rifas.formatarReais
import com.example.chama.domain.rifas.FiltroDevolucao
import com.example.chama.domain.rifas.StatusBloco
import com.example.chama.utils.ContatoUtils
import com.example.chama.domain.painel.AlertasPainel
import com.example.chama.domain.painel.FrequenciaEquipe
import com.example.chama.domain.painel.ResumoRifasPainel
import com.example.chama.domain.painel.pontosPresencaEquipe
import com.example.chama.ui.theme.VerdeWhatsApp


/** Atalho de WhatsApp com a mensagem já escrita (listas do Painel). */
@Composable
fun BotaoWhatsAppPainel(
    telefone: String,
    mensagem: String,
    descricao: String
) {
    val context = LocalContext.current
    IconButton(
        onClick = { ContatoUtils.abrirWhatsApp(context, telefone, mensagem) },
        modifier = Modifier.size(36.dp),
        colors = IconButtonDefaults.iconButtonColors(contentColor = VerdeWhatsApp)
    ) {
        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = descricao, modifier = Modifier.size(20.dp))
    }
}

/** Uma linha do alerta: texto e o atalho ao tocar. */
data class LinhaAlertaPainel(val texto: String, val onClick: () -> Unit)

/** Alerta dos crismandos: faltas e certidões pendentes. */
@Composable
fun CardAlertasPainel(
    alertas: AlertasPainel,
    onVerFaltas: () -> Unit,
    onVerCertidoes: () -> Unit,
    modifier: Modifier = Modifier
) {
    CardAlerta(
        linhas = listOfNotNull(
            alertas.crismandosComMuitasFaltas.takeIf { it > 0 }?.let { n ->
                LinhaAlertaPainel(
                    (if (n == 1) "1 crismando" else "$n crismandos") + " com ${alertas.limiteFaltas} ou mais faltas",
                    onVerFaltas
                )
            },
            alertas.certidoesPendentes.takeIf { it > 0 }?.let { n ->
                LinhaAlertaPainel(
                    if (n == 1) "1 certidão de batismo pendente" else "$n certidões de batismo pendentes",
                    onVerCertidoes
                )
            }
        ),
        modifier = modifier
    )
}

/** Card "Precisa de atenção" do topo de cada visão. Some quando não há linhas. */
@Composable
fun CardAlerta(
    linhas: List<LinhaAlertaPainel>,
    modifier: Modifier = Modifier
) {
    if (linhas.isEmpty()) return
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = "Precisa de atenção",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            linhas.forEach { LinhaAlerta(texto = it.texto, onClick = it.onClick) }
        }
    }
}

@Composable
private fun LinhaAlerta(texto: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Ver lista", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

/** Valores e situação dos blocos; cada linha abre a tela de Rifas já filtrada. */
@Composable
fun CardResumoRifasPainel(
    resumo: ResumoRifasPainel,
    onAbrirRifas: (StatusBloco?, FiltroDevolucao?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (resumo.totalBlocos == 0) return
    CardPainelGrafico(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Rifas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { onAbrirRifas(null, null) }) { Text("Abrir rifas") }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ValorRotulado("Recebido", formatarReais(resumo.valorRecebido), MaterialTheme.colorScheme.primary)
                ValorRotulado("A receber", formatarReais(resumo.valorAReceber), MaterialTheme.colorScheme.error, Alignment.End)
            }
            LinearProgressIndicator(
                progress = { resumo.progressoRecebido },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        Column {
            LinhaAtalhoRifas("Blocos sem nenhuma rifa paga", resumo.blocosPendentes) {
                onAbrirRifas(StatusBloco.PENDENTE, null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            LinhaAtalhoRifas("Blocos pagos em parte", resumo.blocosParciais) {
                onAbrirRifas(StatusBloco.PARCIAL, null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            LinhaAtalhoRifas("Blocos ainda não devolvidos", resumo.blocosADevolver) {
                onAbrirRifas(null, FiltroDevolucao.A_DEVOLVER)
            }
        }
    }
}

@Composable
private fun ValorRotulado(
    rotulo: String,
    valor: String,
    cor: Color,
    alinhamento: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alinhamento) {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cor)
    }
}

@Composable
private fun LinhaAtalhoRifas(texto: String, quantidade: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = quantidade > 0, onClickLabel = "Ver na tela de rifas", onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("$quantidade", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (quantidade > 0) 0.6f else 0.2f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Frequência dos colaboradores: percentual geral e lista de quem mais veio. */
@Composable
fun CardFrequenciaEquipe(
    frequencia: FrequenciaEquipe,
    onColaboradorClick: (Colaborador) -> Unit,
    modifier: Modifier = Modifier
) {
    if (frequencia.pessoas.isEmpty()) return
    var expandido by remember { mutableStateOf(false) }
    val exibidas = if (expandido) frequencia.pessoas else frequencia.pessoas.take(5)

    CardPainelGrafico(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Frequência da Equipe",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${frequencia.pessoas.size} colaboradores",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "%.0f%%".format(frequencia.porcentagemGeral),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Column {
            exibidas.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onColaboradorClick(item.colaborador) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.colaborador.nome,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (item.presentes == 1) "1 presença" else "${item.presentes} presenças",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = " (%.0f%%)".format(item.porcentagemPresenca),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (index < exibidas.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }

        if (frequencia.pessoas.size > 5) {
            TextButton(onClick = { expandido = !expandido }, modifier = Modifier.align(Alignment.End)) {
                Text(if (expandido) "Ver menos" else "Ver todos (${frequencia.pessoas.size})")
            }
        }
    }
}

/** Presença da equipe nos últimos encontros (quantos vieram em cada um). */
@Composable
fun CardPresencaEquipePorEncontro(
    totalColaboradores: Int,
    presencas: List<PresencaColaborador>,
    encontros: List<String>,
    modifier: Modifier = Modifier
) {
    if (totalColaboradores == 0 || encontros.isEmpty()) return

    val pontos = remember(totalColaboradores, presencas, encontros) {
        pontosPresencaEquipe(totalColaboradores, presencas, encontros)
    }

    CardPainelGrafico(modifier = modifier) {
        Text(
            text = "Presença por Encontro",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        GraficoBarrasFrequencia(
            pontos = pontos,
            titulo = "Presença da equipe nos últimos encontros",
            modifier = Modifier
                .fillMaxWidth()
                .height(135.dp)
        )
    }
}
