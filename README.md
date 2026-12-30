# TV Reminder

Ứng dụng cho Google TV: đếm giờ xem tivi và YouTube, nhắc nghỉ hai lần, lần thứ ba thì khóa tivi tới khi nghỉ đủ hoặc phụ huynh nhập PIN. Làm để dùng trong nhà, cài qua ADB, không lên Google Play. Đã nhắm tới TCL Smart TV Pro, Android 14.

## Cách hoạt động

| | Nhắc lần 1 | Nhắc lần 2 | Khóa |
|---|---|---|---|
| YouTube | phút 30 | phút 35 | phút 40 |
| Cả tivi, gồm YouTube | phút 60 | phút 65 | phút 70 |

- Còn 5 phút thì báo nhỏ ở góc màn hình.
- Hai lần nhắc đầu bỏ qua được sau 10 giây. Khóa thì không bỏ qua được, và khóa cả tivi chứ không riêng YouTube.
- Nghỉ đủ 30 phút liền thì đếm lại từ 0. Tắt tivi, screensaver, màn hình nhắc và màn hình khóa đều tính là nghỉ.
- Tắt bật tivi hay rút điện không làm mất số phút đã xem, cũng không mở được khóa.

Các mốc trên chỉnh được trong ứng dụng, trừ báo trước 5 phút và chờ 10 giây.

## Cài lên tivi

Cần máy Mac có JDK 17, Android SDK (`adb`), và tivi cùng mạng.

1. Trên tivi, bật Tùy chọn nhà phát triển rồi bật gỡ lỗi qua Wi-Fi. Lần đầu phải ghép nối: chọn "Ghép nối thiết bị bằng mã", rồi chạy `adb pair <IP:cổng ghép nối>` và nhập mã.
2. Dựng và cài:

   ```bash
   ./gradlew assembleRelease
   scripts/setup-tv.sh auto
   ```

   `auto` tự tìm tivi trong mạng. Nếu có nhiều thiết bị cùng bật gỡ lỗi thì ghi `IP:cổng` thay cho `auto`.
3. Trên tivi, mở TV Reminder và đặt PIN. **Chưa có PIN thì ứng dụng chưa đếm giờ.**
4. Nhập PIN để vào trang chính. Trên tivi TCL phải thấy đủ bốn dấu ✓, tivi hãng khác thì ba.

Cập nhật bản mới thì chạy lại bước 2, PIN và cài đặt vẫn giữ nguyên.

## Dùng hằng ngày

- **Khi màn hình nhắc hoặc khóa hiện ra:** chọn "Phụ huynh", nhập PIN, rồi chọn đếm lại từ đầu, cho thêm 15 phút, hoặc tạm tắt 1 giờ, 2 giờ, đến khi tắt tivi.
- **Trước khi người lớn xem phim dài:** mở TV Reminder → "Tạm tắt hoặc đếm lại".
- **Ứng dụng nghe nhạc:** mở "Ứng dụng tính giờ", chuyển sang "Không tính giờ". Ứng dụng xem YouTube khác như SmartTube thì chuyển sang "YouTube".
- **Cài đặt của tivi** cũng hỏi PIN, để trẻ không vào tắt dịch vụ. Không cần thì tắt ở trang chính.

Nhập sai PIN 5 lần thì phải chờ 1 phút, 5 lần tiếp theo chờ 5 phút, sau đó là 15 phút.

## Quên PIN

1. Trên tivi, mở TV Reminder, bấm "Quên PIN?". Nút này chỉ bật lại gỡ lỗi qua Wi-Fi, vì Android có thể tự tắt nó sau khi khởi động lại. Tivi phải đang nối Wi-Fi, và nếu tivi hỏi thì chọn "Luôn cho phép".
2. Trên máy tính đã dùng để cài, chạy:

   ```bash
   scripts/setup-tv.sh auto --reset
   ```

   Lệnh này xóa PIN và toàn bộ cài đặt.
3. Mở lại TV Reminder để đặt PIN mới.

Tivi đang khóa thì chờ nghỉ đủ giờ cho nó tự mở, rồi làm bước 1. Trẻ bấm "Quên PIN?" cũng không sao: chỉ máy tính đã ghép nối mới chạy được bước 2. `setup-tv.sh` cũng bỏ hạn 7 ngày của máy tính đã ghép nối, để lâu ngày không dùng vẫn kết nối được.

Nếu không còn máy tính đó thì chỉ còn cách khởi động tivi ở chế độ an toàn để vào Cài đặt, hoặc khôi phục cài đặt gốc.

## Gỡ ứng dụng

Mở TV Reminder, nhập PIN, chọn "Gỡ ứng dụng này" → "Tiếp tục gỡ", rồi chọn OK ở hộp thoại của hệ thống. Gỡ từ màn hình chính, từ Play Store hoặc bằng `adb uninstall` đều bị hệ thống từ chối, vì ứng dụng được đặt làm quản trị thiết bị (chỉ để chặn gỡ, không kèm quyền nào khác). Quên PIN thì làm theo mục trên trước.

Tới hộp thoại của hệ thống mà lại hủy thì lớp chặn gỡ đã mất, trang chính sẽ hiện ✗. Chạy lại `scripts/setup-tv.sh auto` để bật lại.

## Khi có trục trặc

| Hiện tượng | Cách xử lý |
|---|---|
| Trang chính báo "Dịch vụ đếm giờ" ✗ | Bấm "Bật dịch vụ đếm giờ". Vẫn ✗ thì chạy lại `scripts/setup-tv.sh auto` |
| Rút điện xong không đếm giờ nữa | Tivi TCL đã thu hồi quyền tự khởi động, thường do bật "Auto manager" trong Safety Guard. Tắt mục đó rồi chạy lại `scripts/setup-tv.sh auto` |
| `auto` không tìm thấy tivi | Tivi phải đang bật và cùng mạng. Cổng gỡ lỗi đổi sau mỗi lần bật máy, xem trong Cài đặt rồi chạy `scripts/setup-tv.sh <IP:cổng>` |
| Cần xem ứng dụng đã làm gì | `adb -s <thiết bị> logcat -d -s TvReminder` |

## Những gì không chặn được

- Khởi động tivi ở chế độ an toàn, khôi phục cài đặt gốc, hoặc xem trên thiết bị khác.
- Trợ lý giọng nói vẫn nghe được lệnh khi tivi đang khóa, dù không hiện ra và không có tiếng.
- Tắt hình để nghe tiếng có thể vẫn bị tính là đang xem.
- Nếu dịch vụ chết đúng lúc trẻ đang xem rồi tivi bị khởi động lại, khoảng đó được tính là nghỉ.
- Đổi giới hạn trong lúc dịch vụ đang tắt thì số phút đã xem được giữ nguyên, không đếm lại từ đầu.

## Cho người sửa mã

```bash
./gradlew testDebugUnitTest                 # luật đếm giờ, PIN, cổng Cài đặt, lưu trữ
./gradlew assembleDebug -PtimeScale=60      # 1 phút thành 1 giây, để thử trên máy ảo
scripts/setup-tv.sh <máy ảo> app/build/outputs/apk/debug/app-debug.apk
```

- `domain/`: toàn bộ luật, Kotlin thuần, không phụ thuộc Android. Bắt đầu đọc từ `SessionEngine`.
- `service/`: `TvGuardService` là dịch vụ trợ năng, mỗi giây đọc ứng dụng đang mở, đưa cho `SessionEngine` rồi vẽ kết quả qua `PromptPresenter`.
- `data/`: lưu phiên xem và cài đặt bằng DataStore.
- `ui/`: màn hình nhắc, khóa và cài đặt, viết bằng Compose for TV.

Giữ `targetSdk` ở 34: từ SDK 35, ứng dụng chạy nền không chiếm được audio focus nên không dừng được video.

Kế hoạch và những gì rút ra khi thử trên tivi TCL nằm trong `plans/261230-1817-tv-reminder/plan.md`.
