package com.nomaden.nomadenerp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nomaden_prefs")

object TokenStore {
    private val TOKEN = stringPreferencesKey("access_token")
    private val SERVER = stringPreferencesKey("server_url")

    const val DEFAULT_SERVER = "http://192.168.18.16:3000/"

    suspend fun saveToken(context: Context, token: String) {
        context.dataStore.edit { it[TOKEN] = token }
    }

    suspend fun getToken(context: Context): String? =
        context.dataStore.data.map { it[TOKEN] }.first()

    suspend fun clearToken(context: Context) {
        context.dataStore.edit { it.remove(TOKEN) }
    }

    suspend fun saveServer(context: Context, url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        context.dataStore.edit { it[SERVER] = normalized }
    }

    suspend fun getServer(context: Context): String =
        context.dataStore.data.map { it[SERVER] ?: DEFAULT_SERVER }.first()
}