package com.example.coursework.domain.model

/**
 * Запис фактичного або запланованого споживання електроенергії приладом.
 */
data class ConsumptionLog(
    val id: Long = 0L,
    val applianceId: Long,
    val applianceName: String,
    val room: RoomType,
    val dateTimestamp: Long,
    val durationHours: Double,
    val dayKwh: Double,
    val nightKwh: Double,
    val totalKwh: Double,
    val costUah: Double,
    val sourceType: LogSourceType
)

/**
 * Налаштування тарифу, місячного бюджету та локації для погоди.
 */
data class TariffSettings(
    val isTwoZone: Boolean = true,
    val dayRateUah: Double = 4.32,
    val nightRateMultiplier: Double = 0.5,
    val monthlyBudgetUah: Double = 1500.0,
    val monthlyLimitKwh: Double = 350.0,
    val includeStandby: Boolean = true,
    val cityName: String = "Київ",
    val serverUrl: String = "http://127.0.0.1:8080"
) {
    val nightRateUah: Double
        get() = if (isTwoZone) dayRateUah * nightRateMultiplier else dayRateUah
}

/**
 * Показник реального електролічильника для звірки з розрахунковим споживанням.
 */
data class MeterReading(
    val id: Long = 0L,
    val dateTimestamp: Long,
    val dayValueKwh: Double,
    val nightValueKwh: Double = 0.0,
    val note: String = ""
) {
    val totalValueKwh: Double
        get() = dayValueKwh + nightValueKwh
}

/**
 * Погодні дані (Open-Meteo API — інтеграція в Етапі 2, Розділ 7).
 */
data class WeatherInfo(
    val cityName: String,
    val temperatureC: Double,
    val description: String,
    val energyTip: String
)
