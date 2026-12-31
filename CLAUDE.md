# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

TV Reminder là ứng dụng Google TV đếm giờ xem tivi và YouTube, nhắc nghỉ hai lần, lần thứ ba thì khóa tivi tới khi nghỉ đủ hoặc phụ huynh nhập PIN. Dùng trong nhà, cài qua ADB, không lên Google Play. Tivi đích là TCL chạy Android 14.

- `README.md` và `README.en.md`: cách dùng, cách cài, quên PIN, những gì không chặn được. Hai bản cùng nội dung, sửa bản này thì sửa cả bản kia.
- `plans/261230-1817-tv-reminder/plan.md`: quy tắc đếm giờ, các tình huống đặc biệt, tiến độ, kết quả thử trên tivi TCL. Dự án không có thư mục `docs/`; quyết định và phát hiện mới ghi vào đây.

## Lệnh

Cần JDK 17.

```bash
./gradlew testDebugUnitTest                                       # toàn bộ unit test
./gradlew testDebugUnitTest --tests '*SessionEngineRestTest'      # một lớp
./gradlew testDebugUnitTest --tests '*SessionEngineRestTest.Nghi 29 phut*'   # một test
./gradlew lintDebug
./gradlew assembleRelease                                         # bản cài lên tivi thật
./gradlew assembleDebug -PtimeScale=60                            # 1 phút thành 1 giây, chỉ có ở bản debug
```

Luôn cài qua script. Chỉ chạy `adb install` thì thiếu quyền và dịch vụ chưa được bật:

```bash
scripts/setup-tv.sh <serial | IP:cổng | auto> [apk]     # mặc định lấy app-release.apk
scripts/setup-tv.sh <thiết bị> --reset                  # xóa PIN và dữ liệu
scripts/spike-check.sh <thiết bị> --report              # dịch vụ có tự chạy lại sau khi bật máy không, chỉ đọc được bản debug
```

Chạy `spike-check.sh` trước `setup-tv.sh`, vì `setup-tv.sh` bật lại dịch vụ và che mất kết quả. Khi tivi thật và máy ảo (AVD `tv_reminder_gtv34`) cùng nối vào máy, lệnh `adb` nào cũng phải có `-s`.

Xem nhật ký: `adb -s <thiết bị> logcat -d -s TvReminder`. Bản debug nhận thêm lệnh `adb -s <thiết bị> shell am broadcast -a com.giapmn.tvreminder.DEBUG --es cmd status` (hoặc `unlock`).

## Kiến trúc

Lõi là `TvGuardService`, một AccessibilityService: chỉ loại dịch vụ này vẽ đè được lên mọi thứ, chặn được phím và được hệ thống tự chạy lại sau khi bật máy. Mỗi giây, hoặc ngay khi có sự kiện, dữ liệu đi một chiều:

```text
ForegroundTracker (danh sách cửa sổ) ─→ AppClassifier ─┐
ScreenMonitor (bật, tắt, screensaver) ─────────────────┴→ ScreenStatus
  → SessionController.update → SessionEngine.advance → SessionState mới (SessionStore lưu)
  → overlayContentOf(state, screen, cổng PIN) → OverlayContent
  → PromptPresenter.render: vẽ lớp phủ, chặn phím, tắt tiếng, về màn hình chính khi khóa
```

- **`SessionEngine` không giữ trạng thái và không phụ thuộc Android.** Mọi luật đếm giờ nằm ở đây, giao diện suy ra hoàn toàn từ `SessionState`. Muốn đổi hành vi thì đổi luật hoặc `overlayContentOf`, đừng thêm cờ trong dịch vụ hay lớp phủ.
- **Khoảng thời gian vừa trôi qua được tính theo `lastActivity`**, tức việc đang làm ở nhịp trước, không phải nhịp này.
- **`ClockReading` mang cả hai đồng hồ.** `elapsedMs` không chỉnh tay được nhưng chỉ so sánh được khi cùng `bootId`; khác `bootId` thì dùng giờ hệ thống qua `PowerGap`. Nhịp đứt quá 30 giây lúc màn hình bật nghĩa là dịch vụ đã chết, khoảng đó không tính là xem cũng không tính là nghỉ.
- **Mọi lần làm mới đi qua một vòng lặp duy nhất** (`refreshRequests`), để kết quả đọc cũ không đè lên kết quả mới. Đọc `root` của cửa sổ phải ở `Dispatchers.IO` vì ứng dụng khác treo sẽ làm đứng theo; còn lại chạy ở luồng chính.
- **Chưa có PIN (`GuardConfig.isActive == false`) thì dịch vụ không đếm và không vẽ gì.**
- `MainActivity` và dịch vụ chung tiến trình, nói chuyện qua `GuardLink`. Cài đặt thì đi qua `ConfigStore`, dịch vụ tự nhận thay đổi. Đổi giới hạn là mở phiên mới.
- `SettingsGate` quyết định lúc nào hỏi PIN khi mở Cài đặt, trình gỡ ứng dụng, Safety Guard. `UninstallGuard` (quản trị thiết bị) làm hệ thống từ chối gỡ, kể cả `adb uninstall`; chỉ gỡ được từ trong ứng dụng.
- `DebugCommands` có hai bản ở `src/debug` và `src/release`, sửa chữ ký hàm thì sửa cả hai.

### Dữ liệu lưu trên tivi

`GuardConfig` và `SessionState` lưu thành JSON bằng DataStore. Tệp không đọc được bị thay bằng giá trị mặc định, với `GuardConfig` nghĩa là **mất PIN và ai cũng đặt được PIN mới**. Vì vậy trường mới phải có giá trị mặc định, và không đổi kiểu của trường, tên giá trị enum hay `@SerialName` đã phát hành.

### Kiểm thử

Chỉ có unit test chạy trên JVM, không Robolectric, không test trên thiết bị. Phần cần kiểm được tách khỏi lớp Android: `FrontAppResolver` khỏi `ForegroundTracker`, `MuteKeeper` khỏi `PlaybackController`, `judgeKey` khỏi `PromptPresenter`, `AccessibilityList` khỏi `ServiceSwitch`. Luật có yếu tố thời gian thì viết bằng `SessionSimulator` (`watch`, `screenOff`, `unplug`, `skip`).

## Ràng buộc của nền tảng

Rút ra khi thử trên tivi TCL và máy ảo, đừng đổi nếu chưa thử lại trên tivi thật:

- Giữ `targetSdk` ở 34. Từ SDK 35, ứng dụng chạy nền không chiếm được audio focus nên không dừng được video.
- Không lấy ứng dụng phía trước từ `TYPE_WINDOW_STATE_CHANGED`: sự kiện đến trễ và sai thứ tự. Nó chỉ được dùng để biết cửa sổ nào của ứng dụng nào, khi `root` trả về `null`.
- Phím âm lượng và phím trợ lý không qua `onKeyEvent`, nên khi lớp phủ còn hiện phải tắt tiếng lại mỗi giây (`keepSilent`).
- `adb shell input` cũng không qua `onKeyEvent`. Muốn thử chặn phím phải dùng điều khiển thật hoặc `uinput`.
- TCL chặn mọi lần khởi động ngầm. `setup-tv.sh` phải cấp `AUTO_START` **trước** khi bật dịch vụ, rồi ghi ngay xuống ổ bằng `cmd appops write-settings`, nếu không rút điện là mất quyền.
- Ghi lại đúng giá trị cũ vào `enabled_accessibility_services` thì hệ thống không kết nối lại dịch vụ: phải gỡ ra rồi thêm vào, và giữ nguyên các dịch vụ trợ năng khác trong danh sách.
- Không cho phím BACK tới Compose trong lớp phủ, nút sẽ mất focus. Con trỏ của `PinPad` cố ý đứng ở phím xóa, để trẻ bấm OK liên tục không thành PIN sai.

## Quy ước

- Chú thích trong mã, tên test, commit và tài liệu đều viết tiếng Việt có dấu.
- Chuỗi giao diện có hai bản: `values/` là tiếng Anh (mặc định), `values-vi/` là tiếng Việt. Thông báo của `setup-tv.sh` cũng vậy, viết qua hàm `t`. Số kèm đơn vị thì dùng `plurals`.
- Commit theo dạng `feat:`, `fix:`, `docs:`.
- Tệp Kotlin đặt tên PascalCase theo lớp chính, không dùng kebab-case.
