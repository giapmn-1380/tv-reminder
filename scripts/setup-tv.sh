#!/usr/bin/env bash
# Cài TV Reminder lên tivi và cấp quyền qua ADB.
#   scripts/setup-tv.sh <thiết bị> [đường dẫn APK]
#   scripts/setup-tv.sh <thiết bị> --reset     xóa PIN và dữ liệu, bật lại dịch vụ
# <thiết bị> là serial trong `adb devices`, hoặc IP:cổng khi dùng gỡ lỗi không dây.
set -euo pipefail

PKG=com.giapmn.tvreminder
SERVICE="$PKG/$PKG.service.TvGuardService"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"

[ $# -ge 1 ] || { sed -n '2,5p' "$0"; exit 2; }
DEVICE="$1"
MODE="${2:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"

[ -t 1 ] && color=1 || color=
label() { [ -n "$color" ] && printf '\033[%sm%s\033[0m' "$1" "$2" || printf '%s' "$2"; }
ok()   { echo "  $(label 32 OK)     $1"; }
warn() { echo "  $(label 33 'CHÚ Ý')  $1"; }
die()  { echo "  $(label 31 LỖI)    $1" >&2; exit 1; }
tv()   { "$ADB" -s "$DEVICE" shell "$@" </dev/null | tr -d '\r'; }

[[ "$DEVICE" == *:* ]] && "$ADB" connect "$DEVICE" >/dev/null
[ "$("$ADB" -s "$DEVICE" get-state 2>/dev/null)" = device ] ||
  die "Không thấy $DEVICE. Kiểm tra gỡ lỗi USB và hộp thoại cho phép trên tivi."
echo "Tivi: $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"

if [ "$MODE" = --reset ]; then
  tv pm clear "$PKG" >/dev/null && ok "Đã xóa PIN và dữ liệu"
else
  [ -f "$MODE" ] || die "Không có $MODE. Chạy ./gradlew assembleDebug trước."
  "$ADB" -s "$DEVICE" install -r "$MODE" >/dev/null && ok "Đã cài $(basename "$MODE")"
fi

tv pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS
tv dumpsys package "$PKG" | grep -q 'WRITE_SECURE_SETTINGS: granted=true' &&
  ok "Quyền tự bật lại dịch vụ" || die "Không cấp được WRITE_SECURE_SETTINGS"

# Nối vào danh sách sẵn có, không ghi đè dịch vụ trợ năng khác đang dùng.
others="$(tv settings get secure enabled_accessibility_services | tr ':' '\n' | grep -v -e '^null$' -e "^$PKG/" | paste -sd: - || true)"
tv settings put secure enabled_accessibility_services "${others:+$others:}$SERVICE"
tv settings put secure accessibility_enabled 1
for _ in 1 2 3 4 5 6 7 8 9 10; do
  tv dumpsys accessibility | grep -A3 'Bound services' | grep -q 'TV Reminder' && bound=1 && break
  sleep 1
done
[ "${bound:-0}" = 1 ] && ok "Dịch vụ đang chạy" || die "Dịch vụ không khởi động"

# Riêng TCL: Safety Guard có thể chặn tự khởi động. Tên quyền này không có trên Android gốc.
if ! tv appops set "$PKG" APP_AUTO_START allow >/dev/null 2>&1; then
  warn "Tivi không có quyền APP_AUTO_START. Nếu có ứng dụng Safety Guard, vào"
  echo "        Permission Shield → Auto Launch Permission: tắt Auto manager, mở TV Reminder."
else
  ok "Quyền tự khởi động (APP_AUTO_START)"
fi
