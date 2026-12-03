package com.example.coursework

import com.example.coursework.data.remote.dto.toDomain
import com.example.coursework.data.remote.dto.toDto
import com.example.coursework.domain.calculator.EnergyCalculator
import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.LogSourceType
import com.example.coursework.domain.model.RoomType
import com.example.coursework.domain.model.TariffSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class EnergyCalculatorTest {

    @Test
    fun calculateKwh_returnsExpectedValue() {
        val kwh = EnergyCalculator.calculateKwh(powerWatts = 2000, durationHours = 1.5)
        assertEquals(3.0, kwh, 0.0001)
    }

    @Test
    fun calculateKwh_withNonPositiveInput_returnsZero() {
        assertEquals(0.0, EnergyCalculator.calculateKwh(0, 2.0), 0.0001)
        assertEquals(0.0, EnergyCalculator.calculateKwh(1500, -1.0), 0.0001)
    }

    @Test
    fun calculateCostUah_appliesTwoZoneTariff() {
        val tariff = TariffSettings(isTwoZone = true, dayRateUah = 4.32, nightRateMultiplier = 0.5)
        val cost = EnergyCalculator.calculateCostUah(dayKwh = 10.0, nightKwh = 10.0, tariff = tariff)
        assertEquals(64.8, cost, 0.01)
    }

    @Test
    fun calculateCostUah_appliesSingleZoneTariff() {
        val tariff = TariffSettings(isTwoZone = false, dayRateUah = 4.32)
        val cost = EnergyCalculator.calculateCostUah(dayKwh = 10.0, nightKwh = 10.0, tariff = tariff)
        assertEquals(86.4, cost, 0.01)
    }

    @Test
    fun splitDayNightHours_splitsBoundaryCorrectly() {
        val start = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 4, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val (dayH, nightH) = EnergyCalculator.splitDayNightHours(start, end)
        assertEquals(1.0, dayH, 0.05)
        assertEquals(2.0, nightH, 0.05)
    }

    @Test
    fun calculateMonthlyForecast_projectsEndOfMonth() {
        val tariff = TariffSettings(monthlyBudgetUah = 1500.0)
        val forecast = EnergyCalculator.calculateMonthlyForecast(
            currentMonthKwh = 150.0,
            currentMonthCostUah = 600.0,
            previousMonthKwh = 280.0,
            dayOfMonth = 15,
            daysInMonth = 30,
            tariff = tariff
        )
        assertEquals(300.0, forecast.projectedMonthKwh, 0.1)
        assertEquals(1200.0, forecast.projectedMonthCostUah, 0.1)
        assertEquals(40.0, forecast.budgetUsagePercent, 0.1)
    }

    @Test
    fun calculateAutonomy_returnsExpectedHours() {
        val devices = listOf(
            Appliance(1L, "Роутер", RoomType.LIVING_ROOM, 12),
            Appliance(2L, "Ноутбук", RoomType.OFFICE, 68)
        )
        val result = EnergyCalculator.calculateAutonomy(
            selectedAppliances = devices,
            stationCapacityWh = 512.0,
            efficiencyPercent = 85.0
        )
        assertEquals(80, result.totalPowerWatts)
        assertEquals(5.44, result.runtimeHours, 0.01)
    }

    @Test
    fun calculateWhatIf_returnsSavingsAndPayback() {
        val res = EnergyCalculator.calculateWhatIf(
            currentPowerWatts = 60,
            newPowerWatts = 10,
            dailyHours = 5.0,
            tariffRateUah = 4.32,
            replacementCostUah = 200.0
        )
        assertEquals(91.25, res.savedAnnualKwh, 0.01)
        assertEquals(394.2, res.savedAnnualUah, 0.1)
        assertNotNull(res.paybackMonths)
    }

    @Test
    fun reconcileMeter_computesDifferenceAndError() {
        val rec = EnergyCalculator.reconcileMeter(actualKwh = 200.0, calculatedKwh = 186.0)
        assertEquals(14.0, rec.differenceKwh, 0.001)
        assertEquals(7.0, rec.errorPercent, 0.01)
    }

    @Test
    fun buildCsvReport_containsHeaderAndRow() {
        val logs = listOf(
            ConsumptionLog(1L, 1L, "Бойлер 80 л", RoomType.BATHROOM, 1700000000000L, 2.0, 2.4, 1.2, 3.6, 12.96, LogSourceType.TIMER)
        )
        val csv = EnergyCalculator.buildCsvReport(logs)
        assertTrue(csv.contains("Дата,Прилад,Кімната"))
        assertTrue(csv.contains("Бойлер 80 л"))
        assertTrue(csv.contains("12.96"))
    }

    @Test
    fun applianceDto_roundTripPreservesFields() {
        val original = Appliance(7L, "Чайник", RoomType.KITCHEN, 2000, 0, dailyScheduleHours = 0.5)
        val restored = original.toDto().toDomain()
        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.room, restored.room)
        assertEquals(original.powerWatts, restored.powerWatts)
    }
}
