package ua.cv.westward.blocker.ui.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.colorResource
import ua.cv.westward.blocker.R

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val base = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    val colors = base.copy(
        primary = colorResource(R.color.md_theme_primary),
        primaryContainer = colorResource(R.color.md_theme_primaryContainer),
        onPrimary = colorResource(R.color.md_theme_onPrimary),
        onPrimaryContainer = colorResource(R.color.md_theme_onPrimaryContainer),
        tertiaryContainer = colorResource(R.color.md_theme_tertiaryContainer),
        onTertiaryContainer = colorResource(R.color.md_theme_onTertiaryContainer),
        surface = colorResource(R.color.md_theme_surface),
        onSurface = colorResource(R.color.md_theme_onSurface),
        onSurfaceVariant = colorResource(R.color.md_theme_onSurfaceVariant),
        surfaceContainerHigh = colorResource(R.color.md_theme_surfaceContainerHigh),
        outlineVariant = colorResource(R.color.md_theme_outlineVariant),
        error = colorResource(R.color.md_theme_error),
        errorContainer = colorResource(R.color.md_theme_errorContainer),
        onErrorContainer = colorResource(R.color.md_theme_onErrorContainer),
    )
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalContentColor.provides(colors.onSurface), content = content)
    }
}
