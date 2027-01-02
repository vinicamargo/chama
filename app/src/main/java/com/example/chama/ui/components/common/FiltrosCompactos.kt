package com.example.chama.ui.components.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Altura dos filtros compactos (o OutlinedTextField padrão tem 56dp). */
val AlturaFiltroCompacto = 44.dp

private val FormatoFiltro = RoundedCornerShape(12.dp)

/** Campo de busca com a moldura do OutlinedTextField, mas com 44dp de altura. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoBuscaCompacto(
    busca: String,
    onBusca: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Filtrar"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()

    BasicTextField(
        value = busca,
        onValueChange = onBusca,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        interactionSource = interactionSource,
        modifier = modifier.height(AlturaFiltroCompacto)
    ) { innerTextField ->
        OutlinedTextFieldDefaults.DecorationBox(
            value = busca,
            innerTextField = innerTextField,
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            placeholder = {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
            trailingIcon = if (busca.isNotEmpty()) {
                {
                    IconButton(onClick = { onBusca("") }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpar busca", modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            colors = colors,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = false,
                    interactionSource = interactionSource,
                    colors = colors,
                    shape = FormatoFiltro
                )
            }
        )
    }
}

/**
 * Dropdown compacto (44dp) para escolher um filtro. O botão mostra só o rótulo do filtro atual;
 * o menu mostra cada opção com a contagem, e a selecionada em negrito.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownFiltroCompacto(
    opcoes: List<T>,
    selecionado: T,
    rotulo: (T) -> String,
    contagem: (T) -> Int,
    onSelecionar: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Ocupa toda a largura do [modifier] (ex.: dois dropdowns dividindo a linha com weight). */
    preencherLargura: Boolean = false
) {
    var menuAberto by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = menuAberto,
        onExpandedChange = { menuAberto = it },
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .then(if (preencherLargura) Modifier.fillMaxWidth() else Modifier)
                .height(AlturaFiltroCompacto)
                .clip(FormatoFiltro)
                .border(1.dp, MaterialTheme.colorScheme.outline, FormatoFiltro)
                .padding(start = 12.dp, end = 4.dp)
        ) {
            Text(
                text = rotulo(selecionado),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = if (preencherLargura) Modifier.weight(1f) else Modifier
            )
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuAberto)
        }

        ExposedDropdownMenu(
            expanded = menuAberto,
            onDismissRequest = { menuAberto = false },
            matchAnchorWidth = false
        ) {
            opcoes.forEach { opcao ->
                DropdownMenuItem(
                    text = {
                        Text(
                            "${rotulo(opcao)} (${contagem(opcao)})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (opcao == selecionado) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelecionar(opcao)
                        menuAberto = false
                    }
                )
            }
        }
    }
}

/**
 * Seta que abre e fecha o painel de filtros (fica ao lado da busca).
 * Com [filtroAtivo] e o painel fechado, a seta fica destacada para não esconder o filtro.
 */
@Composable
fun BotaoExpandirFiltros(
    aberto: Boolean,
    filtroAtivo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotacao by animateFloatAsState(if (aberto) 180f else 0f, label = "seta filtros")
    val filtroEscondido = filtroAtivo && !aberto
    IconButton(onClick = onClick, modifier = modifier.size(AlturaFiltroCompacto)) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = when {
                aberto -> "Ocultar filtros"
                filtroEscondido -> "Mostrar filtros (há filtro ativo)"
                else -> "Mostrar filtros"
            },
            tint = if (filtroEscondido) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(rotacao)
        )
    }
}

/** Título pequeno em cima de cada dropdown do painel de filtros. */
@Composable
fun TituloFiltro(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}
