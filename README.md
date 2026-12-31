# TV Reminder

**Tiếng Việt** | [English](README.en.md)

Ứng dụng cho Google TV giúp trẻ xem tivi có chừng mực: đếm giờ xem tivi và YouTube, nhắc nghỉ hai lần, lần thứ ba thì khóa tivi tới khi nghỉ đủ hoặc phụ huynh nhập PIN.

| Nhắc nghỉ | Khóa tivi | Trang phụ huynh |
|---|---|---|
| ![Màn hình nhắc nghỉ lần 1](plans/261230-1817-tv-reminder/visuals/man-hinh/03-nhac-1-bo-qua-duoc.png) | ![Màn hình khóa có đồng hồ đếm ngược](plans/261230-1817-tv-reminder/visuals/man-hinh/05-khoa-youtube.png) | ![Trang chính với các mục cài đặt](plans/261230-1817-tv-reminder/visuals/man-hinh/23-trang-chinh.png) |

[Xem ảnh các màn hình còn lại](plans/261230-1817-tv-reminder/visuals/man-hinh/)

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

## Đọc trước khi cài

- **Đã thử trên:** tivi TCL Smart TV Pro và máy ảo Google TV, đều chạy Android 14. Tivi hãng khác chưa thử. Trên tivi thật chưa thử HDMI và loa ngoài.
- **Ứng dụng có quyền rất mạnh trên tivi:** che màn hình, chặn phím và chặn gỡ chính nó. Xem [Quyền và riêng tư](#quyền-và-riêng-tư).
- **Giữ lại máy tính dùng để cài.** Quên PIN thì phải dùng đúng máy đó để mở. Mất cả PIN lẫn máy thì có thể phải khôi phục cài đặt gốc.
- **Không chặn được mọi cách lách.** Xem [Những gì không chặn được](#những-gì-không-chặn-được).

## Cài lên tivi

Chưa có APK tải sẵn, bạn tự dựng từ mã nguồn.

### 1. Chuẩn bị máy tính

- macOS. Linux có thể dùng được nhưng chưa thử, và phải ghi `IP:cổng` của tivi vì chế độ `auto` chỉ có trên macOS.
- JDK 17.
- Android SDK có nền tảng API 36 và `adb`. Cách dễ nhất là cài [Android Studio](https://developer.android.com/studio) rồi mở dự án này một lần, nó sẽ hỏi để tải phần còn thiếu.

Không mở bằng Android Studio thì phải cho Gradle biết SDK nằm ở đâu, ví dụ trên macOS:

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

### 2. Bật gỡ lỗi trên tivi

Tivi và máy tính phải cùng mạng Wi-Fi. Tên mục có thể khác đôi chút tùy hãng.

1. Vào Cài đặt → Hệ thống → Giới thiệu, bấm OK 7 lần vào dòng số bản dựng của Android TV để bật Tùy chọn nhà phát triển.
2. Quay lại Hệ thống → Tùy chọn nhà phát triển, bật Gỡ lỗi qua Wi-Fi.
3. Trong mục đó, chọn "Ghép nối thiết bị bằng mã". Tivi hiện một mã và một `IP:cổng`.
4. Trên máy tính, chạy lệnh sau rồi nhập mã:

   ```bash
   adb pair <IP:cổng ghép nối>
   ```

Cổng ghép nối khác với cổng kết nối hiện ở trang Gỡ lỗi qua Wi-Fi. Mỗi máy tính chỉ cần ghép nối một lần.

### 3. Dựng và cài

```bash
./gradlew assembleRelease
scripts/setup-tv.sh auto
```

`auto` tự tìm tivi trong mạng. Không tìm thấy, hoặc có nhiều thiết bị cùng bật gỡ lỗi, thì ghi cổng kết nối:

```bash
scripts/setup-tv.sh <IP:cổng>
```

Luôn cài bằng script này. Chỉ chạy `adb install` thì thiếu quyền và dịch vụ chưa được bật. Thông báo của script theo ngôn ngữ của máy tính, thêm `LANG=vi` trước lệnh để ép in tiếng Việt.

### 4. Đặt PIN

1. Trên tivi, mở TV Reminder và đặt PIN 4 số. **Chưa có PIN thì ứng dụng chưa đếm giờ.**
2. Nhập PIN để vào trang chính. Trên tivi TCL phải thấy đủ bốn dấu ✓, tivi hãng khác thì ba.

Nên thử ngay một vòng: vào "Giới hạn thời gian", hạ giới hạn YouTube xuống 5 phút và khoảng cách nhắc xuống 1 phút, mở YouTube chờ tới lúc khóa, rồi chỉnh lại như cũ.

### Ngôn ngữ

Tivi để tiếng Việt thì ứng dụng hiện tiếng Việt, còn lại đều hiện tiếng Anh. Từ Android 13, đặt được ngôn ngữ riêng cho ứng dụng này:

```bash
adb -s <IP:cổng> shell cmd locale set-app-locales com.giapmn.tvreminder --locales vi
```

Muốn tiếng Anh thì thay `vi` bằng `en`.

### Cập nhật bản mới

Lấy mã mới về rồi chạy lại bước 3, PIN và cài đặt vẫn giữ nguyên. Phải dựng trên cùng máy tính đã cài lần đầu: APK được ký bằng khóa debug riêng của từng máy, khác khóa thì Android không cho cài đè. Muốn đổi máy thì [gỡ ứng dụng](#gỡ-ứng-dụng) rồi cài lại.

## Dùng hằng ngày

- **Khi màn hình nhắc hoặc khóa hiện ra:** chọn "Phụ huynh", nhập PIN, rồi chọn đếm lại từ đầu, cho thêm 15 phút, hoặc tạm tắt 1 giờ, 2 giờ, đến khi tắt tivi.
- **Trước khi người lớn xem phim dài:** mở TV Reminder → "Tạm tắt hoặc đếm lại".
- **Đổi số phút:** mở "Giới hạn thời gian". Lưu xong thì phiên xem đếm lại từ đầu.
- **Đổi câu nhắc:** mở "Lời nhắc" và gõ câu của bạn. Để trống thì dùng câu có sẵn.
- **Ứng dụng nghe nhạc:** mở "Ứng dụng tính giờ", chuyển sang "Không tính giờ". Ứng dụng xem YouTube khác như SmartTube thì chuyển sang "YouTube".
- **Cài đặt của tivi** cũng hỏi PIN, để trẻ không vào tắt dịch vụ. Không cần thì tắt ở trang chính.

Nhập sai PIN 5 lần thì phải chờ 1 phút, 5 lần tiếp theo chờ 5 phút, sau đó là 15 phút.

## Quên PIN

1. Trên tivi, mở TV Reminder, bấm "Quên PIN?". Nút này chỉ bật lại gỡ lỗi qua Wi-Fi, vì Android có thể tự tắt nó sau khi khởi động lại. Tivi phải đang nối Wi-Fi, và nếu tivi hỏi thì đánh dấu ô luôn cho phép trên mạng này rồi chọn "Cho phép".
2. Trên máy tính đã dùng để cài, chạy:

   ```bash
   scripts/setup-tv.sh auto --reset
   ```

   Lệnh này xóa PIN và toàn bộ cài đặt.
3. Mở lại TV Reminder để đặt PIN mới.

Tivi đang khóa thì chờ nghỉ đủ giờ cho nó tự mở, rồi làm bước 1. Trẻ bấm "Quên PIN?" cũng không sao: chỉ máy tính đã ghép nối mới chạy được bước 2.

Nếu không còn máy tính đó thì chỉ còn cách khởi động tivi ở chế độ an toàn để vào Cài đặt, hoặc khôi phục cài đặt gốc.

## Gỡ ứng dụng

Mở TV Reminder, nhập PIN, chọn "Gỡ ứng dụng này" → "Tiếp tục gỡ", rồi chọn OK ở hộp thoại của hệ thống. Gỡ từ màn hình chính, từ Play Store hoặc bằng `adb uninstall` đều bị hệ thống từ chối. Quên PIN thì làm theo mục trên trước.

Tới hộp thoại của hệ thống mà lại hủy thì lớp chặn gỡ đã mất, trang chính sẽ hiện ✗. Chạy lại `scripts/setup-tv.sh auto` để bật lại.

Gỡ xong, muốn tivi lại tự quên máy tính sau 7 ngày không kết nối như mặc định thì chạy:

```bash
adb -s <IP:cổng> shell settings delete global adb_allowed_connection_time
```

## Khi có trục trặc

| Hiện tượng | Cách xử lý |
|---|---|
| `SDK location not found` khi dựng | Đặt `ANDROID_HOME` như ở bước 1, hoặc mở dự án bằng Android Studio một lần |
| `auto` không tìm thấy tivi | Tivi phải đang bật và cùng mạng. Cổng gỡ lỗi đổi sau mỗi lần bật máy, xem trong Cài đặt rồi chạy `scripts/setup-tv.sh <IP:cổng>` |
| "Không cài được" khi cập nhật | Thường do APK dựng trên máy khác nên khác khóa ký. Xem [Cập nhật bản mới](#cập-nhật-bản-mới) |
| Trang chính báo "Dịch vụ đếm giờ" ✗ | Bấm "Bật dịch vụ đếm giờ". Vẫn ✗ thì chạy lại `scripts/setup-tv.sh auto` |
| Rút điện xong không đếm giờ nữa | Tivi TCL đã thu hồi quyền tự khởi động, thường do bật "Auto manager" trong Safety Guard. Tắt mục đó rồi chạy lại `scripts/setup-tv.sh auto` |

Khi báo lỗi, hãy ghi hãng và đời tivi, phiên bản Android, lúc đó đang mở ứng dụng gì, kèm nhật ký:

```bash
adb -s <IP:cổng> logcat -d -s TvReminder > loi-tivi.txt
```

Nhật ký có tên ứng dụng đã mở và giờ mở, không có PIN. Xem lại và xóa phần bạn không muốn công khai trước khi đăng.

## Những gì không chặn được

- Khởi động tivi ở chế độ an toàn, khôi phục cài đặt gốc, hoặc xem trên thiết bị khác.
- Trợ lý giọng nói vẫn nghe được lệnh khi tivi đang khóa, dù không hiện ra và không có tiếng.
- Tắt hình để nghe tiếng có thể vẫn bị tính là đang xem.
- Nếu dịch vụ chết đúng lúc trẻ đang xem rồi tivi bị khởi động lại, khoảng đó được tính là nghỉ.
- Đổi giới hạn trong lúc dịch vụ đang tắt thì số phút đã xem được giữ nguyên, không đếm lại từ đầu.

## Quyền và riêng tư

Ứng dụng **không xin quyền truy cập mạng**, nên không gửi được gì ra ngoài. Mọi dữ liệu nằm trên tivi.

| Quyền | Dùng để làm gì |
|---|---|
| Dịch vụ trợ năng | Biết ứng dụng nào đang mở, vẽ màn hình nhắc và khóa, chặn phím khi đang khóa. Chỉ lấy tên ứng dụng, không đọc nội dung màn hình |
| Quản trị thiết bị | Chỉ để hệ thống từ chối gỡ ứng dụng, không khai báo quyền quản trị nào khác |
| `WRITE_SECURE_SETTINGS` | Tự bật lại dịch vụ khi bị tắt, và bật gỡ lỗi qua Wi-Fi khi bấm "Quên PIN?" |
| Khởi động cùng tivi | Kiểm tra dịch vụ sau khi bật máy |
| Yêu cầu gỡ ứng dụng | Mở hộp thoại gỡ chính ứng dụng này |

- **Lưu trên tivi:** cài đặt, PIN ở dạng băm có salt, số phút của phiên hiện tại, và nhật ký tên ứng dụng đã mở kèm giờ mở (khoảng 512 KB gần nhất).
- **`setup-tv.sh` còn đổi hai thứ trên tivi:** cho ứng dụng tự khởi động (nếu tivi có quyền này), và để tivi nhớ mãi máy tính đã ghép nối thay vì quên sau 7 ngày. Nhờ vậy quên PIN vẫn còn đường mở.
- Máy tính đã ghép nối điều khiển được tivi khi gỡ lỗi qua Wi-Fi đang bật. Cài xong có thể tắt gỡ lỗi, lúc cần thì "Quên PIN?" bật lại.

## Cho người sửa mã

```bash
./gradlew testDebugUnitTest                 # luật đếm giờ, PIN, cổng Cài đặt, lưu trữ
./gradlew lintDebug                         # báo lỗi cả khi có chuỗi thiếu bản dịch
./gradlew assembleDebug -PtimeScale=60      # 1 phút thành 1 giây, để thử trên máy ảo
scripts/setup-tv.sh <máy ảo> app/build/outputs/apk/debug/app-debug.apk
```

- `domain/`: toàn bộ luật, Kotlin thuần, không phụ thuộc Android. Bắt đầu đọc từ `SessionEngine`.
- `service/`: `TvGuardService` là dịch vụ trợ năng, mỗi giây đọc ứng dụng đang mở, đưa cho `SessionEngine` rồi vẽ kết quả qua `PromptPresenter`.
- `data/`: lưu phiên xem và cài đặt bằng DataStore.
- `ui/`: màn hình nhắc, khóa và cài đặt, viết bằng Compose for TV.
- `res/values/strings.xml` là tiếng Anh, `res/values-vi/strings.xml` là tiếng Việt. Thêm ngôn ngữ thì thêm thư mục `values-<mã>`.

Giữ `targetSdk` ở 34: từ SDK 35, ứng dụng chạy nền không chiếm được audio focus nên không dừng được video.

Đọc thêm: [CLAUDE.md](CLAUDE.md) mô tả kiến trúc và các ràng buộc của nền tảng, [plan.md](plans/261230-1817-tv-reminder/plan.md) ghi lý do thiết kế và những gì rút ra khi thử trên tivi TCL.

## Giấy phép

[MIT](LICENSE). Bạn tự chịu trách nhiệm khi cài lên tivi của mình.

Dự án cá nhân, không liên quan tới Google, YouTube hay TCL. Tên và nhãn hiệu thuộc về chủ sở hữu tương ứng.
