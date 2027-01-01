package com.m2redx.whtandroid.domain.shopping

import java.util.Locale
import kotlin.random.Random

/** What someone types to join a shared list. */
object InviteCode {

    const val LENGTH = 8

    /** Without the letters and digits that look alike. The access rules of the server know these too. */
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** @param random has to be hard to predict. */
    fun create(random: Random): String = String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** Two halves, which are easier to read out. */
    fun format(code: String): String = code.chunked(LENGTH / 2).joinToString("-")

    /** The code in what the user typed or pasted, or null if there is none. */
    fun parse(text: String): String? =
        text.uppercase(Locale.ROOT).filterNot { it.isWhitespace() || it == '-' }.takeIf { it.length == LENGTH && it.all(ALPHABET::contains) }
}
