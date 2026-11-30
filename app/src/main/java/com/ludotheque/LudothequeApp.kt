package com.ludotheque

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Point d'entrée de l'application.
 * L'annotation @HiltAndroidApp démarre Hilt : c'est lui qui crée la base Room
 * et la fournit aux classes qui en ont besoin (injection de dépendances).
 */
@HiltAndroidApp
class LudothequeApp : Application()
