package com.example.coursework.domain.calculator

import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.AutonomyResult
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.ForecastSummary
import com.example.coursework.domain.model.MeterReconciliation
import com.example.coursework.domain.model.TariffSettings
import com.example.coursework.domain.model.WhatIfResult
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Модуль розрахунків енергоспоживання, тарифів, прогнозу,
 * звірки з лічильником, режиму автономності та сценарію «Що, якщо».
 */
object EnergyCalculator {

    const val NIGHT_START_HOUR = 23
    const val NIGHT_END_HOUR = 7

    /**
     * Базова формула: кВт·год = Вт × години / 1000.
     */
    fun calculateKwh(powerWatts: Int, durationHours: Double): Double {
        if (powerWatts <= 0 || durationHours <= 0.0) return 0.0
        return (powerWatts * durationHours) / 1000.0
    }

    /**
     * Розрахунок вартості з урахуванням єдиного або двозонного (день/ніч) тарифу.
     */
    fun calculateCostUah(
        dayKwh: Double,
        nightKwh: Double,
        tariff: TariffSettings
    ): Double {
        return dayKwh * tariff.dayRateUah + nightKwh * tariff.nightRateUah
    }

    /**
     * Розподіл інтервалу часу [startTimestamp, endTimestamp] на денні та нічні години.
     * Нічна зона: 23:00 – 07:00.
     */
    fun splitDayNightHours(startTimestamp: Long, endTimestamp: Long): Pair<Double, Double> {
        if (endTimestamp <= startTimestamp) return 0.0 to 0.0
        val totalMinutes = ((endTimestamp - startTimestamp) / 60_000L).coerceAtLeast(1L)
        var dayMinutes = 0L
        var nightMinutes = 0L

        val cal = Calendar.getInstance()
        cal.timeInMillis = startTimestamp
        for (i in 0 until totalMinutes) {
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            if (hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR) {
                nightMinutes++
            } else {
                dayMinutes++
            }
            cal.add(Calendar.MINUTE, 1)
        }
        return (dayMinutes / 60.0) to (nightMinutes / 60.0)
    }

    /**
     * Прогноз витрат до кінця місяця за поточним середньодобовим темпом.
     */
    fun calculateMonthlyForecast(
        currentMonthKwh: Double,
        currentMonthCostUah: Double,
        previousMonthKwh: Double,
        dayOfMonth: Int,
        daysInMonth: Int,
        tariff: TariffSettings
    ): ForecastSummary {
        val safeDay = dayOfMonth.coerceIn(1, daysInMonth)
        val factor = daysInMonth.toDouble() / safeDay.toDouble()
        val projectedKwh = currentMonthKwh * factor
        val projectedCost = currentMonthCostUah * factor
        val budgetUsage = if (tariff.monthlyBudgetUah > 0) {
            (currentMonthCostUah / tariff.monthlyBudgetUah) * 100.0
        } else 0.0
        val deltaVsPrev = if (previousMonthKwh > 0.0) {
            ((projectedKwh - previousMonthKwh) / previousMonthKwh) * 100.0
        } else 0.0

        return ForecastSummary(
            currentMonthKwh = currentMonthKwh,
            currentMonthCostUah = currentMonthCostUah,
            projectedMonthKwh = projectedKwh,
            projectedMonthCostUah = projectedCost,
            budgetUsagePercent = budgetUsage,
            previousMonthKwh = previousMonthKwh,
            deltaPercentVsPrevMonth = deltaVsPrev
        )
    }

    /**
     * Звірка реальних показників лічильника з розрахунковим споживанням.
     */
    fun reconcileMeter(actualKwh: Double, calculatedKwh: Double): MeterReconciliation {
        val diff = actualKwh - calculatedKwh
        val errorPercent = if (actualKwh > 0.0) {
            (abs(diff) / actualKwh) * 100.0
        } else 0.0
        return MeterReconciliation(
            actualKwh = actualKwh,
            calculatedKwh = calculatedKwh,
            differenceKwh = diff,
            errorPercent = errorPercent
        )
    }

    /**
     * Режим автономності: розрахунок часу роботи від павербанка чи зарядної станції (EcoFlow).
     */
    fun calculateAutonomy(
        selectedAppliances: List<Appliance>,
        stationCapacityWh: Double,
        efficiencyPercent: Double = 85.0
    ): AutonomyResult {
        val totalWatts = selectedAppliances.sumOf { max(0, it.powerWatts) }
        val usableWh = (stationCapacityWh * (efficiencyPercent / 100.0)).coerceAtLeast(0.0)
        val hours = if (totalWatts > 0) usableWh / totalWatts else 0.0
        val wholeHours = hours.toInt()
        val minutes = ((hours - wholeHours) * 60).toInt()
        val formatted = if (totalWatts > 0) "${wholeHours} год ${minutes} хв" else "0 год 0 хв"

        val shares = if (totalWatts > 0) {
            selectedAppliances.map {
                it.name to (it.powerWatts.toDouble() / totalWatts.toDouble() * 100.0)
            }.sortedByDescending { it.second }
        } else emptyList()

        return AutonomyResult(
            totalPowerWatts = totalWatts,
            usableWh = usableWh,
            runtimeHours = hours,
            formattedRuntime = formatted,
            applianceShares = shares
        )
    }

    /**
     * Режим «Що, якщо»: заміна приладу на енергоефективніший та розрахунок річної економії.
     */
    fun calculateWhatIf(
        currentPowerWatts: Int,
        newPowerWatts: Int,
        dailyHours: Double,
        tariffRateUah: Double,
        replacementCostUah: Double = 0.0
    ): WhatIfResult {
        val currentAnnualKwh = calculateKwh(currentPowerWatts, dailyHours * 365.0)
        val newAnnualKwh = calculateKwh(newPowerWatts, dailyHours * 365.0)
        val savedAnnualKwh = (currentAnnualKwh - newAnnualKwh).coerceAtLeast(0.0)
        val savedAnnualUah = savedAnnualKwh * tariffRateUah
        val paybackMonths = if (replacementCostUah > 0.0 && savedAnnualUah > 0.0) {
            (replacementCostUah / (savedAnnualUah / 12.0))
        } else null

        return WhatIfResult(
            currentAnnualKwh = currentAnnualKwh,
            newAnnualKwh = newAnnualKwh,
            savedAnnualKwh = savedAnnualKwh,
            savedAnnualUah = savedAnnualUah,
            paybackMonths = paybackMonths
        )
    }

    /**
     * Формування CSV-звіту за списком записів споживання.
     */
    fun buildCsvReport(logs: List<ConsumptionLog>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("Дата,Прилад,Кімната,Тривалість (год),День (кВт·год),Ніч (кВт·год),Всього (кВт·год),Вартість (грн),Джерело")
        for (log in logs) {
            val dateStr = sdf.format(Date(log.dateTimestamp))
            sb.appendLine(
                "$dateStr,\"${log.applianceName}\",\"${log.room.displayName}\"," +
                    "${String.format(Locale.US, "%.2f", log.durationHours)}," +
                    "${String.format(Locale.US, "%.3f", log.dayKwh)}," +
                    "${String.format(Locale.US, "%.3f", log.nightKwh)}," +
                    "${String.format(Locale.US, "%.3f", log.totalKwh)}," +
                    "${String.format(Locale.US, "%.2f", log.costUah)}," +
                    "${log.sourceType.displayName}"
            )
        }
        return sb.toString()
    }
}
