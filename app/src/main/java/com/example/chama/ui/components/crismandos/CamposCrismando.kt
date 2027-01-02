package com.example.chama.ui.components.crismandos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.chama.domain.pessoas.FormularioCrismando
import com.example.chama.ui.components.common.DataVisualTransformation

/** Campos do crismando, iguais no cadastro e na edição da ficha. A rolagem fica com quem chama. */
@Composable
fun CamposCrismando(
    formulario: FormularioCrismando,
    onAlterar: (FormularioCrismando) -> Unit,
    erroCpf: String?,
    corDestaque: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TituloSecao("Dados Pessoais", corDestaque)
        CampoTexto("Nome completo *", formulario.nome, { onAlterar(formulario.copy(nome = it)) })
        CampoTexto(
            rotulo = "CPF",
            valor = formulario.cpf,
            onAlterar = { onAlterar(formulario.comCpf(it)) },
            dica = "Apenas números",
            teclado = KeyboardType.Number,
            erro = erroCpf
        )
        CampoTexto(
            rotulo = "Data de Nascimento",
            valor = formulario.dataNascimento,
            onAlterar = { onAlterar(formulario.comDataNascimento(it)) },
            dica = "DD/MM/AAAA",
            teclado = KeyboardType.Number,
            mascara = DataVisualTransformation()
        )
        CampoTexto(
            rotulo = "Celular do Crismando",
            valor = formulario.celular,
            onAlterar = { onAlterar(formulario.comCelular(it)) },
            dica = "Ex: 11987654321",
            teclado = KeyboardType.Phone
        )

        Divisor()
        TituloSecao("Naturalidade e Origem", corDestaque)
        CampoTexto("Cidade de Nascimento", formulario.cidadeNascimento, { onAlterar(formulario.copy(cidadeNascimento = it)) })
        CampoTexto("Estado de Nascimento", formulario.estadoNascimento, { onAlterar(formulario.copy(estadoNascimento = it)) })
        CampoTexto("País de Nascimento", formulario.paisNascimento, { onAlterar(formulario.copy(paisNascimento = it)) })

        Divisor()
        TituloSecao("Residência e Endereço", corDestaque)
        CampoTexto("Endereço", formulario.endereco, { onAlterar(formulario.copy(endereco = it)) })
        CampoTexto("CEP", formulario.cep, { onAlterar(formulario.comCep(it)) }, teclado = KeyboardType.Number)
        CampoTexto("Cidade Atual", formulario.cidadeAtual, { onAlterar(formulario.copy(cidadeAtual = it)) })

        Divisor()
        TituloSecao("Filiação e Responsável", corDestaque)
        CampoTexto("Nome do Pai", formulario.nomePai, { onAlterar(formulario.copy(nomePai = it)) })
        CampoTexto("Nome da Mãe", formulario.nomeMae, { onAlterar(formulario.copy(nomeMae = it)) })
        CampoTexto(
            rotulo = "Relacionamento / Nome Responsável",
            valor = formulario.relacionamentoResponsavel,
            onAlterar = { onAlterar(formulario.copy(relacionamentoResponsavel = it)) }
        )
        CampoTexto(
            rotulo = "Celular do Responsável",
            valor = formulario.celularResponsavel,
            onAlterar = { onAlterar(formulario.comCelularResponsavel(it)) },
            dica = "Ex: 11987654321",
            teclado = KeyboardType.Phone
        )

        Divisor()
        TituloSecao("Vida Sacramental", corDestaque)
        LinhaSwitch(
            titulo = "É Batizado?",
            descricao = if (formulario.isBatizado) "Possui o sacramento do batismo" else "Receberá durante a catequese",
            marcado = formulario.isBatizado,
            onAlterar = { onAlterar(formulario.comBatismo(it)) }
        )
        AnimatedVisibility(
            visible = formulario.isBatizado,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            CamposBatismo(formulario, onAlterar)
        }
        LinhaSwitch(
            titulo = "Primeira Comunhão?",
            descricao = when {
                !formulario.isBatizado -> "Requer o Batismo prévio"
                formulario.temPrimeiraComunhao -> "Já recebeu a 1ª Eucaristia"
                else -> "Receberá durante a catequese"
            },
            marcado = formulario.temPrimeiraComunhao,
            onAlterar = { onAlterar(formulario.copy(temPrimeiraComunhao = it)) },
            habilitado = formulario.isBatizado
        )
    }
}

@Composable
private fun CamposBatismo(formulario: FormularioCrismando, onAlterar: (FormularioCrismando) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // #19: batizado na Diocese de Santo André não precisa entregar a certidão.
        // Conferência manual, um a um, pela paróquia de batismo.
        LinhaSwitch(
            titulo = "Batizado na Diocese de Santo André?",
            descricao = if (formulario.batizadoNaDiocese) {
                "Certidão dispensada — confira a paróquia de batismo"
            } else {
                "Precisa entregar a certidão de batismo"
            },
            marcado = formulario.batizadoNaDiocese,
            onAlterar = { onAlterar(formulario.copy(batizadoNaDiocese = it)) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAlterar(formulario.copy(certidaoEntregue = !formulario.certidaoEntregue)) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = formulario.certidaoEntregue,
                onCheckedChange = { onAlterar(formulario.copy(certidaoEntregue = it)) }
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Certidão de Batismo entregue", style = MaterialTheme.typography.bodyMedium)
        }
        CampoTexto(
            rotulo = "Paróquia onde foi batizado",
            valor = formulario.paroquiaBatismo,
            onAlterar = { onAlterar(formulario.copy(paroquiaBatismo = it)) },
            dica = "Ex: São Geraldo Magella"
        )
        CampoTexto(
            rotulo = "Cidade / Diocese de Batismo (opcional)",
            valor = formulario.cidadeBatismo,
            onAlterar = { onAlterar(formulario.copy(cidadeBatismo = it)) }
        )
    }
}

@Composable
private fun TituloSecao(texto: String, cor: Color) {
    Text(texto, style = MaterialTheme.typography.labelLarge, color = cor, fontWeight = FontWeight.Bold)
}

@Composable
private fun Divisor() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}

@Composable
private fun CampoTexto(
    rotulo: String,
    valor: String,
    onAlterar: (String) -> Unit,
    dica: String? = null,
    teclado: KeyboardType = KeyboardType.Unspecified,
    mascara: VisualTransformation = VisualTransformation.None,
    erro: String? = null
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onAlterar,
        label = { Text(rotulo) },
        placeholder = dica?.let { { Text(it) } },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        visualTransformation = mascara,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )
}

/** Título e descrição com um switch à direita; a linha inteira alterna. */
@Composable
private fun LinhaSwitch(
    titulo: String,
    descricao: String,
    marcado: Boolean,
    onAlterar: (Boolean) -> Unit,
    habilitado: Boolean = true
) {
    val cores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = habilitado) { onAlterar(!marcado) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (habilitado) cores.onSurface else cores.onSurface.copy(alpha = 0.38f)
            )
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall,
                color = if (habilitado) cores.onSurfaceVariant else cores.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        Switch(checked = marcado, onCheckedChange = onAlterar, enabled = habilitado)
    }
}
