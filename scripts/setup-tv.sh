#!/usr/bin/env bash
# Cài TV Reminder lên tivi và cấp quyền qua ADB.
#   scripts/setup-tv.sh <thiết bị> [đường dẫn APK]
#   scripts/setup-tv.sh <thiết bị> --reset     quên PIN: xóa PIN và dữ liệu, bật lại dịch vụ
# <thiết bị> là serial trong `adb devices`, hoặc IP:cổng khi dùng gỡ lỗi không dây, hoặc auto để tự tìm tivi
# đã ghép nối trong mạng nội bộ (chỉ trên macOS). Dùng auto khi quên PIN, vì Cài đặt cũng bị hỏi PIN.
#
# Installs TV Reminder on the TV and grants its permissions over ADB.
#   scripts/setup-tv.sh <device> [path to APK]
#   scripts/setup-tv.sh <device> --reset       forgot the PIN: erase PIN and data, turn the service back on
# <device> is a serial from `adb devices`, IP:port for wireless debugging, or auto to find the paired TV on
# the local network (macOS only). Messages follow the computer's language; force one with LANG=en or LANG=vi.
set -euo pipefail

PKG=com.giapmn.tvreminder
SERVICE="$PKG/$PKG.service.TvGuardService"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"

# Máy Mac thường để LANG tiếng Anh dù người dùng có chọn tiếng Việt, nên xem cả danh sách ngôn ngữ của macOS.
is_vietnamese() {
  case "${LC_ALL:-${LANG:-}}" in
    vi*) return 0 ;;
    en) return 1 ;;
  esac
  defaults read -g AppleLanguages 2>/dev/null | grep -q '^ *"*vi'
}
if is_vietnamese; then VI=1; else VI=; fi
# In câu tiếng Việt hoặc tiếng Anh: t "<tiếng Việt>" "<tiếng Anh>"
t() { if [ -n "$VI" ]; then printf '%s' "$1"; else printf '%s' "$2"; fi; }

[ $# -ge 1 ] || { sed -n "$(t 2,6p 8,12p)" "$0"; exit 2; }
DEVICE="$1"
MODE="${2:-$ROOT/app/build/outputs/apk/release/app-release.apk}"

[ -t 1 ] && color=1 || color=
label() { [ -n "$color" ] && printf '\033[%sm%s\033[0m' "$1" "$2" || printf '%s' "$2"; }
ok()   { echo "  $(label 32 OK)     $1"; }
warn() { echo "  $(label 33 "$(t 'CHÚ Ý' NOTE)")  $1"; }
die()  { echo "  $(label 31 "$(t LỖI ERROR)")    $1" >&2; exit 1; }
tv()   { "$ADB" -s "$DEVICE" shell "$@" </dev/null | tr -d '\r'; }

# In ra tên các thiết bị đang bật gỡ lỗi không dây. dns-sd không tự dừng nên phải ngắt.
browse() {
  local pid
  dns-sd "$@" >"$found" 2>/dev/null & pid=$!
  sleep 3
  kill "$pid" 2>/dev/null && wait "$pid" 2>/dev/null || true
}
if [ "$DEVICE" = auto ]; then
  command -v dns-sd >/dev/null || die "$(t "Chế độ auto cần macOS. Hãy ghi IP:cổng." "auto needs macOS. Use IP:port instead.")"
  found="$(mktemp)"
  trap 'rm -f "$found"' EXIT
  browse -B _adb-tls-connect._tcp local.
  names="$(awk '$2 == "Add" { print $NF }' "$found" | sort -u)"
  [ -n "$names" ] || die "$(t "Không tìm thấy tivi. Tivi phải đang bật, cùng mạng và bật gỡ lỗi không dây." "No TV found. It must be on, on the same network, with wireless debugging enabled.")"
  [ "$(wc -l <<<"$names")" -eq 1 ] || die "$(t "Có nhiều thiết bị bật gỡ lỗi không dây, hãy ghi IP:cổng của tivi." "Several devices have wireless debugging enabled, use the IP:port of the TV.")"
  browse -L "$names" _adb-tls-connect._tcp local.
  DEVICE="$(sed -nE 's/.*can be reached at (.*)\.:([0-9]+) .*/\1:\2/p' "$found" | head -1)"
  [ -n "$DEVICE" ] || die "$(t "Tìm thấy tivi nhưng không đọc được địa chỉ, hãy thử lại." "Found the TV but could not read its address, please try again.")"
  "$ADB" connect "$DEVICE" >/dev/null
  [ "$(tv cmd package has-feature android.software.leanback)" = true ] || die "$(t "$DEVICE không phải tivi." "$DEVICE is not a TV.")"
  ok "$(t "Tự tìm thấy tivi ở $DEVICE" "Found the TV at $DEVICE")"
fi

# Tìm một chuỗi trong kết quả của lệnh trên tivi. Không nối thẳng vào grep -q: nó thoát sớm làm pipefail báo lỗi oan.
tv_shows() {
  local pattern="$1" output; shift
  output="$(tv "$@")"
  grep -q -e "$pattern" <<<"$output"
}

[[ "$DEVICE" == *:* ]] && "$ADB" connect "$DEVICE" >/dev/null
[ "$("$ADB" -s "$DEVICE" get-state 2>/dev/null)" = device ] ||
  die "$(t "Không thấy $DEVICE. Kiểm tra gỡ lỗi USB và hộp thoại cho phép trên tivi." "Cannot reach $DEVICE. Check debugging and the permission dialog on the TV.")"
echo "$(t Tivi TV): $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"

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
  tv pm clear "$PKG" >/dev/null || die "$(t "Không xóa được dữ liệu" "Could not erase the data")"
  ok "$(t "Đã xóa PIN và dữ liệu" "PIN and data erased")"
else
  [ -f "$MODE" ] || die "$(t "Không có $MODE. Chạy ./gradlew assembleRelease trước." "$MODE not found. Run ./gradlew assembleRelease first.")"
  "$ADB" -s "$DEVICE" install -r "$MODE" >/dev/null || die "$(t "Không cài được $MODE" "Could not install $MODE")"
  version="$(tv dumpsys package "$PKG" | awk -F= '/versionName=/ && !v { v = $2 } END { print v }')"
  ok "$(t "Đã cài $(basename "$MODE"), bản $version" "Installed $(basename "$MODE"), version $version")"
  if [[ "$version" == *-x* ]]; then warn "$(t "Đây là bản chạy nhanh để thử, giới hạn chỉ vài chục giây" "This is a sped-up test build, limits last only seconds")"; fi
fi

tv pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS
tv_shows 'WRITE_SECURE_SETTINGS: granted=true' dumpsys package "$PKG" &&
  ok "$(t "Quyền tự bật lại dịch vụ" "Permission to turn the service back on")" || die "$(t "Không cấp được WRITE_SECURE_SETTINGS" "Could not grant WRITE_SECURE_SETTINGS")"

# Riêng TCL: hệ thống từ chối mọi lần khởi động ngầm nếu thiếu quyền này, kể cả dịch vụ trợ năng,
# nên phải cấp trước khi bật dịch vụ. Android gốc không có. Tên quyền khác nhau tùy đời máy.
autostart=
for op in AUTO_START APP_AUTO_START; do
  if tv appops set "$PKG" "$op" allow >/dev/null 2>&1; then autostart=$op; break; fi
done
if [ -n "$autostart" ]; then
  # Hệ thống hẹn 30 phút sau mới ghi quyền xuống ổ. Rút điện trước lúc đó là mất, nên ép ghi ngay.
  tv cmd appops write-settings >/dev/null || die "$(t "Không lưu được quyền tự khởi động xuống ổ" "Could not save the auto-start permission to disk")"
  ok "$(t "Quyền tự khởi động ($autostart), đã lưu xuống ổ" "Auto-start permission ($autostart), saved to disk")"
else
  warn "$(t "Tivi không có quyền tự khởi động riêng. Nếu có ứng dụng Safety Guard, vào" "This TV has no separate auto-start permission. If it has the Safety Guard app, open")"
  echo "$(t "        Permission Shield → Auto Launch Permission: tắt Auto manager, mở TV Reminder." "        Permission Shield → Auto Launch Permission: turn off Auto manager, allow TV Reminder.")"
fi

# Mặc định tivi quên máy tính đã ghép nối nếu 7 ngày không kết nối, lúc đó quên PIN sẽ không còn đường gỡ.
tv settings put global adb_allowed_connection_time 0
ok "$(t "Tivi nhớ máy tính này, không hết hạn sau 7 ngày" "The TV remembers this computer, no more 7-day expiry")"

# Là quản trị thiết bị thì hệ thống không cho gỡ. ADB không bỏ được quyền này, phải gỡ từ trong ứng dụng.
tv dpm set-active-admin "$PKG/.service.UninstallGuard" >/dev/null 2>&1 || true
if tv_shows "$PKG/.service.UninstallGuard" dumpsys device_policy; then
  ok "$(t "Chặn gỡ ứng dụng. Muốn gỡ thì mở TV Reminder, nhập PIN, chọn Gỡ ứng dụng này" "Uninstall protection. To uninstall, open TV Reminder, enter the PIN, choose Uninstall this app")"
else
  warn "$(t "Tivi không cho chặn gỡ ứng dụng, chỉ còn lớp hỏi PIN" "This TV does not allow uninstall protection, only the PIN prompt remains")"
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
[ "${bound:-0}" = 1 ] && ok "$(t "Dịch vụ đang chạy. Lần đầu, mở TV Reminder trên tivi để đặt PIN; chưa có PIN thì chưa đếm giờ" "The service is running. First time: open TV Reminder on the TV to set a PIN; nothing is counted until then")" ||
  die "$(t 'Dịch vụ không khởi động. Tìm lý do' 'The service did not start. Find out why'): adb -s $DEVICE logcat -d | grep -E 'TclAppBoot|AccessibilityManager'"
