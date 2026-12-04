package com.example.mygymbroapp.home

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview


@Composable
fun HomeScreen(
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text("HomeScreen")
    }
}

@Composable
@Preview
private fun HomeScreenPreview(){
    HomeScreen(
        modifier = Modifier
    )
}
