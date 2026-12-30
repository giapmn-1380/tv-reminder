package com.giapmn.tvreminder.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.serialization.Serializable

@Serializable
data class PinAttempts(
    val failures: Int = 0,
    val lastFailureElapsedMs: Long = 0,
    val bootId: Int = 0,
)

/** Kiểm tra PIN và bắt chờ khi nhập sai nhiều lần. */
object PinGuard {
    const val PIN_LENGTH = 4

    private const val FAILURES_PER_BLOCK = 5
    private val WAITS_MS = longArrayOf(60_000, 5 * 60_000, 15 * 60_000)

    private const val ITERATIONS = 20_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun recordFailure(attempts: PinAttempts, now: ClockReading): PinAttempts =
        if (remainingWaitMs(attempts, now) > 0) attempts
        else PinAttempts(attempts.failures + 1, now.elapsedMs, now.bootId)

    /** Số lần còn được nhập sai trước khi phải chờ. */
    fun triesLeft(attempts: PinAttempts): Int = FAILURES_PER_BLOCK - attempts.failures % FAILURES_PER_BLOCK

    /** Khởi động lại không rút ngắn được: thời gian chờ tính lại từ lúc bật máy. */
    fun remainingWaitMs(attempts: PinAttempts, now: ClockReading): Long {
        val isBlocked = attempts.failures > 0 && attempts.failures % FAILURES_PER_BLOCK == 0
        if (!isBlocked) return 0
        val block = attempts.failures / FAILURES_PER_BLOCK - 1
        val waitMs = WAITS_MS[block.coerceAtMost(WAITS_MS.lastIndex)]
        val since = if (attempts.bootId == now.bootId) attempts.lastFailureElapsedMs else 0
        return (since + waitMs - now.elapsedMs).coerceAtLeast(0)
    }

    fun hash(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val encoder = Base64.getEncoder()
        return "${encoder.encodeToString(salt)}:${encoder.encodeToString(derive(pin, salt))}"
    }

    fun matches(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(':')
        if (parts.size != 2) return false
        return try {
            val (salt, expected) = parts.map(Base64.getDecoder()::decode)
            MessageDigest.isEqual(expected, derive(pin, salt))
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS))
            .encoded
}
