package com.narotech.minmanage.data.settings

import android.content.Context
import android.os.Environment
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.narotech.minmanage.ui.theme.AccentPreset
import com.narotech.minmanage.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "minmanage_settings")

enum class SortField(val id: String, val label: String) {
    NAME("name", "Name"),
    SIZE("size", "Size"),
    DATE("date", "Modified Date"),
    TYPE("type", "Type");

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.id == id } ?: NAME
    }
}

enum class SortOrder(val id: String, val label: String) {
    ASC("asc", "Ascending"),
    DESC("desc", "Descending");

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.id == id } ?: ASC
    }
}

enum class ConflictPolicy(val id: String, val label: String) {
    ASK("ask", "Ask Every Time"),
    KEEP_BOTH("keep_both", "Auto Rename (Keep Both)"),
    OVERWRITE("overwrite", "Overwrite Existing"),
    SKIP("skip", "Skip Existing");

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.id == id } ?: KEEP_BOTH
    }
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.LOGO_BLUE,
    val customAccentHex: Long = 0xFF1045DDL,
    val languageCode: String = "system",
    val defaultLocation: String = Environment.getExternalStorageDirectory().absolutePath,
    val isGridLayout: Boolean = false,
    val showHiddenFiles: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val sortField: SortField = SortField.NAME,
    val sortOrder: SortOrder = SortOrder.ASC,
    val conflictPolicy: ConflictPolicy = ConflictPolicy.KEEP_BOTH,
    val extractionDestination: String = "subfolder",
    val defaultCompressionFormat: String = "zip",
    val betaUpdatesEnabled: Boolean = false,
    val lastUpdateCheckMs: Long = 0L,
    val dismissedReleaseTag: String = ""
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val LANGUAGE = stringPreferencesKey("language_code")
        val DEFAULT_LOCATION = stringPreferencesKey("default_location")
        val IS_GRID_LAYOUT = booleanPreferencesKey("is_grid_layout")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_files")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_before_delete")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val CONFLICT_POLICY = stringPreferencesKey("conflict_policy")
        val EXTRACTION_DEST = stringPreferencesKey("extraction_dest")
        val COMPRESSION_FORMAT = stringPreferencesKey("compression_format")
        val BETA_UPDATES = booleanPreferencesKey("beta_updates")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_ms")
        val DISMISSED_TAG = stringPreferencesKey("dismissed_release_tag")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.id),
            accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.LOGO_BLUE.id),
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: 0xFF1045DDL,
            languageCode = prefs[Keys.LANGUAGE] ?: "system",
            defaultLocation = prefs[Keys.DEFAULT_LOCATION]
                ?: Environment.getExternalStorageDirectory().absolutePath,
            isGridLayout = prefs[Keys.IS_GRID_LAYOUT] ?: false,
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
            confirmBeforeDelete = prefs[Keys.CONFIRM_DELETE] ?: true,
            sortField = SortField.fromId(prefs[Keys.SORT_FIELD] ?: SortField.NAME.id),
            sortOrder = SortOrder.fromId(prefs[Keys.SORT_ORDER] ?: SortOrder.ASC.id),
            conflictPolicy = ConflictPolicy.fromId(prefs[Keys.CONFLICT_POLICY] ?: ConflictPolicy.KEEP_BOTH.id),
            extractionDestination = prefs[Keys.EXTRACTION_DEST] ?: "subfolder",
            defaultCompressionFormat = prefs[Keys.COMPRESSION_FORMAT] ?: "zip",
            betaUpdatesEnabled = prefs[Keys.BETA_UPDATES] ?: false,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            dismissedReleaseTag = prefs[Keys.DISMISSED_TAG] ?: ""
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.id }
    }

    suspend fun setCustomAccentHex(hex: Long) {
        context.dataStore.edit {
            it[Keys.ACCENT_PRESET] = AccentPreset.CUSTOM.id
            it[Keys.CUSTOM_ACCENT_HEX] = hex
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setDefaultLocation(path: String) {
        context.dataStore.edit { it[Keys.DEFAULT_LOCATION] = path }
    }

    suspend fun setGridLayout(isGrid: Boolean) {
        context.dataStore.edit { it[Keys.IS_GRID_LAYOUT] = isGrid }
    }

    suspend fun setShowHiddenFiles(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HIDDEN] = show }
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_DELETE] = confirm }
    }

    suspend fun setSort(field: SortField, order: SortOrder) {
        context.dataStore.edit {
            it[Keys.SORT_FIELD] = field.id
            it[Keys.SORT_ORDER] = order.id
        }
    }

    suspend fun setConflictPolicy(policy: ConflictPolicy) {
        context.dataStore.edit { it[Keys.CONFLICT_POLICY] = policy.id }
    }

    suspend fun setExtractionDestination(dest: String) {
        context.dataStore.edit { it[Keys.EXTRACTION_DEST] = dest }
    }

    suspend fun setDefaultCompressionFormat(format: String) {
        context.dataStore.edit { it[Keys.COMPRESSION_FORMAT] = format }
    }

    suspend fun setBetaUpdatesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BETA_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckMs(ms: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK] = ms }
    }

    suspend fun setDismissedReleaseTag(tag: String) {
        context.dataStore.edit { it[Keys.DISMISSED_TAG] = tag }
    }
}
