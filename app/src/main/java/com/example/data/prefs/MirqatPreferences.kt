package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mirqat_prefs")

enum class GeminiModelTier(
    val modelId: String,
    val titleAr: String,
    val subtitleAr: String
) {
    FAST(
        modelId = "gemini-3.8-flash",
        titleAr = "السريع",
        subtitleAr = "توازن ممتاز بين السرعة ودقة التحليل والتلخيص"
    ),
    ANALYTICAL(
        modelId = "gemini-4-argon",
        titleAr = "التحليلي",
        subtitleAr = "عمق استنباطي عالٍ لاستخراج القواعد والمقارنة"
    ),
    LITE(
        modelId = "gemini-3.5-flash-lite",
        titleAr = "الخفيف",
        subtitleAr = "استجابة فورية للمصطلحات والأسئلة السريعة"
    )
}

enum class ConnectionState(val labelAr: String) {
    UNCONFIGURED("بحاجة لمفتاح ربط"),
    READY("متصل وجاهز"),
    TESTING("جارٍ التحقق..."),
    ERROR("تعذر الاتصال")
}

data class UserSettings(
    val learnerName: String = "طالب العلم",
    val apiKey: String = "",
    val modelTier: GeminiModelTier = GeminiModelTier.FAST,
    val themeMode: AppThemeMode = AppThemeMode.WARM_PAPER,
    val defaultRoundLength: Int = 8,
    val dailyPageGoal: Int = 16,
    val connectionState: ConnectionState = ConnectionState.UNCONFIGURED,
    val connectionMessage: String = "أدخل مفتاح Gemini API واضغط اختبار الاتصال.",
    val isSeeded: Boolean = false
)

class MirqatPreferences(private val context: Context) {

    private object Keys {
        val LEARNER_NAME = stringPreferencesKey("learner_name")
        val API_KEY = stringPreferencesKey("gemini_api_key")
        val MODEL_TIER = stringPreferencesKey("gemini_model_tier")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_ROUND_LENGTH = intPreferencesKey("default_round_length")
        val DAILY_PAGE_GOAL = intPreferencesKey("daily_page_goal")
        val CONNECTION_STATE = stringPreferencesKey("connection_state")
        val CONNECTION_MESSAGE = stringPreferencesKey("connection_message")
        val IS_SEEDED = booleanPreferencesKey("is_seeded")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val apiKey = prefs[Keys.API_KEY].orEmpty()
        val storedState = prefs[Keys.CONNECTION_STATE]
            ?.let { runCatching { ConnectionState.valueOf(it) }.getOrNull() }
            ?: if (apiKey.isBlank()) ConnectionState.UNCONFIGURED else ConnectionState.READY
        UserSettings(
            learnerName = prefs[Keys.LEARNER_NAME] ?: "طالب العلم",
            apiKey = apiKey,
            modelTier = prefs[Keys.MODEL_TIER]
                ?.let { runCatching { GeminiModelTier.valueOf(it) }.getOrNull() }
                ?: GeminiModelTier.FAST,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.WARM_PAPER,
            defaultRoundLength = (prefs[Keys.DEFAULT_ROUND_LENGTH] ?: 8).coerceIn(4, 30),
            dailyPageGoal = (prefs[Keys.DAILY_PAGE_GOAL] ?: 16).coerceIn(4, 100),
            connectionState = storedState,
            connectionMessage = prefs[Keys.CONNECTION_MESSAGE]
                ?: if (apiKey.isBlank()) "أدخل مفتاح Gemini API واضغط اختبار الاتصال." else "المفتاح محفوظ وجاهز للاستخدام.",
            isSeeded = prefs[Keys.IS_SEEDED] ?: false
        )
    }

    suspend fun updateLearnerName(name: String) {
        context.dataStore.edit { it[Keys.LEARNER_NAME] = name.ifBlank { "طالب العلم" } }
    }

    suspend fun updateApiKey(apiKey: String) {
        context.dataStore.edit {
            val trimmed = apiKey.trim()
            it[Keys.API_KEY] = trimmed
            if (trimmed.isEmpty()) {
                it[Keys.CONNECTION_STATE] = ConnectionState.UNCONFIGURED.name
                it[Keys.CONNECTION_MESSAGE] = "أدخل مفتاح Gemini API واضغط اختبار الاتصال."
            } else {
                it[Keys.CONNECTION_STATE] = ConnectionState.READY.name
                it[Keys.CONNECTION_MESSAGE] = "تم حفظ المفتاح. يُنصح باختبار الاتصال للتحقق."
            }
        }
    }

    suspend fun updateConnectionStatus(state: ConnectionState, message: String) {
        context.dataStore.edit {
            it[Keys.CONNECTION_STATE] = state.name
            it[Keys.CONNECTION_MESSAGE] = message
        }
    }

    suspend fun updateModelTier(tier: GeminiModelTier) {
        context.dataStore.edit { it[Keys.MODEL_TIER] = tier.name }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateDefaultRoundLength(length: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_ROUND_LENGTH] = length.coerceIn(4, 30) }
    }

    suspend fun updateDailyPageGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_PAGE_GOAL] = goal.coerceIn(4, 100) }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.IS_SEEDED] = true }
    }
}
