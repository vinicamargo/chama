package com.example.chama.ui.components.financeiro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.chama.ui.components.common.BotaoContorno
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import com.example.chama.domain.financeiro.FormularioLancamento
import com.example.chama.domain.financeiro.FormularioTransferencia
import com.example.chama.domain.financeiro.completarCentavos
import java.time.LocalDate

/**
 * Formulário de lançamento novo ([original] nulo) ou edição. A ordem é conta → caixa → origem/destino,
 * que lista só as do caixa escolhido (e permite criar uma nova ali mesmo).
 * Só oferece contas, caixas e categorias ativos, mais os que o lançamento já usa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetLancamento(
    original: Movimentacao?,
    hoje: LocalDate,
    contas: List<ContaFinanceira>,
    caixas: List<Caixa>,
    categorias: List<CategoriaFinanceira>,
    /** Saldo de cada caixa em cada conta, para a transferência. */
    saldos: Map<Pair<Long?, Long>, Long>,
    onSalvar: (Movimentacao) -> Unit,
    onSalvarTransferencia: (FormularioTransferencia) -> Unit,
    /** Cria a origem/destino no caixa e devolve o id, para já deixá-la escolhida. */
    onAdicionarCategoria: suspend (nome: String, tipo: TipoMovimentacao, caixaId: Long) -> Long,
    onCancelarLancamento: (motivo: String) -> Unit,
    onFechar: () -> Unit
) {
    var form by remember(original) {
        mutableStateOf(
            original?.let { FormularioLancamento.de(it) }
                ?: FormularioLancamento(data = hoje, contaId = contas.firstOrNull { it.ativa }?.contaId)
        )
    }
    // Transferência só em lançamento novo: editar uma exige cancelar e lançar de novo
    var transferindo by remember { mutableStateOf(false) }
    var tentouSalvar by remember { mutableStateOf(false) }
    var pedindoMotivo by remember { mutableStateOf(false) }
    var adicionandoCategoria by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val erro = form.erro(hoje)
    val estadoSheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    // Sempre na altura toda: não pula de tamanho ao trocar entre entrada, saída e transferência
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estadoSheet, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (original == null) "Novo lançamento" else "Editar lançamento",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            original?.takeIf { it.cancelada }?.let {
                Text(
                    "Excluído: ${it.motivoCancelamento.orEmpty()}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            val quantidadeOpcoes = if (original == null) 3 else 2
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TipoMovimentacao.entries.forEachIndexed { i, tipo ->
                    SegmentedButton(
                        selected = !transferindo && form.tipo == tipo,
                        onClick = {
                            transferindo = false
                            form = form.comTipo(tipo)
                        },
                        shape = SegmentedButtonDefaults.itemShape(i, quantidadeOpcoes)
                    ) { Text(tipo.rotulo) }
                }
                if (original == null) {
                    SegmentedButton(
                        selected = transferindo,
                        onClick = { transferindo = true },
                        shape = SegmentedButtonDefaults.itemShape(2, quantidadeOpcoes)
                    ) { Text("Transferir") }
                }
            }

            if (transferindo) {
                CamposTransferencia(
                    hoje = hoje,
                    contas = contas,
                    caixas = caixas,
                    saldos = saldos,
                    valorInicial = form.valorTexto,
                    onSalvar = onSalvarTransferencia
                )
                return@Column
            }

            OutlinedTextField(
                value = form.valorTexto,
                onValueChange = { texto -> form = form.copy(valorTexto = texto.filter { it.isDigit() || it == ',' || it == '.' }) },
                label = { Text("Valor") },
                prefix = { Text("R$ ") },
                placeholder = { Text("0,00") },
                singleLine = true,
                isError = tentouSalvar && form.valorCentavos == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (!it.isFocused) form = form.copy(valorTexto = completarCentavos(form.valorTexto)) }
            )

            CampoData(rotulo = "Data", data = form.data, ate = hoje, onAlterar = { form = form.copy(data = it) })

            SeletorOpcao(
                rotulo = "Conta",
                opcoes = contas.filter { it.ativa || it.contaId == form.contaId }.map { it.contaId to it.nome },
                selecionado = form.contaId,
                onSelecionar = { form = form.copy(contaId = it) },
                erro = tentouSalvar && form.contaId == null
            )

            SeletorOpcao(
                rotulo = "Caixa",
                opcoes = caixas.filter { !it.encerrado || it.caixaId == form.caixaId }.map { it.caixaId to it.nome },
                selecionado = form.caixaId,
                onSelecionar = { form = form.comCaixa(it) },
                erro = tentouSalvar && form.caixaId == null
            )

            // Origem (entrada) ou destino (saída): só as do caixa escolhido
            val ehEntrada = form.tipo == TipoMovimentacao.ENTRADA
            val rotuloCategoria = if (ehEntrada) "Origem" else "Destino"
            if (form.caixaId != null) {
                SeletorOpcao(
                    rotulo = rotuloCategoria,
                    opcoes = listOf<Pair<Long?, String>>(null to "Não informar") +
                        form.opcoesDeCategoria(categorias).map { it.categoriaId to it.nome } +
                        (ADICIONAR_CATEGORIA to if (ehEntrada) "+ Adicionar nova origem" else "+ Adicionar novo destino"),
                    selecionado = form.categoriaId,
                    onSelecionar = { id ->
                        if (id == ADICIONAR_CATEGORIA) adicionandoCategoria = true else form = form.copy(categoriaId = id)
                    }
                )
            }

            OutlinedTextField(
                value = form.descricao,
                onValueChange = { form = form.copy(descricao = it) },
                label = { Text("Detalhamento") },
                placeholder = { Text("Ex: Retiro – 5 inscrições (R$ 20)") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = form.observacao,
                onValueChange = { form = form.copy(observacao = it) },
                label = { Text("Observação") },
                placeholder = { Text("Ex: Pix, dinheiro") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            if (tentouSalvar && erro != null) {
                Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (original != null && !original.cancelada) {
                    BotaoContorno(onClick = { pedindoMotivo = true }, modifier = Modifier.weight(1f)) {
                        Text("Excluir")
                    }
                }
                Button(
                    onClick = {
                        tentouSalvar = true
                        form.paraMovimentacao(hoje, original)?.let(onSalvar)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Salvar") }
            }
        }
    }

    if (adicionandoCategoria) {
        val caixaId = form.caixaId
        val tipo = form.tipo
        if (caixaId != null) DialogCategoria(
            categoria = CategoriaFinanceira(nome = "", tipo = tipo, caixaId = caixaId),
            outrosNomes = categorias.filter { it.caixaId == caixaId && it.tipo == tipo }.map { it.nome },
            onSalvar = { nova ->
                adicionandoCategoria = false
                scope.launch {
                    val id = onAdicionarCategoria(nova.nome, tipo, caixaId)
                    // Só escolhe se o usuário não trocou de caixa ou de tipo enquanto isso
                    if (form.caixaId == caixaId && form.tipo == tipo) form = form.copy(categoriaId = id)
                }
            },
            onFechar = { adicionandoCategoria = false }
        )
    }

    if (pedindoMotivo) {
        DialogMotivoCancelamento(
            onConfirmar = { motivo ->
                pedindoMotivo = false
                onCancelarLancamento(motivo)
            },
            onFechar = { pedindoMotivo = false }
        )
    }
}

/** "Excluir" na tela, mas o lançamento não é apagado: fica no histórico, riscado, com o motivo. */
@Composable
internal fun DialogMotivoCancelamento(
    onConfirmar: (String) -> Unit,
    onFechar: () -> Unit,
    titulo: String = "Excluir lançamento?"
) {
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ele sai dos saldos, mas continua no histórico com o motivo, para a prestação de contas.")
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = { Text("Motivo") },
                    placeholder = { Text("Ex: lançado em dobro") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(motivo) }, enabled = motivo.isNotBlank()) { Text("Excluir") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Voltar") } }
    )
}

/** Opção especial do seletor de origem/destino que abre o diálogo de criação. */
private const val ADICIONAR_CATEGORIA = -1L
