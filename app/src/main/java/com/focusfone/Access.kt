package com.focusfone

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object Access {
    const val WAIT_MS = 5 * 60_000L
    fun validPattern(pattern: String) = pattern.isNotEmpty() && pattern.all { it == 'U' || it == 'D' }

    fun nextPress(history: String, key: Char, pattern: String) = (history + key).takeLast(pattern.length)

    private val interval = Regex("""(\d\d:\d\d)-(\d\d:\d\d)""")

    private fun windows(text: String): List<Pair<LocalTime, LocalTime>> {
        val result = mutableListOf<Pair<LocalTime, LocalTime>>()
        for (part in text.split(',')) {
            val match = interval.matchEntire(part.trim()) ?: return emptyList()
            val (a, b) = match.destructured
            val (start, end) = try {
                LocalTime.parse(a) to LocalTime.parse(b)
            } catch (_: DateTimeParseException) {
                return emptyList()
            }
            val length = (end.toSecondOfDay() - start.toSecondOfDay() + 86400) % 86400
            if (length <= WAIT_MS / 1000) return emptyList()
            val window = start to end
            if (result.any { it.covers(start) || window.covers(it.first) }) return emptyList()
            result.add(window)
        }
        return result
    }

    private fun Pair<LocalTime, LocalTime>.covers(time: LocalTime) =
        if (first < second) time >= first && time < second else time >= first || time < second

    fun valid(text: String) = windows(text).isNotEmpty()

    fun allowed(now: Long, start: Long, end: Long) = now >= start + WAIT_MS && now < end

    fun remaining(text: String, now: ZonedDateTime): Long {
        val time = now.toLocalTime()
        val end = windows(text).firstOrNull { it.covers(time) }?.second ?: return 0L
        val date = if (end > time) now.toLocalDate() else now.toLocalDate().plusDays(1)
        return Duration.between(now, date.atTime(end).atZone(now.zone)).toMillis()
    }

    private fun hash(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, 600_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun create(password: CharArray): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return Base64.getEncoder().encodeToString(salt + hash(password, salt))
    }

    fun matches(password: CharArray, saved: String): Boolean {
        val bytes = Base64.getDecoder().decode(saved)
        return bytes.size == 48 && MessageDigest.isEqual(
            bytes.copyOfRange(16, 48), hash(password, bytes.copyOfRange(0, 16))
        )
    }
}
