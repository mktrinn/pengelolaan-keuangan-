package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.model.BackgroundCustomization
import java.io.File

/**
 * Renders the user's custom background photo ONLY when [enabledForSection] is true,
 * keeping other screens (such as transaction recording) clean and distraction-free.
 */
@Composable
fun SelectivePhotoBackground(
    customization: BackgroundCustomization,
    enabledForSection: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val photoFile = remember(customization.photoPath, enabledForSection) {
        customization.photoPath
            ?.takeIf { enabledForSection && it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() }
    }

    Box(modifier = modifier) {
        if (photoFile != null) {
            AsyncImage(
                model = photoFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        MaterialTheme.colorScheme.background.copy(
                            alpha = customization.overlayAlpha.coerceIn(0.45f, 0.94f)
                        )
                    )
            )
        }
        content()
    }
}
