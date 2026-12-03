package com.example.coursework.domain.model

enum class RoomType(val displayName: String) {
    KITCHEN("Кухня"),
    LIVING_ROOM("Вітальня"),
    BEDROOM("Спальня"),
    BATHROOM("Ванна"),
    OFFICE("Кабінет"),
    OTHER("Інше")
}

enum class LogSourceType(val displayName: String) {
    MANUAL("Вручну"),
    TIMER("Таймер"),
    SCHEDULE("Графік")
}
