package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.chama.ui.theme.VerdeEntrada
import com.example.chama.ui.theme.VerdeEntradaDark
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.ui.components.painel.CardPainelGrafico

/** Saldo total, por conta, e as entradas e saídas (sem transferências). */
@Composable
fun CardSaldoFinanceiro(
    contas: List<ContaFinanceira>,
    saldos: Map<Long, Long>,
    totais: TotaisFinanceiros,
    modifier: Modifier = Modifier
) {
    CardPainelGrafico(modifier = modifier) {
        CabecalhoCard("Saldo") {}
        // Total à esquerda e o saldo de cada conta ao lado, em coluna
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatarReais(saldos.values.sum()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = corDoValor(saldos.values.sum()),
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                contas.filter { it.ativa || (saldos[it.contaId] ?: 0L) != 0L }.forEach { conta ->
                    val saldo = saldos[conta.contaId] ?: 0L
                    Text(
                        "${conta.nome}  ${formatarReais(saldo)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (saldo < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ValorPequeno("Entradas", totais.entradasCentavos, corEntrada())
            ValorPequeno("Saídas", totais.saidasCentavos, MaterialTheme.colorScheme.error, Alignment.End)
        }
    }
}

/** Saldo de cada caixa e o progresso das metas. Encerrados ficam escondidos até pedir para mostrar. */
@Composable
fun CardCaixasFinanceiro(
    caixas: List<Caixa>,
    saldos: Map<Long?, Long>,
    onGerenciar: () -> Unit,
    onAbrirCaixa: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarEncerrados by rememberSaveable { mutableStateOf(false) }
    val temEncerrados = caixas.any { it.encerrado }
    val visiveis = caixas.filter { mostrarEncerrados || !it.encerrado }
    val semCaixa = saldos[null] ?: 0L

    CardPainelGrafico(modifier = modifier) {
        CabecalhoCard("Caixas") {
            TextButton(onClick = onGerenciar) { Text("Gerenciar") }
        }
        if (visiveis.isEmpty() && semCaixa == 0L) {
            Text(
                "Nenhum caixa ainda. Crie caixas para separar o dinheiro por finalidade (retiro, viagem, espórtula…).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            visiveis.forEachIndexed { i, caixa ->
                if (i > 0) DivisorSuave()
                val saldo = saldos[caixa.caixaId] ?: 0L
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClickLabel = "Abrir caixa") { onAbrirCaixa(caixa.caixaId) }
                ) {
                    LinhaValor(if (caixa.encerrado) "${caixa.nome} (encerrado)" else caixa.nome, saldo)
                    progressoMeta(caixa, saldo)?.let { BarraMeta(caixa.nome, it) }
                }
            }
            if (semCaixa != 0L) {
                if (visiveis.isNotEmpty()) DivisorSuave()
                LinhaValor("Sem caixa", semCaixa)
            }
        }
        if (temEncerrados) {
            TextButton(onClick = { mostrarEncerrados = !mostrarEncerrados }) {
                Text(if (mostrarEncerrados) "Esconder caixas encerrados" else "Mostrar caixas encerrados")
            }
        }
    }
}

@Composable
private fun BarraMeta(nome: String, progresso: ProgressoMeta) {
    val porcentagem = (progresso.fracao * 100).toInt()
    val texto = if (progresso.faltamCentavos == 0L) {
        "Meta de ${formatarReais(progresso.metaCentavos)} alcançada"
    } else {
        "$porcentagem% de ${formatarReais(progresso.metaCentavos)} · faltam ${formatarReais(progresso.faltamCentavos)}"
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Meta do caixa $nome: $texto" }
    ) {
        LinearProgressIndicator(
            progress = { progresso.fracao },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Text(texto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CabecalhoCard(titulo: String, acao: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        acao()
    }
}

@Composable
private fun LinhaValor(rotulo: String, centavos: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(rotulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
        Text(
            formatarReais(centavos),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = corDoValor(centavos)
        )
    }
}

@Composable
private fun ValorPequeno(rotulo: String, centavos: Long, cor: Color, alinhamento: Alignment.Horizontal = Alignment.Start) {
    Column(horizontalAlignment = alinhamento) {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatarReais(centavos), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cor)
    }
}

@Composable
private fun DivisorSuave() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
}

/** Verde das entradas; o vermelho das saídas é o error do tema. Tom conforme o fundo (claro ou escuro). */
@Composable
internal fun corEntrada(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) VerdeEntradaDark else VerdeEntrada

/** Saldo negativo em vermelho: é sinal de lançamento faltando. */
@Composable
internal fun corDoValor(centavos: Long): Color =
    if (centavos < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
