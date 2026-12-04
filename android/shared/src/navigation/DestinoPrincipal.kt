package com.example.mygymbroapp.navigation

import com.example.mygymbroapp.resources.Res
import com.example.mygymbroapp.resources.nav_dieta
import com.example.mygymbroapp.resources.nav_entreno
import com.example.mygymbroapp.resources.nav_inicio
import com.example.mygymbroapp.resources.nav_perfil
import com.example.mygymbroapp.resources.nav_progreso
import org.jetbrains.compose.resources.DrawableResource

enum class DestinoPrincipal(val ruta: String, val titulo: String, val icono: DrawableResource) {
    INICIO("inicio", "Inicio", Res.drawable.nav_inicio),
    ENTRENO("entreno", "Entreno", Res.drawable.nav_entreno),
    DIETA("dieta", "Dieta", Res.drawable.nav_dieta),
    PROGRESO("progreso", "Progreso", Res.drawable.nav_progreso),
    PERFIL("perfil", "Perfil", Res.drawable.nav_perfil),
}
