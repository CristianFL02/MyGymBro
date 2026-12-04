package com.example.mygymbroapp.auth

import android.app.Activity
import android.content.MutableContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

// Identificador público del cliente WEB; debe coincidir con GOOGLE_CLIENT_ID de la API.
private const val GOOGLE_WEB_CLIENT_ID =
    "899383301839-sjtcvgmbvajm99j4bjb2hbubaati5hgd.apps.googleusercontent.com"

/** Devuelve null si el usuario cierra el selector sin elegir una cuenta. */
suspend fun obtenerGoogleIdToken(activity: Activity): String? {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(GOOGLE_WEB_CLIENT_ID).build())
        .build()
    try {
        val result = CredentialManager.create(activity.applicationContext).getCredential(
            context = MutableContextWrapper(activity),
            request = request,
        )
        val credential = result.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw GoogleLoginException("Google no ha devuelto una identificación compatible.")
        }
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    } catch (_: GetCredentialCancellationException) {
        return null
    } catch (_: NoCredentialException) {
        throw GoogleLoginException("No hay una cuenta de Google disponible. Añade una cuenta al dispositivo e inténtalo de nuevo.")
    } catch (_: GoogleIdTokenParsingException) {
        throw GoogleLoginException("No se ha podido leer la identificación de Google. Inténtalo de nuevo.")
    } catch (_: GetCredentialException) {
        throw GoogleLoginException("No se ha podido acceder a Google. Comprueba tu conexión y los servicios de Google Play.")
    }
}
