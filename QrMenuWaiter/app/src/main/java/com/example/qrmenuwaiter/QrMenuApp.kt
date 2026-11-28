package com.example.qrmenuwaiter

import android.app.Application
import com.example.qrmenuwaiter.di.AppContainer
import com.example.qrmenuwaiter.di.ViewModelFactory

// Créée une seule fois au démarrage de l'application (déclarée dans AndroidManifest.xml).
class QrMenuApp : Application() {
    val container by lazy { AppContainer(this) }
    val viewModelFactory by lazy { ViewModelFactory(container) }
}
