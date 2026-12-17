package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "relation_mg_user_session"
)

data class SavedUserProfile(
    val nom: String = "",
    val ville: String = "",
    val whatsapp: String = ""
)

class UserSessionStore(private val context: Context) {

    suspend fun loadProfile(): SavedUserProfile {
        return context.userSessionDataStore.data
            .map { prefs ->
                SavedUserProfile(
                    nom = prefs[KEY_NOM].orEmpty(),
                    ville = prefs[KEY_VILLE].orEmpty(),
                    whatsapp = prefs[KEY_WHATSAPP].orEmpty()
                )
            }
            .first()
    }

    suspend fun saveProfile(nom: String, ville: String, whatsapp: String) {
        context.userSessionDataStore.edit { prefs ->
            prefs[KEY_NOM] = nom
            prefs[KEY_VILLE] = ville
            prefs[KEY_WHATSAPP] = whatsapp
        }
    }

    suspend fun clearProfile() {
        context.userSessionDataStore.edit { prefs ->
            prefs.remove(KEY_NOM)
            prefs.remove(KEY_VILLE)
            prefs.remove(KEY_WHATSAPP)
        }
    }

    fun observeLastSeenAssistantAdminMs(userId: String): Flow<Long> {
        val key = longPreferencesKey("last_seen_assistant_admin_$userId")
        return context.userSessionDataStore.data.map { prefs -> prefs[key] ?: 0L }
    }

    suspend fun setLastSeenAssistantAdminMs(userId: String, timestampMs: Long) {
        if (userId.isBlank() || timestampMs <= 0L) return
        val key = longPreferencesKey("last_seen_assistant_admin_$userId")
        context.userSessionDataStore.edit { prefs ->
            val current = prefs[key] ?: 0L
            if (timestampMs > current) {
                prefs[key] = timestampMs
            }
        }
    }

    fun observeAcceptedCguVersion(): Flow<Long> {
        return context.userSessionDataStore.data.map { prefs ->
            prefs[KEY_CGU_ACCEPTED_VERSION] ?: 0L
        }
    }

    suspend fun loadAcceptedCguVersion(): Long {
        return context.userSessionDataStore.data
            .map { prefs -> prefs[KEY_CGU_ACCEPTED_VERSION] ?: 0L }
            .first()
    }

    suspend fun saveAcceptedCguVersion(
        version: Long = CguPolicyConfig.CURRENT_CGU_VERSION,
        acceptedAtMs: Long = System.currentTimeMillis()
    ) {
        if (version <= 0L) return
        context.userSessionDataStore.edit { prefs ->
            val current = prefs[KEY_CGU_ACCEPTED_VERSION] ?: 0L
            if (version >= current) {
                prefs[KEY_CGU_ACCEPTED_VERSION] = version
                prefs[KEY_CGU_ACCEPTED_AT_MS] = acceptedAtMs
            }
        }
    }

    private companion object {
        val KEY_NOM = stringPreferencesKey("user_nom")
        val KEY_VILLE = stringPreferencesKey("user_ville")
        val KEY_WHATSAPP = stringPreferencesKey("user_whatsapp")
        val KEY_CGU_ACCEPTED_VERSION = longPreferencesKey("cgu_accepted_version")
        val KEY_CGU_ACCEPTED_AT_MS = longPreferencesKey("cgu_accepted_at_ms")
    }
}

object CguPolicyConfig {
    const val CURRENT_CGU_VERSION = 1L
}
