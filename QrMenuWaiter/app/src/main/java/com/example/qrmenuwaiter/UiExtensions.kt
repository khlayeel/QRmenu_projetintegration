package com.example.qrmenuwaiter

import android.graphics.Color
import android.view.View
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

// L'écran passe sous la barre d'état (en-tête vert) : icônes claires en haut, icônes sombres en bas (fond crème).
// À appeler avant setContentView().
fun ComponentActivity.setupEdgeToEdge() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    )
}

// Ajoute la hauteur de la barre d'état au padding du haut (la vue garde son padding d'origine en plus).
fun View.applyStatusBarPadding() {
    val base = paddingTop
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        v.updatePadding(top = base + insets.getInsets(WindowInsetsCompat.Type.systemBars()).top)
        insets
    }
}

// Ajoute la hauteur de la barre de navigation au padding du bas.
fun View.applyNavigationBarPadding() {
    val base = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        v.updatePadding(bottom = base + insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom)
        insets
    }
}

// Charge une image depuis une URL de manière asynchrone sans bibliothèque externe.
fun ImageView.loadImage(url: String?, placeholderRes: Int = com.example.qrmenuwaiter.R.drawable.ic_nav_products) {
    if (url.isNullOrBlank()) {
        setImageResource(placeholderRes)
        return
    }
    val currentTag = url
    tag = currentTag
    setImageResource(placeholderRes)
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val connection = URL(url).openConnection()
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            val stream = connection.getInputStream()
            val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
            stream.close()
            withContext(Dispatchers.Main) {
                if (tag == currentTag && bitmap != null) {
                    setImageBitmap(bitmap)
                }
            }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                if (tag == currentTag) setImageResource(placeholderRes)
            }
        }
    }
}
