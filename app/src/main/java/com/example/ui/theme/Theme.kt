package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val PurnoDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = OnEmeraldPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = OnSlateSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = OnSlateSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = OnAmberTertiaryContainerDark,
    background = VaultBackgroundDark,
    onBackground = OnVaultBackgroundDark,
    surface = VaultSurfaceDark,
    onSurface = OnVaultBackgroundDark,
    surfaceVariant = VaultSurfaceVariantDark,
    onSurfaceVariant = OnVaultSurfaceVariantDark,
    outline = VaultOutlineDark,
    outlineVariant = VaultOutlineVariantDark
)

private val PurnoLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = OnSlateSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = OnSlateSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = OnAmberTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = OnAmberTertiaryContainer,
    background = VaultBackgroundLight,
    onBackground = OnVaultBackgroundLight,
    surface = VaultSurfaceLight,
    onSurface = OnVaultBackgroundLight,
    surfaceVariant = VaultSurfaceVariantLight,
    onSurfaceVariant = OnVaultSurfaceVariantLight,
    outline = VaultOutlineLight,
    outlineVariant = VaultOutlineVariantLight
)

@Composable
fun PurnoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> PurnoDarkColorScheme
        else -> PurnoLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PurnoTypography,
        content = content
    )
}
