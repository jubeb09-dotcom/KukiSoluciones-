package com.kukisoluciones.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToLong

/** Business calendar for Kuki Soluciones: installments are due Monday through Friday only. */
object LoanRules {
    fun nextBusinessDay(date: LocalDate): LocalDate {
        var candidate = date.plusDays(1)
        while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    fun installmentDates(deliveredAt: LocalDate, count: Int): List<LocalDate> {
        require(count > 0) { "El préstamo debe tener al menos una cuota." }
        val dates = ArrayList<LocalDate>(count)
        var due = nextBusinessDay(deliveredAt)
        repeat(count) {
            dates += due
            due = due.plusDays(1)
            while (due.dayOfWeek == DayOfWeek.SATURDAY || due.dayOfWeek == DayOfWeek.SUNDAY) {
                due = due.plusDays(1)
            }
        }
        return dates
    }

    fun calculateTotals(principalCents: Long, interestPercent: Double, installments: Int): LoanTotals {
        require(principalCents > 0) { "El capital debe ser mayor que cero." }
        require(interestPercent >= 0.0) { "El interés no puede ser negativo." }
        require(installments > 0) { "El número de cuotas debe ser mayor que cero." }
        val interest = (principalCents * interestPercent / 100.0).roundToLong()
        val total = principalCents + interest
        val regularInstallment = total / installments
        val lastInstallment = total - regularInstallment * (installments - 1)
        return LoanTotals(principalCents, interest, total, regularInstallment, lastInstallment)
    }
}

data class LoanTotals(
    val principalCents: Long,
    val interestCents: Long,
    val totalCents: Long,
    val regularInstallmentCents: Long,
    val lastInstallmentCents: Long
)
