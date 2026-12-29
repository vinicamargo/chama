package com.example.chama.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = VinhoPrimaryDark,
    onPrimary = VinhoOnPrimaryDark,
    primaryContainer = VinhoPrimaryContainerDark,
    onPrimaryContainer = VinhoOnPrimaryContainerDark,
    // Ação da snackbar ("Desfazer") sobre fundo claro
    inversePrimary = VinhoPrimary,
    secondary = RosadoSecondaryDark,
    onSecondary = RosadoOnSecondaryDark,
    secondaryContainer = RosadoSecondaryContainerDark,
    onSecondaryContainer = RosadoOnSecondaryContainerDark,
    tertiary = DouradoTertiaryDark,
    onTertiary = DouradoOnTertiaryDark,
    tertiaryContainer = DouradoTertiaryContainerDark,
    onTertiaryContainer = DouradoOnTertiaryContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = VinhoPrimary,
    onPrimary = VinhoOnPrimary,
    primaryContainer = VinhoPrimaryContainer,
    onPrimaryContainer = VinhoOnPrimaryContainer,
    // Ação da snackbar ("Desfazer") sobre fundo escuro
    inversePrimary = VinhoPrimaryDark,
    secondary = RosadoSecondary,
    onSecondary = RosadoOnSecondary,
    secondaryContainer = RosadoSecondaryContainer,
    onSecondaryContainer = RosadoOnSecondaryContainer,
    tertiary = DouradoTertiary,
    onTertiary = DouradoOnTertiary,
    tertiaryContainer = DouradoTertiaryContainer,
    onTertiaryContainer = DouradoOnTertiaryContainer
)

@Composable
fun CHAMATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Desativado: a paleta gerada pelo sistema muda a cada atualização do Android/One UI
    // e não combina com a identidade visual do app.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
