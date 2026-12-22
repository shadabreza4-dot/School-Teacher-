package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.baisiDataStore: DataStore<Preferences> by preferencesDataStore(name = "baisi_prefs")

enum class AppLanguage(val code: String, val displayLabel: String) {
    ENGLISH("en", "EN"),
    HINDI("hi", "हिं")
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_USER_ROLE = stringPreferencesKey("active_user_role")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val OWNER_QR_URI = stringPreferencesKey("owner_qr_uri")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override")
        val MEMBERSHIP_PRICE = stringPreferencesKey("membership_price_inr")
    }

    val languageFlow: Flow<AppLanguage> = context.baisiDataStore.data.map { prefs ->
        when (prefs[Keys.LANGUAGE]) {
            AppLanguage.HINDI.code -> AppLanguage.HINDI
            else -> AppLanguage.ENGLISH
        }
    }

    val activeUserIdFlow: Flow<String?> = context.baisiDataStore.data.map { it[Keys.ACTIVE_USER_ID] }
    val activeUserRoleFlow: Flow<String?> = context.baisiDataStore.data.map { it[Keys.ACTIVE_USER_ROLE] }
    val ownerQrUriFlow: Flow<String?> = context.baisiDataStore.data.map { it[Keys.OWNER_QR_URI] }
    val membershipPriceFlow: Flow<Int> = context.baisiDataStore.data.map {
        it[Keys.MEMBERSHIP_PRICE]?.toIntOrNull() ?: 199
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.baisiDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setActiveSession(userId: String?, role: String?) {
        context.baisiDataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.ACTIVE_USER_ID) else prefs[Keys.ACTIVE_USER_ID] = userId
            if (role == null) prefs.remove(Keys.ACTIVE_USER_ROLE) else prefs[Keys.ACTIVE_USER_ROLE] = role
        }
    }

    suspend fun setOwnerQrUri(uri: String?) {
        context.baisiDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.OWNER_QR_URI) else prefs[Keys.OWNER_QR_URI] = uri
        }
    }

    suspend fun setMembershipPrice(priceInr: Int) {
        context.baisiDataStore.edit { it[Keys.MEMBERSHIP_PRICE] = priceInr.coerceAtLeast(1).toString() }
    }

    suspend fun clearSession() {
        context.baisiDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
            prefs.remove(Keys.ACTIVE_USER_ROLE)
        }
    }
}
