package com.example.chama.ui.components.crismandos

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.Crismando
import com.example.chama.domain.pessoas.FormularioCrismando
import com.example.chama.ui.components.common.BotaoContorno

/** O que foi digitado na edição da ficha e o erro de CPF, se houver. */
@Stable
class EstadoEdicaoCrismando(private val crismando: Crismando) {
    var formulario by mutableStateOf(FormularioCrismando.de(crismando))
        private set
    var erroCpf by mutableStateOf<String?>(null)

    val podeSalvar: Boolean get() = formulario.podeSalvar

    fun alterar(novo: FormularioCrismando) {
        if (novo.cpf != formulario.cpf) erroCpf = null
        formulario = novo
    }

    /** Volta ao que está salvo. */
    fun descartar() {
        formulario = FormularioCrismando.de(crismando)
        erroCpf = null
    }

    fun crismandoEditado(): Crismando = formulario.aplicarEm(crismando)
}

/** Ficha em modo de edição, com os mesmos campos do cadastro. */
@Composable
fun EdicaoCrismando(estado: EstadoEdicaoCrismando, corDestaque: Color) {
    CamposCrismando(
        formulario = estado.formulario,
        onAlterar = estado::alterar,
        erroCpf = estado.erroCpf,
        corDestaque = corDestaque,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** Barra inferior da edição. */
@Composable
fun RowScope.BotoesEdicao(corDestaque: Color, onSalvar: () -> Unit, onCancelar: () -> Unit) {
    BotaoContorno(
        onClick = onSalvar,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(12.dp),
        corFundo = corDestaque,
        corConteudo = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Salvar")
    }

    BotaoContorno(
        onClick = onCancelar,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(12.dp),
        corFundo = MaterialTheme.colorScheme.surface
    ) {
        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Cancelar")
    }
}
