package com.example.hw2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import com.example.hw2.R

@Composable
fun HW2Theme(content: @Composable () -> Unit) {
    val surface = colorResource(R.color.gallery_surface)
    val onSurface = colorResource(R.color.gallery_on_surface)
    val muted = colorResource(R.color.gallery_muted)
    val base = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = colorResource(R.color.gallery_primary),
            onPrimary = colorResource(R.color.gallery_on_primary),
            secondaryContainer = colorResource(R.color.gallery_selected),
            onSecondaryContainer = colorResource(R.color.gallery_on_selected),
            background = surface,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceContainer = colorResource(R.color.gallery_container),
            surfaceContainerHighest = colorResource(R.color.gallery_placeholder),
            onSurfaceVariant = muted,
            outline = muted,
            outlineVariant = colorResource(R.color.gallery_outline)
        ),
        content = content
    )
}
