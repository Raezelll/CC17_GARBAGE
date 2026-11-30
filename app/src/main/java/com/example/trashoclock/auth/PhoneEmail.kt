package com.example.trashoclock.auth

/**
 * Philippine mobile numbers in 63XXXXXXXXXX form, accepting what people usually type:
 * "9171234567", "09171234567", "639171234567" or "+63 917 123 4567".
 * Returns null when the digits aren't a 10-digit number after the country code.
 */
fun normalizePhone(input: String): String? {
    val digits = input.filter(Char::isDigit)
    val local = when {
        digits.length == 12 && digits.startsWith("63") -> digits.drop(2)
        digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
        digits.length == 10 -> digits
        else -> return null
    }
    return "63$local"
}

/**
 * Firebase's password sign-in only accepts emails, so Sign Up and Login both turn the
 * phone number into the same stand-in address, "639171234567@trashoclock.app".
 * The user never sees it.
 */
fun phoneToEmail(normalizedPhone: String): String = "$normalizedPhone@trashoclock.app"
