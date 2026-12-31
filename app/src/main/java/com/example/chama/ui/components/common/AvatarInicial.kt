package com.example.chama.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.chama.utils.removerAcentos

/**
 * Paleta das iniciais: tons médios, todos legíveis com letra branca em negrito e
 * distintos das cores de status (verde, vermelho e laranja translúcidos dos cards).
 * São 13 cores, então letras vizinhas no alfabeto nunca repetem a cor.
 */
private val CoresIniciais = listOf(
    Color(0xFF3949AB), // índigo
    Color(0xFF00796B), // verde-azulado
    Color(0xFF8E24AA), // roxo
    Color(0xFF1565C0), // azul
    Color(0xFF6D4C41), // marrom
    Color(0xFFC2185B), // rosa
    Color(0xFF00838F), // ciano
    Color(0xFF5E35B1), // violeta
    Color(0xFF546E7A), // cinza-azulado
    Color(0xFF2E7D32), // verde
    Color(0xFFAD1457), // magenta
    Color(0xFF0277BD), // azul-claro
    Color(0xFF795548)  // castanho
)

/** Transparência do fundo do avatar: suaviza as cores e deixa o fundo do card aparecer. */
private const val ALFA_AVATAR = 0.46f

/** Primeira letra do nome, sem acento e em maiúscula ("?" se não houver letra). */
fun inicialDoNome(nome: String): String =
    nome.removerAcentos().firstOrNull { it.isLetter() }?.uppercase() ?: "?"

/** Cor fixa para cada inicial: a mesma pessoa tem sempre a mesma cor. */
fun corDaInicial(nome: String): Color {
    val letra = inicialDoNome(nome).first()
    val indice = if (letra in 'A'..'Z') letra - 'A' else 0
    return CoresIniciais[indice % CoresIniciais.size]
}

/** Círculo com a inicial colorida; mostra a foto no lugar quando houver [fotoUrl]. */
@Composable
fun AvatarInicial(
    nome: String,
    modifier: Modifier = Modifier,
    fotoUrl: String? = null,
    tamanho: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(corDaInicial(nome).copy(alpha = ALFA_AVATAR)),
        contentAlignment = Alignment.Center
    ) {
        if (!fotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = fotoUrl,
                contentDescription = "Foto de $nome",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = inicialDoNome(nome),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (tamanho.value * 0.42f).sp
            )
        }
    }
}
