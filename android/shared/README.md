# Código compartido de MyGymBro

Los módulos `androidApp`, `iosApp`, `desktopApp` y `webApp` arrancan la aplicación.
La interfaz y la lógica compartidas están en este módulo, organizadas por funcionalidad.

## Organización

```text
src/
├── App.kt
├── AppContainer.kt
├── auth/
│   ├── AuthDtos.kt
│   ├── AuthRepository.kt
│   ├── GoogleAuthDialogs.kt
│   ├── LoginScreen.kt
│   ├── LoginUiState.kt
│   ├── LoginVM.kt
│   ├── RegistroScreen.kt
│   ├── RegistroUiState.kt
│   └── RegistroVM.kt
├── entrenamiento/
│   └── EntrenamientoScreen.kt
├── home/
│   └── HomeScreen.kt
├── nutricion/
│   └── NutricionScreen.kt
├── perfil/
│   └── PerfilScreen.kt
├── saludbienestar/
│   └── SaludBienestarScreen.kt
├── navigation/
│   ├── DestinoPrincipal.kt
│   └── MainNavigation.kt
└── core/network/
    ├── ApiConfig.kt
    └── HttpClientFactory.kt
```

Cada funcionalidad reúne sus pantallas, ViewModels, estados, repositorios y DTO.
Por ejemplo, los futuros `EntrenamientoVM`, `EntrenamientoUiState` y
`EntrenamientoRepository` se añadirán junto a `EntrenamientoScreen` en
`src/entrenamiento`, con el paquete `com.example.mygymbroapp.entrenamiento`.
Actualmente los módulos de entrenamiento, nutrición, perfil y salud/bienestar
solo tienen pantallas iniciales.

`core/network` contiene el cliente HTTP y las direcciones comunes.
`navigation` conecta las funcionalidades; `AppContainer` crea las dependencias.
El registro e inicio de sesión por correo y Google pertenecen a `auth`.

Las pruebas de autenticación están en `test/auth` y `test@jvm/auth`, conservando
sus conjuntos de fuentes de pruebas. Los recursos compartidos están en
`composeResources`. La configuración de plataformas y dependencias está en
`module.yaml`.

La integración de Google específica de Android está en
`androidApp/src/auth/GoogleSignIn.kt`; el código compartido recibe la función
para obtener la identificación sin depender de las API de Android.

## Navegación y API

`App.kt` muestra login o registro antes de autenticar. Después muestra la barra
de `MainNavigation`, con Inicio, Entreno, Dieta, Progreso y Perfil.
Progreso abre `SaludBienestarScreen`.

`AppContainer` selecciona la URL de `ApiConfig` para los repositorios. El emulador
usa `http://10.0.2.2:8080`; un móvil físico necesita una dirección accesible del
ordenador. El HTTP de desarrollo debe estar permitido para esa dirección en
`androidApp/res/xml/network_security_config.xml`. Para distribución se necesita HTTPS.

## Verificación en Windows

Desde la carpeta `android`:

```powershell
.\kotlin.bat build -m androidApp -p android
.\kotlin.bat build -m desktopApp
.\kotlin.bat build -m webApp
.\kotlin.bat test -m shared -p jvm
```

Los destinos iOS requieren macOS y Xcode.
