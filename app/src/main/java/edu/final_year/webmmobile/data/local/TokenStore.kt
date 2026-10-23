package edu.final_year.webmmobile.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "auth_prefs")

/**
 * Holds the access/refresh tokens on disk so a login survives an app restart.
 * The access token is read by [edu.final_year.webmmobile.data.remote.AuthInterceptor]
 * on every outgoing request.
 */
class TokenStore(private val context: Context) {

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }

    val accessToken: Flow<String?> = context.authDataStore.data.map { it[ACCESS_TOKEN] }
    val refreshToken: Flow<String?> = context.authDataStore.data.map { it[REFRESH_TOKEN] }

    suspend fun save(accessToken: String, refreshToken: String) {
        context.authDataStore.edit { prefs ->
            prefs[ACCESS_TOKEN] = accessToken
            prefs[REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clear() {
        context.authDataStore.edit { it.clear() }
    }
}
