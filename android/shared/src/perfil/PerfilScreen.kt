package com.example.mygymbroapp.perfil

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun PerfilScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text("PerfilScreen")
    }
}

@Composable
@Preview
private fun PerfilScreenPreview() {
    PerfilScreen()
}
