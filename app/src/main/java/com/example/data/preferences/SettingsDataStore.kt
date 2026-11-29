package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatOption
import com.example.data.model.FinancialYearStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rupeeFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rupeeflow_settings"
)

data class UserSettings(
    val userName: String = "Personal Profile",
    val userEmail: String = "",
    val appTitle: String = "Hisab Khata-AI",
    val currency: CurrencyOption = CurrencyOption.INR,
    val dateFormat: DateFormatOption = DateFormatOption.DD_MMM_YYYY,
    val financialYearStart: FinancialYearStart = FinancialYearStart.APRIL,
    val darkTheme: Boolean = false,
    val smartDailyCapOverride: Double = 0.0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val APP_TITLE = stringPreferencesKey("app_title")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val FINANCIAL_YEAR_START = stringPreferencesKey("financial_year_start")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DAILY_CAP_OVERRIDE = doublePreferencesKey("daily_cap_override")
    }

    val settingsFlow: Flow<UserSettings> = context.rupeeFlowDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Personal Profile",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            appTitle = prefs[Keys.APP_TITLE] ?: "Hisab Khata-AI",
            currency = CurrencyOption.fromCode(prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.INR.code),
            dateFormat = DateFormatOption.fromPattern(
                prefs[Keys.DATE_FORMAT] ?: DateFormatOption.DD_MMM_YYYY.pattern
            ),
            financialYearStart = FinancialYearStart.fromName(
                prefs[Keys.FINANCIAL_YEAR_START] ?: FinancialYearStart.APRIL.name
            ),
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            smartDailyCapOverride = prefs[Keys.DAILY_CAP_OVERRIDE] ?: 0.0
        )
    }

    suspend fun updateProfile(name: String, email: String, appTitle: String) {
        context.rupeeFlowDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifEmpty { "Personal Profile" }
            prefs[Keys.USER_EMAIL] = email.trim()
            prefs[Keys.APP_TITLE] = appTitle.trim().ifEmpty { "Hisab Khata-AI" }
        }
    }

    suspend fun updateCurrency(currency: CurrencyOption) {
        context.rupeeFlowDataStore.edit { it[Keys.CURRENCY_CODE] = currency.code }
    }

    suspend fun updateDateFormat(dateFormat: DateFormatOption) {
        context.rupeeFlowDataStore.edit { it[Keys.DATE_FORMAT] = dateFormat.pattern }
    }

    suspend fun updateFinancialYear(fy: FinancialYearStart) {
        context.rupeeFlowDataStore.edit { it[Keys.FINANCIAL_YEAR_START] = fy.name }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.rupeeFlowDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setDailyCapOverride(cap: Double) {
        context.rupeeFlowDataStore.edit { it[Keys.DAILY_CAP_OVERRIDE] = cap.coerceAtLeast(0.0) }
    }

    suspend fun applySettings(settings: UserSettings) {
        context.rupeeFlowDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName
            prefs[Keys.USER_EMAIL] = settings.userEmail
            prefs[Keys.APP_TITLE] = settings.appTitle
            prefs[Keys.CURRENCY_CODE] = settings.currency.code
            prefs[Keys.DATE_FORMAT] = settings.dateFormat.pattern
            prefs[Keys.FINANCIAL_YEAR_START] = settings.financialYearStart.name
            prefs[Keys.DARK_THEME] = settings.darkTheme
            prefs[Keys.DAILY_CAP_OVERRIDE] = settings.smartDailyCapOverride
        }
    }

    suspend fun resetSettings() {
        context.rupeeFlowDataStore.edit { it.clear() }
    }
}
