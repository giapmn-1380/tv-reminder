package com.giapmn.tvreminder.data

import androidx.datastore.core.CorruptionException
import com.giapmn.tvreminder.domain.Activity
import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.ClockReading
import com.giapmn.tvreminder.domain.Exemption
import com.giapmn.tvreminder.domain.GuardConfig
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.PinAttempts
import com.giapmn.tvreminder.domain.PowerGap
import com.giapmn.tvreminder.domain.Prompt
import com.giapmn.tvreminder.domain.SessionState
import com.giapmn.tvreminder.domain.UsageMeter
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class JsonSerializerTest {
    private val full = SessionState(
        lastReading = ClockReading(elapsedMs = 12_345, wallMs = 1_800_000_000_000, bootId = 42, isAutoTime = false),
        lastActivity = Activity.PROMPTED,
        tv = UsageMeter(usedMs = 70, extraMs = 15, acknowledgedStage = 2),
        youtube = UsageMeter(usedMs = 40, acknowledgedStage = 1),
        prompt = Prompt(stage = 3, reason = AppCategory.YOUTUBE),
        restedMs = 99,
        powerGap = PowerGap(offSinceWallMs = 5, restBeforeMs = 6, creditedMs = 7, watchedSinceBoot = true),
        exemption = Exemption.Timed(untilElapsedMs = 77, bootId = 42),
    )

    @Test
    fun `lưu rồi đọc lại giữ nguyên mọi trường`() {
        assertEquals(full, roundTrip(full))
    }

    @Test
    fun `tạm tắt đến khi tắt tivi cũng được giữ`() {
        val state = SessionState(exemption = Exemption.UntilScreenOff(bootId = 3))
        assertEquals(state, roundTrip(state))
    }

    @Test
    fun `tệp hỏng báo lỗi hỏng dữ liệu để DataStore thay bằng phiên mới`() {
        for (broken in listOf("", "{", "không phải json", """{"tv":5}""")) {
            assertThrows(CorruptionException::class.java) {
                runBlocking { SessionSerializer.readFrom(broken.byteInputStream()) }
            }
        }
    }

    @Test
    fun `đọc được tệp có trường lạ của phiên bản khác`() {
        val state = runBlocking { SessionSerializer.readFrom("""{"restedMs":5,"moi":1}""".byteInputStream()) }
        assertEquals(SessionState(restedMs = 5), state)
    }

    @Test
    fun `cài đặt của phụ huynh cũng lưu rồi đọc lại được`() {
        val config = GuardConfig(
            limits = LimitConfig(tvLimitMs = 90 * 60_000, restMs = 20 * 60_000),
            pinHash = "a:b",
            pinAttempts = PinAttempts(failures = 6, lastFailureElapsedMs = 7, bootId = 8),
            appCategories = mapOf("org.smarttube.stable" to AppCategory.YOUTUBE),
            reminderMessage = "Bé ơi, nghỉ thôi!",
            lockMessage = "Hẹn con chiều nay",
        )
        val bytes = ByteArrayOutputStream()
        runBlocking { ConfigSerializer.writeTo(config, bytes) }
        assertEquals(config, runBlocking { ConfigSerializer.readFrom(bytes.toByteArray().inputStream()) })
    }

    @Test
    fun `giới hạn bằng 0 trong tệp bị coi là tệp hỏng`() {
        assertThrows(CorruptionException::class.java) {
            runBlocking { ConfigSerializer.readFrom("""{"limits":{"restMs":0}}""".byteInputStream()) }
        }
    }

    private fun roundTrip(state: SessionState): SessionState = runBlocking {
        val bytes = ByteArrayOutputStream().also { SessionSerializer.writeTo(state, it) }.toByteArray()
        SessionSerializer.readFrom(bytes.inputStream())
    }
}
