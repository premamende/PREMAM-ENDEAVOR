package com.example.security

object InputValidators {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_REGEX = Regex("^[+0-9()\\s-]{7,18}$")
    private val ISO_DATE_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$")
    private val ISO_MONTH_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
    private val GITHUB_REPO_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun isValidOptionalEmail(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() || EMAIL_REGEX.matches(trimmed)
    }

    fun isValidOptionalPhone(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() || (PHONE_REGEX.matches(trimmed) && trimmed.count { it.isDigit() } >= 7)
    }

    fun isValidIsoDate(value: String): Boolean {
        return ISO_DATE_REGEX.matches(value.trim())
    }

    fun isValidOptionalIsoDate(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() || ISO_DATE_REGEX.matches(trimmed)
    }

    fun isValidMonth(value: String): Boolean {
        return ISO_MONTH_REGEX.matches(value.trim())
    }

    fun isValidNonNegativeNumber(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return true
        val parsed = trimmed.toDoubleOrNull() ?: return false
        return parsed >= 0.0 && parsed.isFinite()
    }

    fun isValidPositiveNumber(value: String): Boolean {
        val parsed = value.trim().toDoubleOrNull() ?: return false
        return parsed > 0.0 && parsed.isFinite()
    }

    fun isValidTaxPercent(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return true
        val parsed = trimmed.toDoubleOrNull() ?: return false
        return parsed in 0.0..100.0 && parsed.isFinite()
    }

    fun isValidOptionalGithubRepo(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() || GITHUB_REPO_REGEX.matches(trimmed)
    }
}
