package com.example.coursework.data.local

import android.content.Context
import com.example.coursework.domain.model.TariffSettings
import java.util.UUID

class SettingsPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("energy_monitor_prefs", Context.MODE_PRIVATE)

    fun loadTariffSettings(): TariffSettings {
        return TariffSettings(
            isTwoZone = prefs.getBoolean(KEY_TWO_ZONE, true),
            dayRateUah = prefs.getString(KEY_DAY_RATE, "4.32")?.toDoubleOrNull() ?: 4.32,
            nightRateMultiplier = prefs.getString(KEY_NIGHT_MULT, "0.5")?.toDoubleOrNull() ?: 0.5,
            monthlyBudgetUah = prefs.getString(KEY_BUDGET, "1500.0")?.toDoubleOrNull() ?: 1500.0,
            monthlyLimitKwh = prefs.getString(KEY_LIMIT_KWH, "350.0")?.toDoubleOrNull() ?: 350.0,
            includeStandby = prefs.getBoolean(KEY_STANDBY, true),
            cityName = prefs.getString(KEY_CITY, "Київ") ?: "Київ",
            serverUrl = prefs.getString(KEY_SERVER_URL, "http://127.0.0.1:8080") ?: "http://127.0.0.1:8080"
        )
    }

    fun saveTariffSettings(settings: TariffSettings) {
        prefs.edit()
            .putBoolean(KEY_TWO_ZONE, settings.isTwoZone)
            .putString(KEY_DAY_RATE, settings.dayRateUah.toString())
            .putString(KEY_NIGHT_MULT, settings.nightRateMultiplier.toString())
            .putString(KEY_BUDGET, settings.monthlyBudgetUah.toString())
            .putString(KEY_LIMIT_KWH, settings.monthlyLimitKwh.toString())
            .putBoolean(KEY_STANDBY, settings.includeStandby)
            .putString(KEY_CITY, settings.cityName)
            .putString(KEY_SERVER_URL, settings.serverUrl)
            .apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "android-${UUID.randomUUID().toString().take(8)}"
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun getLastSyncTimestamp(): Long = prefs.getLong(KEY_LAST_SYNC, 0L)

    fun saveLastSyncTimestamp(ts: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC, ts).apply()
    }

    companion object {
        private const val KEY_TWO_ZONE = "is_two_zone"
        private const val KEY_DAY_RATE = "day_rate_uah"
        private const val KEY_NIGHT_MULT = "night_mult"
        private const val KEY_BUDGET = "monthly_budget_uah"
        private const val KEY_LIMIT_KWH = "monthly_limit_kwh"
        private const val KEY_STANDBY = "include_standby"
        private const val KEY_CITY = "city_name"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_LAST_SYNC = "last_sync_ts"
    }
}
