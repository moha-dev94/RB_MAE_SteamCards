package com.ludotheque

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ludotheque.ui.navigation.AppNavHost
import com.ludotheque.ui.theme.LudothequeTheme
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
            LudothequeTheme {
                AppNavHost()
            }
        }
    }
}
