# TV Reminder: nhắc và khóa khi xem tivi quá giờ (Google TV, TCL)

## Context

Trẻ xem tivi và YouTube quá lâu mà không có ai nhắc. Ứng dụng chạy nền trên tivi TCL (Google TV), đếm giờ xem, hiện màn hình nhắc che toàn bộ tivi, đến lần thứ 3 thì khóa hẳn.

Google TV có sẵn hồ sơ trẻ em với [giới hạn giờ xem theo ngày và 3 lần cảnh báo](https://support.google.com/googletv/answer/10070481), nhưng có thể không hỗ trợ ở một số khu vực hoặc thiết bị. Tài liệu đó cũng không nói tới giới hạn riêng cho YouTube hay đếm theo phiên, là hai thứ ứng dụng này cần.

**Đã chốt**
- Dùng trong nhà, cài APK và cấp quyền qua ADB, không lên Google Play.
- Mở khóa bằng PIN hoặc chờ nghỉ đủ giờ.
- Đếm theo phiên, chỉ về 0 khi đã nghỉ đủ.
- Người lớn nhập PIN để tạm tắt.

## Quy tắc

| Cài đặt | Mặc định |
|---|---|
| Giới hạn tivi (mọi ứng dụng, gồm cả YouTube) | 60 phút → nhắc ở phút 60, 65, khóa ở phút 70 |
| Giới hạn YouTube | 30 phút → nhắc ở phút 30, 35, khóa ở phút 40 |
| Thời gian nghỉ để về 0 | 30 phút liên tục |
| Nút "Bỏ qua" ở lần 1 và 2 | Bấm được sau 10 giây, tránh bấm theo phản xạ |

- Mức nhắc tính thẳng từ số phút đã xem: `0` nếu chưa tới giới hạn, còn lại là `min(3, 1 + (đã xem − giới hạn) / 5 phút)`. Hai bộ đếm độc lập; nếu cùng đến hạn thì chỉ hiện một màn hình, theo mức cao hơn.
- Khóa do YouTube cũng khóa **cả tivi**, không chỉ YouTube.
- **Tính là xem:** màn hình bật và có ứng dụng ở phía trước, kể cả HDMI, truyền hình và màn hình chính.
- **Tính là nghỉ:** tivi tắt, đang chạy screensaver, hoặc đang hiện màn hình nhắc/khóa.
- **Không tính gì:** ứng dụng được đánh dấu "Không tính giờ" (nghe nhạc chẳng hạn) và chính ứng dụng này.

### Use case bổ sung
1. Báo nhỏ ở góc màn hình khi còn 5 phút, để trẻ không bị ngắt đột ngột.
2. Nút "Phụ huynh" trên màn hình nhắc/khóa → nhập PIN → mở khóa và đếm lại từ 0, thêm 15 phút, hoặc tạm tắt 1 giờ / 2 giờ / đến khi tắt tivi. Hết tạm tắt thì đếm lại từ 0.
3. Phân loại ứng dụng: Thường / YouTube / Không tính giờ. Nhóm YouTube gồm sẵn YouTube và YouTube Kids, thêm được SmartTube.
4. Sửa được lời nhắc; có hình minh họa cho trẻ chưa biết đọc.
5. Màn hình kiểm tra: PIN, quyền và dịch vụ đã sẵn sàng chưa.

### Edge case

| Tình huống | Xử lý |
|---|---|
| Video vẫn phát tiếng dưới lớp phủ | Chiếm audio focus, gửi lệnh pause, rồi mute. Khi khóa thì về thêm màn hình chính để thoát HDMI/truyền hình |
| Tắt bật tivi, rút điện để thoát khóa | Lưu trạng thái mỗi 30 giây và khi đổi mức; bật lại thì khóa tiếp phần còn thiếu |
| Chỉnh đồng hồ tivi | Cùng lần khởi động: dùng `elapsedRealtime`. Khác lần khởi động: dùng giờ hệ thống; giờ bị lùi thì chưa tính là nghỉ |
| Dịch vụ bị hệ thống tắt giữa chừng | Khoảng trống không tính là xem, cũng không tính là nghỉ |
| Đổi qua lại giữa các ứng dụng | Bộ đếm tivi chạy tiếp, bộ đếm YouTube tạm dừng và giữ nguyên |
| Bấm HOME, đổi nguồn vào, gọi Assistant lúc bị khóa | Lớp phủ nằm trên cùng, chặn phím trừ điều hướng, số và nguồn; có tiếng phát lại thì pause tiếp |
| Trẻ mò PIN | Sai 5 lần thì chờ 1, 5, rồi 15 phút; lưu lại qua khởi động |
| Trẻ vào Cài đặt để tắt hoặc gỡ ứng dụng | Hỏi PIN khi mở Cài đặt và trình gỡ cài đặt (tắt được) |
| Tạm tắt rồi khởi động lại tivi | Hủy tạm tắt, giới hạn chạy lại |
| Quên PIN hoặc lỗi kẹt màn hình | `setup-tv.sh --reset` qua ADB; khóa luôn tự hết sau 30 phút nghỉ |

**Không chặn được:** safe mode, khôi phục cài đặt gốc, xem trên thiết bị khác. Tắt hình chỉ nghe tiếng có thể vẫn bị tính là xem.

## Kiến trúc

Kotlin, một module `app`, Compose for TV. Dùng AGP 8.12.1, Gradle 8.14.3, Kotlin 2.2.10 (đã có trong cache máy), `minSdk 28`, `compileSdk 36`.

Một **AccessibilityService** làm phần lõi: biết ứng dụng nào ở phía trước, vẽ `TYPE_ACCESSIBILITY_OVERLAY` (không cần quyền "hiển thị trên ứng dụng khác"), chặn phím, và được hệ thống tự kết nối lại sau khi bật máy. Chỉ đọc tên package, không đọc nội dung màn hình.

```
Sự kiện (đổi app, tắt/bật màn hình, nhịp 1 giây)
   → SessionEngine (Kotlin thuần: state + event → state mới + effect)
      → OverlayController / PlaybackController / SessionStore
```

`app/src/main/java/com/giapmn/tvreminder/`
- `domain/`: `LimitConfig`, `SessionState`, `SessionEngine`, `PinGuard`. Không phụ thuộc Android để test bằng đồng hồ giả.
- `data/`: `ConfigStore`, `SessionStore` (DataStore; PIN lưu dạng băm PBKDF2 kèm salt).
- `service/`: `TvGuardService`, `ForegroundTracker`, `OverlayController`, `PlaybackController`, `BootReceiver` (bật lại dịch vụ nếu bị tắt, nhờ `WRITE_SECURE_SETTINGS`).
- `ui/`: `overlay/` (nhắc, khóa, menu phụ huynh), `settings/`, `PinPad` dùng chung.

`scripts/setup-tv.sh`: cài APK, `pm grant ... WRITE_SECURE_SETTINGS`, **nối thêm** dịch vụ vào `enabled_accessibility_services` (không ghi đè dịch vụ khác), cho phép tự khởi động, kiểm tra lại từng bước; có `--reset`.

## Các bước

**0. Thử trên tivi thật trước.** Khung dự án và một APK tối giản để trả lời các câu hỏi chưa chắc:
- Lớp phủ có che được YouTube, HDMI, bảng chọn nguồn vào không? Compose trong lớp phủ có nhận D-pad không?
- Có nhận đúng package khi mở YouTube và HDMI không?
- Audio focus, pause, mute có tác dụng với YouTube, HDMI, loa ngoài không?
- Sau khi khởi động lại và sau một đêm tắt chờ, dịch vụ còn chạy không? Safety Guard của TCL có chặn không? Lệnh `appops set <pkg> APP_AUTO_START allow` mới chỉ thấy ở [một nguồn](https://www.fully-kiosk.com/docs/en/faq/tv); nếu không được thì [mở tay trong Safety Guard](https://dispatchlauncher.canny.io/issues/p/auto-start-not-persisting).

Nếu lớp phủ không che được hoặc dịch vụ không sống sót, dừng lại và báo bạn trước khi làm tiếp phần dịch vụ. Bước 1 không phụ thuộc kết quả này nên làm song song được.

**1. `SessionEngine` và `PinGuard`**, viết test trước cho toàn bộ quy tắc và các edge case về thời gian.

**2. Dịch vụ, lớp phủ, dừng video**: chạy trọn luồng nhắc 1 → nhắc 2 → khóa → tự mở.

**3. PIN, menu phụ huynh, cài đặt, phân loại ứng dụng, màn hình kiểm tra.**

**4. Chống lách và script cài đặt**: hỏi PIN khi vào Cài đặt, `BootReceiver`, `setup-tv.sh`.

**5. Chạy thử trên tivi, review code, viết README** (cách cài, quên PIN, giới hạn đã biết).

Chưa làm ở bản này: điều khiển từ điện thoại, hồ sơ từng bé, giờ đi ngủ, giới hạn theo ngày, thống kê, đọc lời nhắc bằng giọng nói.

## Kiểm thử

- **Unit test** (`./gradlew testDebugUnitTest`): mốc 30/35/40 và 60/65/70, hai bộ đếm cùng đến hạn, nghỉ 29 so với 30 phút, đổi ứng dụng, khởi động lại khi đang khóa, đồng hồ bị lùi, khoảng trống do dịch vụ chết, tạm tắt, khóa PIN khi sai nhiều lần.
- **Máy ảo Google TV** (phải tải thêm system image, máy chưa có): bản debug có `-PtimeScale=60` để 1 phút thành 1 giây, chạy trọn luồng bằng `adb shell input keyevent`.
- **Tivi TCL thật**, với thời gian thật:
  1. YouTube 30 → 35 → 40 phút: đúng mốc, hết tiếng, lần 3 không bỏ qua được.
  2. Lúc đang khóa: bấm HOME, BACK, đổi nguồn, gọi Assistant, rút điện → vẫn khóa.
  3. Chờ đủ 30 phút → tự mở, đếm từ 0. Nhập PIN → mở ngay.
  4. HDMI và Netflix 60 phút → bị nhắc.
  5. Tạm tắt "đến khi tắt tivi" → hôm sau giới hạn chạy lại.

## Cần bạn chuẩn bị

- Model tivi và phiên bản Android (Cài đặt → Hệ thống → Giới thiệu).
- Bật Tùy chọn nhà phát triển và gỡ lỗi USB/không dây, tivi cùng mạng với máy Mac. Bước 0 và 5 cần tivi thật; bước 1 đến 4 làm được phần lớn trên máy ảo.

## Tiến độ (30/12/2026)

- [x] **Bước 0**: đạt trên tivi TCL thật (che màn hình, tắt tiếng, chặn phím, tự chạy lại sau khi rút điện). Để qua đêm cũng đạt. Còn thử thêm: HDMI.
- [x] **Bước 1**: `SessionEngine`, `PinGuard`, 43 unit test, đã review và sửa.
- [x] **Bước 2**: dịch vụ, lớp phủ, dừng video, lưu trạng thái. 74 unit test, đã review và sửa, đã chạy trọn luồng trên máy ảo. Chưa chạy trên tivi thật vì chưa có PIN.
- [x] **Bước 3**: PIN, menu phụ huynh, cài đặt, nhóm ứng dụng, lời nhắc riêng, hình minh họa, dòng kiểm tra dịch vụ. 91 unit test, đã review và sửa, đã chạy trên máy ảo. Chưa chạy trên tivi thật.
- [x] **Bước 4**: hỏi PIN khi mở Cài đặt, trình gỡ ứng dụng và Safety Guard; chặn gỡ bằng quản trị thiết bị; tự bật lại dịch vụ. Đã review và sửa, đã chạy trên máy ảo. Chưa chạy trên tivi thật.
- [ ] **Bước 5**: đã có README, trang xác nhận khi gỡ, nút "Quên PIN?", ảnh toàn bộ giao diện (`visuals/xem-truoc-giao-dien.html`). 113 unit test. Chạy thời gian thật trên máy ảo: nhắc và khóa đúng phút 30/35/40 của YouTube, tự mở và đếm lại từ 0 sau đúng 30 phút nghỉ. Máy ảo không phát được video YouTube nên phần dừng video và tắt tiếng phải xem trên tivi. **31/12: đã cài bản release 0.1.0 lên tivi TCL**, trang chính đủ bốn dấu ✓, thử qua chưa thấy lỗi. Đang dùng hằng ngày để theo dõi.

- [x] **Tiếng Anh** (31/12, khi công khai repo): giao diện, `setup-tv.sh` và `README.en.md`. Ứng dụng theo ngôn ngữ của tivi: tiếng Việt thì hiện tiếng Việt, còn lại hiện tiếng Anh. Đã xem các trang tiếng Anh trên máy ảo, trừ trang "Forgot PIN?" lúc bật gỡ lỗi thành công. Chưa cài bản này lên tivi thật. Không đặt `tools:locale` trong `strings.xml`: có nó thì lint không báo chuỗi thiếu bản dịch.

### Thay đổi so với kế hoạch, rút ra từ bản thử
- `targetSdk` là 34: từ SDK 35, ứng dụng chạy nền không chiếm được audio focus.
- Nhận diện ứng dụng bằng danh sách cửa sổ (`ForegroundTracker`). Sự kiện `TYPE_WINDOW_STATE_CHANGED` đến sai thứ tự.
- Phím âm lượng không qua bộ lọc phím và làm mất mute, nên phải tắt tiếng lại mỗi giây khi lớp phủ còn hiện.
- `adb shell input` cũng không qua bộ lọc phím. Muốn thử chặn phím phải dùng điều khiển thật hoặc `uinput`.
- `ClockReading.isAutoTime`: dịch vụ phải truyền vào giá trị `Settings.Global.AUTO_TIME`. Khi tắt giờ tự động, thời gian mất điện không được tính là nghỉ.

### Kết quả trên tivi TCL (Smart TV Pro, G08, Android 14, bản UTT2.250416.001)
- TCL chặn mọi lần khởi động ngầm, kể cả dịch vụ trợ năng (`TclAppBoot: forbid bind service`). Phải có `appops set <pkg> AUTO_START allow` **trước** khi bật dịch vụ. Tên `APP_AUTO_START` tìm được trên mạng không có trên máy này.
- Trang Cài đặt → "Gỡ lỗi qua Wi-Fi" trả về `root = null`, không đọc được tên ứng dụng; màn hình chính thì đọc được. Chưa rõ lý do. Trang Cài đặt chính thì đọc được. Hiện `ForegroundTracker` giữ tên ứng dụng trước đó, nên bước 2 và 4 (hỏi PIN khi vào Cài đặt) cần cách nhận diện dự phòng.
- Thử với YouTube (nhật ký gốc không đưa lên repo):
  - Đạt: đọc đúng `com.google.android.youtube.tv`; lớp phủ che kín; hết tiếng trong lúc che; về được màn hình chính khi lớp phủ còn hiện; gỡ lớp phủ thì có tiếng lại.
  - Chặn được HOME, đổi nguồn vào (`TV_INPUT`) và một phím tắt (`BUTTON_3`). Tăng âm lượng thì bị tắt tiếng lại.
  - Phím trợ lý không qua bộ lọc phím: trợ lý vẫn mở và bật micro khoảng 5 giây, nhưng nằm dưới lớp phủ.
  - Tắt rồi bật màn hình 18 giây: dịch vụ vẫn chạy. Lúc màn hình tắt, tivi tự tắt tiếng rồi tự mở lại, nên bước 2 không được coi đó là do ứng dụng tắt.
  - Màn hình nhắc vẽ lại đúng khi bấm nút (lần thử 20:38; lần đầu trả lời "không" nhưng nhật ký vẫn ghi đủ).
- **Rút điện lần 1 (20:35): không đạt.** Bật lại thì TCL chặn cả dịch vụ lẫn `BootReceiver` vì `AUTO_START` về lại `ignore`. Lý do: đổi quyền chỉ nằm trong bộ nhớ, 30 phút sau mới ghi xuống ổ (`AppOpsCheckingServiceImpl.WRITE_DELAY`), mà tivi bị rút điện sau khoảng 10 phút. Đã sửa `setup-tv.sh`: gọi `cmd appops write-settings` ngay sau khi cấp. Đã kiểm bằng `read-settings`: đọc từ ổ ra `allow`. **Rút điện lần 2 (20:46): đạt**, dịch vụ tự kết nối ở giây thứ 32, `BootReceiver` nhận được `BOOT_COMPLETED`.
- `BootReceiver` không phải đường dự phòng trên TCL: mất `AUTO_START` thì nó cũng bị chặn.
- Trong Safety Guard, bật lại công tắc "Auto manager" sẽ đặt lại quyền của mọi ứng dụng, phải chạy lại `setup-tv.sh`. Ghi vào README ở bước 5.
- **Để qua đêm (30/12 20:59 → 31/12 08:29): đạt.** Dịch vụ chạy liên tục 11 giờ 29 phút lúc tivi tắt chờ, không lần nào bị tắt, các nhịp ghi cách nhau nhiều nhất 61 giây. Bật tivi lên là nhận ra ngay ứng dụng đang mở.
- Chưa thử: HDMI/truyền hình, hồ sơ trẻ em.

### Ghi chú cho các bước sau
- Bước 4 dùng lại `PinEntry` cho màn hình hỏi PIN khi vào Cài đặt. Con trỏ của `PinPad` cố ý đứng ở phím xóa: trẻ bấm OK liên tục không tạo ra PIN sai làm phụ huynh bị bắt chờ.
- Ô nhập của Compose giữ phím lên/xuống, phải tự chuyển con trỏ (`MessagesPage.leaveWithArrows`).
- Bước 5: trang chính của ứng dụng trên tivi TCL phải hiện đủ 3 dòng ✓. Tên quyền `android:auto_start` mới đọc được qua `adb shell appops get`, chưa đọc từ trong ứng dụng.
- Bước 5: dùng bản release trên tivi thật (bản debug có lệnh `unlock` qua ADB). `spike-check.sh` cần `run-as` nên chỉ đọc được bản debug.
- Cần thử trên tivi thật ở bước 5: mốc YouTube 30/35/40, tiếng có trở lại sau khi rút điện lúc đang khóa, HDMI, loa ngoài.

### Rút ra ở bước 4 và 5
- Hộp thoại gỡ của Google TV đặt sẵn con trỏ ở OK, chỉ hỏi PIN thì có thể không kịp. Vì vậy ứng dụng là quản trị thiết bị: hệ thống từ chối gỡ, kể cả `adb uninstall`. `pm clear` vẫn chạy được trên máy ảo, chưa thử trên TCL.
- Hộp thoại "Cho phép gỡ lỗi trên mạng này?" thuộc `com.android.systemui` nên không bị cổng PIN che. Đúng trên máy ảo, chưa thử trên TCL.
- `adb_wifi_enabled` chỉ bật được khi tivi đang nối Wi-Fi. Máy ảo có mạng dây nên tự bỏ Wi-Fi, muốn thử phải đặt `settings put global wifi_always_requested 1`.
- Máy ảo Google TV không hỗ trợ cửa sổ thu nhỏ, nên phần này mới có unit test. Tivi TCL cũng không khai báo tính năng `picture_in_picture`, nên khó gặp trong thực tế.

### Giới hạn đã biết
- Đổi giới hạn lúc dịch vụ đang tắt: khi chạy lại, số phút đã xem được giữ nguyên và so với giới hạn mới.
- Ổ của tivi lỗi, không ghi được: số lần nhập sai PIN không được lưu. Chỉ có dòng báo lỗi trong logcat.
- Dịch vụ chạy lại đúng lúc screensaver đang bật: khoảng đó bị tính là xem cho tới khi screensaver tắt.
- Trợ lý giọng nói vẫn nghe được lệnh khi tivi đang khóa, dù không hiện ra và không có tiếng.
- Dịch vụ chết trong lúc trẻ đang xem, rồi tivi bị khởi động lại: cả khoảng đó bị tính là nghỉ, vì không có cách nào phân biệt với tivi tắt.
- Đồng hồ đồng bộ trễ sau khi mất điện lâu: có thể mất tối đa 10 phút đã xem kể từ lúc bật máy.
