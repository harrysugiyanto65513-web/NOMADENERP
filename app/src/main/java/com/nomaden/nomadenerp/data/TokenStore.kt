
package com.nomaden.nomadenerp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(
    name = "nomaden_prefs"
)

object TokenStore {

    private val TOKEN = stringPreferencesKey("access_token")
    private val SERVER = stringPreferencesKey("server_url")
    private val ROLE = stringPreferencesKey("user_role")

    const val DEFAULT_SERVER =
        "https://nomadenerp.up.railway.app/"

    // TOKEN

    suspend fun saveToken(context: Context, token: String) {
        context.dataStore.edit {
            it[TOKEN] = token
        }
    }

    suspend fun getToken(context: Context): String? =
        context.dataStore.data.map {
            it[TOKEN]
        }.first()

    suspend fun clearToken(context: Context) {
        context.dataStore.edit {
            it.remove(TOKEN)
        }
    }

    // SERVER

    suspend fun saveServer(context: Context, url: String) {
        val normalized = if (url.endsWith("/")) {
            url
        } else {
            "$url/"
        }

        context.dataStore.edit {
            it[SERVER] = normalized
        }
    }

    suspend fun getServer(context: Context): String =
        context.dataStore.data.map {
            it[SERVER] ?: DEFAULT_SERVER
        }.first()

    // USER ROLE

    suspend fun saveRole(context: Context, role: String) {
        context.dataStore.edit {
            it[ROLE] = role
        }
    }

    suspend fun getRole(context: Context): String? =
        context.dataStore.data.map {
            it[ROLE]
        }.first()

    suspend fun clearRole(context: Context) {
        context.dataStore.edit {
            it.remove(ROLE)
        }
    }

    // CLEAR SESSION

    suspend fun clearSession(context: Context) {
        context.dataStore.edit {
            it.remove(TOKEN)
            it.remove(ROLE)
        }
    }
}
