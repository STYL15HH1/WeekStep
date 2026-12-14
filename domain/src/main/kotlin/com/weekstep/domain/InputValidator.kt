package com.weekstep.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException

object InputValidator {
    /** Accept dot or comma decimal separators; never silently round user input. */
    fun distanceMeters(text: String): Long? {
        val normalized = text.trim().replace(',', '.')
        if (!Regex("[0-9]+(\\.[0-9]{1,3})?").matches(normalized)) return null
        return try {
            BigDecimal(normalized).multiply(BigDecimal(1000)).longValueExact().takeIf { it in 1..1_000_000 }
        } catch (_: ArithmeticException) { null }
    }
    fun activityDate(text: String, today: LocalDate): LocalDate? = try {
        LocalDate.parse(text.trim()).takeUnless { it.isAfter(today) }
    } catch (_: DateTimeParseException) { null }
}
