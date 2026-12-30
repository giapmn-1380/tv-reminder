package com.giapmn.tvreminder.service

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyFilterTest {
    private val buttonKeys = listOf(
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_POWER,
    )
    private val otherKeys = listOf(
        KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_TV_INPUT, KeyEvent.KEYCODE_SETTINGS,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_BUTTON_3, KeyEvent.KEYCODE_VOLUME_UP,
    )

    @Test
    fun `không che màn hình thì mọi phím đều qua`() {
        for (key in buttonKeys + otherKeys) assertEquals(KeyVerdict.PASS, judgeKey(key, Cover.NONE))
    }

    @Test
    fun `đang che thì vẫn bấm được nút và nhập được số`() {
        for (key in buttonKeys) {
            assertEquals(KeyVerdict.PASS, judgeKey(key, Cover.PROMPT))
            assertEquals(KeyVerdict.PASS, judgeKey(key, Cover.SETTINGS_PIN))
        }
    }

    @Test
    fun `đang nhắc hoặc khóa thì không phím nào thoát ra được, BACK chỉ về trang đầu`() {
        for (key in otherKeys - KeyEvent.KEYCODE_BACK) assertEquals(KeyVerdict.BLOCK, judgeKey(key, Cover.PROMPT))
        assertEquals(KeyVerdict.SHOW_FIRST_PAGE, judgeKey(KeyEvent.KEYCODE_BACK, Cover.PROMPT))
    }

    @Test
    fun `đang hỏi PIN trước Cài đặt thì BACK và HOME đưa về màn hình chính`() {
        assertEquals(KeyVerdict.GO_HOME, judgeKey(KeyEvent.KEYCODE_BACK, Cover.SETTINGS_PIN))
        assertEquals(KeyVerdict.GO_HOME, judgeKey(KeyEvent.KEYCODE_HOME, Cover.SETTINGS_PIN))
        assertEquals(KeyVerdict.BLOCK, judgeKey(KeyEvent.KEYCODE_SETTINGS, Cover.SETTINGS_PIN))
    }
}
