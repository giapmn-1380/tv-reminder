package com.giapmn.tvreminder.service

import android.view.KeyEvent

/** Thứ đang che kín màn hình. */
enum class Cover { NONE, PROMPT, SETTINGS_PIN }

enum class KeyVerdict { PASS, BLOCK, SHOW_FIRST_PAGE, GO_HOME }

/** Không cho BACK qua: Compose hiểu là rời khỏi nút, làm nút mất focus. */
private val BUTTON_KEYS = setOf(
    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
    KeyEvent.KEYCODE_POWER,
) + (KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9)

/** Màn hình bị che kín thì chỉ cho qua các phím cần để bấm nút và tắt tivi. */
fun judgeKey(keyCode: Int, cover: Cover): KeyVerdict = when {
    cover == Cover.NONE || keyCode in BUTTON_KEYS -> KeyVerdict.PASS
    // Chỉ đi từ trang phụ huynh về lời nhắc, không bao giờ đóng được lời nhắc.
    cover == Cover.PROMPT -> if (keyCode == KeyEvent.KEYCODE_BACK) KeyVerdict.SHOW_FIRST_PAGE else KeyVerdict.BLOCK
    keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME -> KeyVerdict.GO_HOME
    else -> KeyVerdict.BLOCK
}
