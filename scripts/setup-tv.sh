#!/usr/bin/env bash
# Cài TV Reminder lên tivi và cấp quyền qua ADB.
#   scripts/setup-tv.sh <thiết bị> [đường dẫn APK]
#   scripts/setup-tv.sh <thiết bị> --reset     quên PIN: xóa PIN và dữ liệu, bật lại dịch vụ
# <thiết bị> là serial trong `adb devices`, hoặc IP:cổng khi dùng gỡ lỗi không dây, hoặc auto để tự tìm tivi
# đã ghép nối trong mạng nội bộ (chỉ trên macOS). Dùng auto khi quên PIN, vì Cài đặt cũng bị hỏi PIN.
set -euo pipefail

PKG=com.giapmn.tvreminder
SERVICE="$PKG/$PKG.service.TvGuardService"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"

[ $# -ge 1 ] || { sed -n '2,6p' "$0"; exit 2; }
DEVICE="$1"
MODE="${2:-$ROOT/app/build/outputs/apk/release/app-release.apk}"

[ -t 1 ] && color=1 || color=
label() { [ -n "$color" ] && printf '\033[%sm%s\033[0m' "$1" "$2" || printf '%s' "$2"; }
ok()   { echo "  $(label 32 OK)     $1"; }
warn() { echo "  $(label 33 'CHÚ Ý')  $1"; }
die()  { echo "  $(label 31 LỖI)    $1" >&2; exit 1; }
tv()   { "$ADB" -s "$DEVICE" shell "$@" </dev/null | tr -d '\r'; }

# In ra tên các thiết bị đang bật gỡ lỗi không dây. dns-sd không tự dừng nên phải ngắt.
browse() {
  local pid
  dns-sd "$@" >"$found" 2>/dev/null & pid=$!
  sleep 3
  kill "$pid" 2>/dev/null && wait "$pid" 2>/dev/null || true
}
if [ "$DEVICE" = auto ]; then
  command -v dns-sd >/dev/null || die "Chế độ auto cần macOS. Hãy ghi IP:cổng."
  found="$(mktemp)"
  trap 'rm -f "$found"' EXIT
  browse -B _adb-tls-connect._tcp local.
  names="$(awk '$2 == "Add" { print $NF }' "$found" | sort -u)"
  [ -n "$names" ] || die "Không tìm thấy tivi. Tivi phải đang bật, cùng mạng và bật gỡ lỗi không dây."
  [ "$(wc -l <<<"$names")" -eq 1 ] || die "Có nhiều thiết bị bật gỡ lỗi không dây, hãy ghi IP:cổng của tivi."
  browse -L "$names" _adb-tls-connect._tcp local.
  DEVICE="$(sed -nE 's/.*can be reached at (.*)\.:([0-9]+) .*/\1:\2/p' "$found" | head -1)"
  [ -n "$DEVICE" ] || die "Tìm thấy tivi nhưng không đọc được địa chỉ, hãy thử lại."
  "$ADB" connect "$DEVICE" >/dev/null
  [ "$(tv cmd package has-feature android.software.leanback)" = true ] || die "$DEVICE không phải tivi."
  ok "Tự tìm thấy tivi ở $DEVICE"
fi

# Tìm một chuỗi trong kết quả của lệnh trên tivi. Không nối thẳng vào grep -q: nó thoát sớm làm pipefail báo lỗi oan.
tv_shows() {
  local pattern="$1" output; shift
  output="$(tv "$@")"
  grep -q -e "$pattern" <<<"$output"
}

[[ "$DEVICE" == *:* ]] && "$ADB" connect "$DEVICE" >/dev/null
[ "$("$ADB" -s "$DEVICE" get-state 2>/dev/null)" = device ] ||
  die "Không thấy $DEVICE. Kiểm tra gỡ lỗi USB và hộp thoại cho phép trên tivi."
echo "Tivi: $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"

# Bỏ dịch vụ này khỏi danh sách trợ năng, giữ nguyên dịch vụ khác. Kết quả nằm ở biến others.
disable_service() {
  local current
  current="$(tv settings get secure enabled_accessibility_services)"
  others="$(tr ':' '\n' <<<"$current" | grep -v -e '^null$' -e "^$PKG/" | paste -sd: - || true)"
  if [ -n "$others" ]; then
    tv settings put secure enabled_accessibility_services "$others"
  else
    tv settings delete secure enabled_accessibility_services >/dev/null
  fi
  sleep 1
}

if [ "$MODE" = --reset ]; then
  # Tắt dịch vụ trước để nó kịp gỡ màn hình khóa và trả lại tiếng.
  disable_service
  tv pm clear "$PKG" >/dev/null || die "Không xóa được dữ liệu"
  ok "Đã xóa PIN và dữ liệu"
else
  [ -f "$MODE" ] || die "Không có $MODE. Chạy ./gradlew assembleRelease trước."
  "$ADB" -s "$DEVICE" install -r "$MODE" >/dev/null || die "Không cài được $MODE"
  version="$(tv dumpsys package "$PKG" | awk -F= '/versionName=/ && !v { v = $2 } END { print v }')"
  ok "Đã cài $(basename "$MODE"), bản $version"
  if [[ "$version" == *-x* ]]; then warn "Đây là bản chạy nhanh để thử, giới hạn chỉ vài chục giây"; fi
fi

tv pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS
tv_shows 'WRITE_SECURE_SETTINGS: granted=true' dumpsys package "$PKG" &&
  ok "Quyền tự bật lại dịch vụ" || die "Không cấp được WRITE_SECURE_SETTINGS"

# Riêng TCL: hệ thống từ chối mọi lần khởi động ngầm nếu thiếu quyền này, kể cả dịch vụ trợ năng,
# nên phải cấp trước khi bật dịch vụ. Android gốc không có. Tên quyền khác nhau tùy đời máy.
autostart=
for op in AUTO_START APP_AUTO_START; do
  if tv appops set "$PKG" "$op" allow >/dev/null 2>&1; then autostart=$op; break; fi
done
if [ -n "$autostart" ]; then
  # Hệ thống hẹn 30 phút sau mới ghi quyền xuống ổ. Rút điện trước lúc đó là mất, nên ép ghi ngay.
  tv cmd appops write-settings >/dev/null || die "Không lưu được quyền tự khởi động xuống ổ"
  ok "Quyền tự khởi động ($autostart), đã lưu xuống ổ"
else
  warn "Tivi không có quyền tự khởi động riêng. Nếu có ứng dụng Safety Guard, vào"
  echo "        Permission Shield → Auto Launch Permission: tắt Auto manager, mở TV Reminder."
fi

# Mặc định tivi quên máy tính đã ghép nối nếu 7 ngày không kết nối, lúc đó quên PIN sẽ không còn đường gỡ.
tv settings put global adb_allowed_connection_time 0
ok "Tivi nhớ máy tính này, không hết hạn sau 7 ngày"

# Là quản trị thiết bị thì hệ thống không cho gỡ. ADB không bỏ được quyền này, phải gỡ từ trong ứng dụng.
tv dpm set-active-admin "$PKG/.service.UninstallGuard" >/dev/null 2>&1 || true
if tv_shows "$PKG/.service.UninstallGuard" dumpsys device_policy; then
  ok "Chặn gỡ ứng dụng. Muốn gỡ thì mở TV Reminder, nhập PIN, chọn Gỡ ứng dụng này"
else
  warn "Tivi không cho chặn gỡ ứng dụng, chỉ còn lớp hỏi PIN"
fi

# Nối vào danh sách sẵn có, không ghi đè dịch vụ trợ năng khác đang dùng.
# Gỡ ra rồi nối lại: ghi lại đúng giá trị cũ thì hệ thống không thử kết nối lại dịch vụ từng bị chặn.
disable_service
tv settings put secure enabled_accessibility_services "${others:+$others:}$SERVICE"
tv settings put secure accessibility_enabled 1
for _ in 1 2 3 4 5 6 7 8 9 10; do
  tv_shows 'Service\[label=TV Reminder' dumpsys accessibility && bound=1 && break
  sleep 1
done
[ "${bound:-0}" = 1 ] && ok "Dịch vụ đang chạy. Lần đầu, mở TV Reminder trên tivi để đặt PIN; chưa có PIN thì chưa đếm giờ" ||
  die "Dịch vụ không khởi động. Tìm lý do: adb -s $DEVICE logcat -d | grep -E 'TclAppBoot|AccessibilityManager'"
