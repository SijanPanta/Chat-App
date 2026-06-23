package com.chatapp.android.ui.common

object Validation {
    private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun username(value: String): String? =
        if (value.trim().length < 3) "Username must be at least 3 characters" else null

    fun email(value: String): String? =
        if (emailPattern.matches(value.trim())) null else "Enter a valid email address"

    fun password(value: String): String? = when {
        value.length < 8 -> "Password must be at least 8 characters"
        !value.any { it.isUpperCase() } -> "Password needs an uppercase letter"
        !value.any { it.isLowerCase() } -> "Password needs a lowercase letter"
        !value.any { it.isDigit() } -> "Password needs a number"
        !value.any { !it.isLetterOrDigit() } -> "Password needs a special character"
        else -> null
    }
}
