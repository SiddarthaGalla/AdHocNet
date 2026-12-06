package com.rescuemesh.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RescueMeshColorScheme = darkColorScheme(
    primary = AccentLavender,
    onPrimary = OnAccentLavender,
    primaryContainer = MeshSurfaceElevated,
    onPrimaryContainer = TextWhite,
    secondary = AccentMint,
    onSecondary = OnAccentMint,
    secondaryContainer = MeshSurfaceLight,
    onSecondaryContainer = TextWhite,
    tertiary = AccentWarning,
    onTertiary = TextWhite,
    error = AccentEmergency,
    onError = OnAccentEmergency,
    errorContainer = AccentEmergencyContainer,
    onErrorContainer = AccentEmergency,
    background = MeshBackground,
    onBackground = TextWhite,
    surface = MeshSurface,
    onSurface = TextWhite,
    surfaceVariant = MeshSurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = MeshBorder,
    outlineVariant = MeshBorderSubtle
)

@Composable
fun RescueMeshTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RescueMeshColorScheme,
        typography = Typography,
        content = content
    )
}
