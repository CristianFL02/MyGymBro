package com.example.mygymbroapp.saludbienestar

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun SaludBienestarScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text("SaludBienestarScreen")
    }
}

@Composable
@Preview
private fun SaludBienestarScreenPreview() {
    SaludBienestarScreen()
}
