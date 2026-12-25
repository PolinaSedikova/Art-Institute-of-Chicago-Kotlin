package org.aic.artworks.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.aic.artworks.App
import org.aic.artworks.data.storage.AndroidStorageHolder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AndroidStorageHolder.init(applicationContext)

        setContent {
            App()
        }
    }
}
