package com.example.mygymbroapp.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mygymbroapp.entrenamiento.EntrenamientoScreen
import com.example.mygymbroapp.home.HomeScreen
import com.example.mygymbroapp.nutricion.NutricionScreen
import com.example.mygymbroapp.perfil.PerfilScreen
import com.example.mygymbroapp.saludbienestar.SaludBienestarScreen
import org.jetbrains.compose.resources.painterResource

@Composable
fun MainNavigation(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route ?: DestinoPrincipal.INICIO.ruta

    Scaffold(
        modifier = modifier,
        containerColor = Color.White,
        bottomBar = {
            BarraNavegacion(
                rutaActual = rutaActual,
                onNavegar = { destino ->
                    if (rutaActual != destino.ruta) {
                        navController.navigate(destino.ruta) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = DestinoPrincipal.INICIO.ruta,
            modifier = Modifier.padding(padding),
        ) {
            composable(DestinoPrincipal.INICIO.ruta) { HomeScreen() }
            composable(DestinoPrincipal.ENTRENO.ruta) { EntrenamientoScreen() }
            composable(DestinoPrincipal.DIETA.ruta) { NutricionScreen() }
            composable(DestinoPrincipal.PROGRESO.ruta) { SaludBienestarScreen() }
            composable(DestinoPrincipal.PERFIL.ruta) { PerfilScreen() }
        }
    }
}

@Composable
private fun BarraNavegacion(rutaActual: String, onNavegar: (DestinoPrincipal) -> Unit) {
    val azul = Color(0xFF527BFF)
    val gris = Color(0xFF808080)

    Column(Modifier.background(Color.White).navigationBarsPadding()) {
        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFE5E5E5))
        NavigationBar(
            modifier = Modifier.height(64.dp),
            containerColor = Color.White,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            DestinoPrincipal.entries.forEach { destino ->
                val seleccionado = rutaActual == destino.ruta
                NavigationBarItem(
                    selected = seleccionado,
                    onClick = { onNavegar(destino) },
                    icon = {
                        Icon(
                            painter = painterResource(destino.icono),
                            contentDescription = null, // El texto de la pestaña ya aporta su nombre.
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            destino.titulo,
                            fontSize = 11.sp,
                            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = azul,
                        selectedTextColor = azul,
                        unselectedIconColor = gris,
                        unselectedTextColor = gris,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

@Composable
@Preview
private fun BarraNavegacionPreview() {
    MaterialTheme { BarraNavegacion(DestinoPrincipal.ENTRENO.ruta, onNavegar = {}) }
}

@Composable
@Preview
private fun MainNavigationPreview() {
    MaterialTheme { MainNavigation() }
}
