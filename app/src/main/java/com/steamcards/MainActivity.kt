package com.steamcards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.steamcards.ui.navigation.AppNavHost
import com.steamcards.ui.theme.SteamCardsTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * L'unique activité : toute l'interface est en Compose, la navigation entre écrans
 * se fait dans AppNavHost. @AndroidEntryPoint permet à Hilt de fournir les ViewModels.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SteamCardsTheme {
                AppNavHost()
            }
        }
    }
}
