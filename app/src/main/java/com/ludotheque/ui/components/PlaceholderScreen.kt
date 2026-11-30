package com.ludotheque.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ludotheque.R
import com.ludotheque.ui.theme.LudothequeTheme

/**
 * Écran provisoire de la phase 0 : il prouve que la navigation fonctionne.
 * À supprimer quand les 6 vrais écrans existeront.
 */
@Composable
fun PlaceholderScreen(
    title: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(text = stringResource(R.string.placeholder_coming_soon))
        if (actionLabel != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@PreviewLightDark
@Composable
private fun PlaceholderScreenPreview() {
    LudothequeTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PlaceholderScreen(title = "Album", actionLabel = "Ouvrir une carte de test")
        }
    }
}
