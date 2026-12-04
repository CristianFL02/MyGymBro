package com.example.mygymbroapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.mygymbroapp.auth.obtenerGoogleIdToken

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App(obtenerGoogleIdToken = { obtenerGoogleIdToken(this@MainActivity) })
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
