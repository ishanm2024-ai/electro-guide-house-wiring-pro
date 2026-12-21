package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.core.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "electro_guide_settings")

data class UserSettings(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val gridSnapEnabled: Boolean = true,
    val defaultDropAllowanceFt: Double = 8.0,
    val defaultSwitchDropFt: Double = 5.0,
    val defaultWastagePct: Double = 10.0,
    val companyName: String = "ELECTRO GUIDE",
    val electricianName: String = "",
    val electricianPhone: String = "",
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val GRID_SNAP = booleanPreferencesKey("grid_snap")
        val DROP_FT = doublePreferencesKey("drop_allowance_ft")
        val SWITCH_DROP_FT = doublePreferencesKey("switch_drop_ft")
        val WASTAGE_PCT = doublePreferencesKey("wastage_pct")
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val ELECTRICIAN_NAME = stringPreferencesKey("electrician_name")
        val ELECTRICIAN_PHONE = stringPreferencesKey("electrician_phone")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        UserSettings(
            language = enumValues<AppLanguage>().firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN,
            themeMode = enumValues<ThemeMode>().firstOrNull { it.code == prefs[Keys.THEME_MODE] } ?: ThemeMode.DARK,
            unitSystem = enumValues<UnitSystem>().firstOrNull { it.code == prefs[Keys.UNIT_SYSTEM] } ?: UnitSystem.IMPERIAL,
            gridSnapEnabled = prefs[Keys.GRID_SNAP] ?: true,
            defaultDropAllowanceFt = prefs[Keys.DROP_FT] ?: 8.0,
            defaultSwitchDropFt = prefs[Keys.SWITCH_DROP_FT] ?: 5.0,
            defaultWastagePct = prefs[Keys.WASTAGE_PCT] ?: 10.0,
            companyName = prefs[Keys.COMPANY_NAME] ?: "ELECTRO GUIDE",
            electricianName = prefs[Keys.ELECTRICIAN_NAME] ?: "",
            electricianPhone = prefs[Keys.ELECTRICIAN_PHONE] ?: "",
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setUnitSystem(system: UnitSystem) {
        context.settingsDataStore.edit { it[Keys.UNIT_SYSTEM] = system.code }
    }

    suspend fun setGridSnap(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.GRID_SNAP] = enabled }
    }

    suspend fun updateAllowances(dropFt: Double, switchDropFt: Double, wastagePct: Double) {
        context.settingsDataStore.edit {
            it[Keys.DROP_FT] = dropFt.coerceIn(0.0, 30.0)
            it[Keys.SWITCH_DROP_FT] = switchDropFt.coerceIn(0.0, 20.0)
            it[Keys.WASTAGE_PCT] = wastagePct.coerceIn(0.0, 50.0)
        }
    }

    suspend fun updateBranding(companyName: String, electricianName: String, phone: String) {
        context.settingsDataStore.edit {
            it[Keys.COMPANY_NAME] = companyName.ifBlank { "ELECTRO GUIDE" }
            it[Keys.ELECTRICIAN_NAME] = electricianName
            it[Keys.ELECTRICIAN_PHONE] = phone
        }
    }
}
