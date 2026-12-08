package com.recess.app.domain

import java.security.SecureRandom

/** Collection tokens are short, human-readable and single use. */
object CollectionTokens {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(random: SecureRandom = SecureRandom(), prefix: String = "RC"): String {
        val body = buildString {
            repeat(5) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return "$prefix-$body"
    }

    /** Staff type tokens by hand: ignore case, spacing and dashes. */
    fun normalize(input: String): String {
        val letters = input.filter { it.isLetterOrDigit() }.uppercase()
        return if (letters.startsWith("RC") && letters.length > 2) {
            "RC-" + letters.removePrefix("RC").take(5)
        } else {
            letters
        }
    }
}
