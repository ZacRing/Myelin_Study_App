package com.example.myelin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

//the colours used in dark mode
private val DarkColorScheme = darkColorScheme(
    primary = MyelinPurpleLight,
    onPrimary = Color(0xFF1A1530),
    secondary = MyelinTealLight,
    onSecondary = Color(0xFF00201D),
    tertiary = MyelinGoldLight,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextFaded,
    surfaceContainer = DarkCardDarker, //the bottom bar
    surfaceContainerHighest = DarkCard //the cards
)

//the colours used in light mode
private val LightColorScheme = lightColorScheme(
    primary = MyelinPurple,
    onPrimary = Color.White,
    secondary = MyelinTeal,
    onSecondary = Color.White,
    tertiary = MyelinGold,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextFaded,
    surfaceContainer = LightCardDarker, //the bottom bar
    surfaceContainerHighest = LightCard //the cards
)

//wraps the whole app the view model tells it if dark mode is on
//dynamic colour is turned off so the app always uses myelins own colours instead of the phones wallpaper colours
@Composable
fun MyelinTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}