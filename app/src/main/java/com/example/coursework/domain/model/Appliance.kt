package com.example.coursework.domain.model

/**
 * Основна модель побутового електроприладу.
 */
data class Appliance(
    val id: Long = 0L,
    val name: String,
    val room: RoomType,
    val powerWatts: Int,
    val standbyWatts: Int = 0,
    val isActiveNow: Boolean = false,
    val activeSinceTimestamp: Long? = null,
    val dailyScheduleHours: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis()
)

data class AppliancePreset(
    val name: String,
    val room: RoomType,
    val powerWatts: Int,
    val standbyWatts: Int,
    val dailyScheduleHours: Double = 0.0
)

object AppliancePresets {
    val defaultList = listOf(
        AppliancePreset("Холодильник", RoomType.KITCHEN, 150, 0, 8.0),
        AppliancePreset("Електрочайник", RoomType.KITCHEN, 2000, 0, 0.3),
        AppliancePreset("Бойлер 80 л", RoomType.BATHROOM, 1800, 15, 2.5),
        AppliancePreset("Пральна машина", RoomType.BATHROOM, 1900, 2, 0.5),
        AppliancePreset("Ноутбук", RoomType.OFFICE, 65, 2, 6.0),
        AppliancePreset("Wi-Fi роутер", RoomType.LIVING_ROOM, 12, 0, 24.0),
        AppliancePreset("Телевізор LED", RoomType.LIVING_ROOM, 90, 3, 3.5),
        AppliancePreset("Кондиціонер", RoomType.BEDROOM, 1200, 5, 0.0),
        AppliancePreset("Обігрівач", RoomType.BEDROOM, 1500, 0, 0.0),
        AppliancePreset("LED-лампа", RoomType.LIVING_ROOM, 10, 0, 5.0)
    )
}
