package com.example.coursework.domain.model

enum class AnalyticsPeriod(val displayName: String) {
    DAY("День"),
    WEEK("Тиждень"),
    MONTH("Місяць")
}

data class DailyConsumptionPoint(
    val label: String,
    val kwh: Double,
    val costUah: Double
)

data class BreakdownItem(
    val label: String,
    val kwh: Double,
    val costUah: Double,
    val sharePercent: Double
)

data class ForecastSummary(
    val currentMonthKwh: Double,
    val currentMonthCostUah: Double,
    val projectedMonthKwh: Double,
    val projectedMonthCostUah: Double,
    val budgetUsagePercent: Double,
    val previousMonthKwh: Double,
    val deltaPercentVsPrevMonth: Double
)

data class MeterReconciliation(
    val actualKwh: Double,
    val calculatedKwh: Double,
    val differenceKwh: Double,
    val errorPercent: Double
)

data class AutonomyResult(
    val totalPowerWatts: Int,
    val usableWh: Double,
    val runtimeHours: Double,
    val formattedRuntime: String,
    val applianceShares: List<Pair<String, Double>>
)

data class WhatIfResult(
    val currentAnnualKwh: Double,
    val newAnnualKwh: Double,
    val savedAnnualKwh: Double,
    val savedAnnualUah: Double,
    val paybackMonths: Double?
)
