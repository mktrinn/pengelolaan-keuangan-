package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppIconStyle
import com.example.model.AppThemePreset
import com.example.model.BackgroundCustomization
import com.example.model.CardType
import com.example.model.CurrencyCode
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sakuku_prefs")

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val SUB_CATEGORY_ENABLED = booleanPreferencesKey("sub_category_enabled")
        val BG_PHOTO_PATH = stringPreferencesKey("bg_photo_path")
        val BG_ON_OVERVIEW_HEADER = booleanPreferencesKey("bg_on_overview_header")
        val BG_ON_OVERVIEW_PAGE = booleanPreferencesKey("bg_on_overview_page")
        val BG_ON_CARDS_PAGE = booleanPreferencesKey("bg_on_cards_page")
        val BG_ON_ANALYTICS_PAGE = booleanPreferencesKey("bg_on_analytics_page")
        val BG_OVERLAY_ALPHA = floatPreferencesKey("bg_overlay_alpha")
        val SKIPPED_AUTH = booleanPreferencesKey("skipped_auth")
        val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
        val HIDDEN_CARD_TYPES = stringSetPreferencesKey("hidden_card_types")
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromName(prefs[Keys.THEME_MODE])
    }

    val themePresetFlow: Flow<AppThemePreset> = context.dataStore.data.map { prefs ->
        AppThemePreset.fromName(prefs[Keys.THEME_PRESET])
    }

    val defaultCurrencyFlow: Flow<CurrencyCode> = context.dataStore.data.map { prefs ->
        CurrencyCode.fromCode(prefs[Keys.DEFAULT_CURRENCY])
    }

    val lastSyncAtFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNC_AT]
    }

    val subCategoryEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SUB_CATEGORY_ENABLED] ?: true
    }

    val skippedAuthFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SKIPPED_AUTH] ?: false
    }

    val appIconStyleFlow: Flow<AppIconStyle> = context.dataStore.data.map { prefs ->
        AppIconStyle.fromName(prefs[Keys.APP_ICON_STYLE])
    }

    val hiddenCardTypesFlow: Flow<Set<CardType>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.HIDDEN_CARD_TYPES].orEmpty()
        raw.mapNotNull { name -> CardType.entries.firstOrNull { it.name == name } }.toSet()
    }

    val backgroundCustomizationFlow: Flow<BackgroundCustomization> = context.dataStore.data.map { prefs ->
        BackgroundCustomization(
            photoPath = prefs[Keys.BG_PHOTO_PATH],
            applyOnOverviewHeader = prefs[Keys.BG_ON_OVERVIEW_HEADER] ?: true,
            applyOnOverviewPage = prefs[Keys.BG_ON_OVERVIEW_PAGE] ?: false,
            applyOnCardsPage = prefs[Keys.BG_ON_CARDS_PAGE] ?: true,
            applyOnAnalyticsPage = prefs[Keys.BG_ON_ANALYTICS_PAGE] ?: false,
            overlayAlpha = (prefs[Keys.BG_OVERLAY_ALPHA] ?: 0.78f).coerceIn(0.45f, 0.94f)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemePreset(preset: AppThemePreset) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setDefaultCurrency(currency: CurrencyCode) {
        context.dataStore.edit { prefs -> prefs[Keys.DEFAULT_CURRENCY] = currency.code }
    }

    suspend fun setLastSyncAt(timestamp: Long) {
        context.dataStore.edit { prefs -> prefs[Keys.LAST_SYNC_AT] = timestamp }
    }

    suspend fun setSubCategoryEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.SUB_CATEGORY_ENABLED] = enabled }
    }

    suspend fun setSkippedAuth(skipped: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.SKIPPED_AUTH] = skipped }
    }

    suspend fun setAppIconStyle(style: AppIconStyle) {
        context.dataStore.edit { prefs -> prefs[Keys.APP_ICON_STYLE] = style.name }
    }

    suspend fun setCardTypeHidden(cardType: CardType, hidden: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_CARD_TYPES].orEmpty().toMutableSet()
            if (hidden) current.add(cardType.name) else current.remove(cardType.name)
            prefs[Keys.HIDDEN_CARD_TYPES] = current
        }
    }

    suspend fun setBackgroundPhotoPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) prefs.remove(Keys.BG_PHOTO_PATH)
            else prefs[Keys.BG_PHOTO_PATH] = path
        }
    }

    suspend fun updateBackgroundToggles(
        onOverviewHeader: Boolean? = null,
        onOverviewPage: Boolean? = null,
        onCardsPage: Boolean? = null,
        onAnalyticsPage: Boolean? = null,
        overlayAlpha: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            if (onOverviewHeader != null) prefs[Keys.BG_ON_OVERVIEW_HEADER] = onOverviewHeader
            if (onOverviewPage != null) prefs[Keys.BG_ON_OVERVIEW_PAGE] = onOverviewPage
            if (onCardsPage != null) prefs[Keys.BG_ON_CARDS_PAGE] = onCardsPage
            if (onAnalyticsPage != null) prefs[Keys.BG_ON_ANALYTICS_PAGE] = onAnalyticsPage
            if (overlayAlpha != null) prefs[Keys.BG_OVERLAY_ALPHA] = overlayAlpha.coerceIn(0.45f, 0.94f)
        }
    }
}
