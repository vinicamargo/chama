package com.example.chama.ui.components.eventos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.example.chama.domain.eventos.FormularioFicha

/**
 * RG, restrição alimentar e necessidades especiais, conforme o evento pede (ver [pedeRg] e [temCozinha]).
 * O que fica escondido não é apagado: continua na ficha da pessoa.
 */
@Composable
internal fun CamposSaude(
    form: FormularioFicha,
    onAlterar: (FormularioFicha) -> Unit,
    comRg: Boolean = true,
    comCuidados: Boolean = true
) {
    if (comRg) {
        CampoTexto("RG", form.rg, { onAlterar(form.copy(rg = it)) }, KeyboardType.Text, KeyboardCapitalization.Characters)
    }
    if (comCuidados) {
        CampoTexto("Restrição alimentar", form.restricaoAlimentar, { onAlterar(form.copy(restricaoAlimentar = it)) })
        CampoTexto("Necessidades especiais", form.necessidadesEspeciais, { onAlterar(form.copy(necessidadesEspeciais = it)) })
    }
}

@Composable
internal fun CamposContatoEmergencia(form: FormularioFicha, onAlterar: (FormularioFicha) -> Unit) {
    CampoTexto(
        "Contato de emergência", form.contatoNome, { onAlterar(form.copy(contatoNome = it)) },
        capitalizacao = KeyboardCapitalization.Words
    )
    CampoTexto(
        "Celular do contato", form.contatoCelular, { onAlterar(form.copy(contatoCelular = it)) }, KeyboardType.Phone
    )
}

@Composable
internal fun CampoTexto(
    rotulo: String,
    valor: String,
    onAlterar: (String) -> Unit,
    teclado: KeyboardType = KeyboardType.Text,
    capitalizacao: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    linhaUnica: Boolean = true
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onAlterar,
        label = { Text(rotulo) },
        singleLine = linhaUnica,
        keyboardOptions = KeyboardOptions(capitalization = capitalizacao, keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}
