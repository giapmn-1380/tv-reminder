#!/usr/bin/env bash
# Lấy nhật ký trên tivi và kết luận dịch vụ có tự chạy lại sau lần bật máy gần nhất không.
#   scripts/spike-check.sh <thiết bị> --report
# Không chạy setup-tv.sh trước khi xem báo cáo: script đó bật lại dịch vụ và che mất kết quả.
set -euo pipefail

PKG=com.giapmn.tvreminder
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"
[ $# -ge 1 ] || { sed -n '2,4p' "$0"; exit 2; }
DEVICE="$1"
REPORT="$ROOT/plans/261230-1817-tv-reminder/reports/spike-$(date +%y%m%d-%H%M).txt"

tv() { "$ADB" -s "$DEVICE" shell "$@" </dev/null | tr -d '\r'; }

[[ "$DEVICE" == *:* ]] && "$ADB" connect "$DEVICE" >/dev/null
[ "$("$ADB" -s "$DEVICE" get-state 2>/dev/null)" = device ] || {
  echo "Không thấy $DEVICE. Cổng gỡ lỗi không dây đổi sau mỗi lần bật máy, xem lại trên tivi." >&2; exit 1; }

# Bản thử đầu tiên ghi vào spike.log. Nhật ký đầy thì phần cũ nằm ở events-old.log.
log="$(tv "run-as $PKG sh -c 'cat files/spike.log files/events-old.log files/events.log 2>/dev/null; true'")"
boot="$(tv settings get global boot_count)"
first="$(grep "boot=$boot .*SERVICE connected" <<<"$log" | head -1 || true)"
bound="$(tv dumpsys accessibility | grep -A3 'Bound services' | grep -c 'TV Reminder' || true)"
if [ -z "$first" ]; then
  verdict="KHÔNG tự chạy lại sau lần bật máy gần nhất (boot=$boot)"
elif [ "$(sed -E 's/.* up=([0-9]+)s.*/\1/' <<<"$first")" -gt 120 ]; then
  verdict="KHÔNG tự chạy lại; chỉ được bật sau đó, có thể do setup-tv.sh: $first"
elif [ "$bound" = 0 ]; then
  verdict="có tự chạy lại nhưng hiện ĐÃ CHẾT: $first"
else
  verdict="có tự chạy lại và đang chạy: $first"
fi

mkdir -p "$(dirname "$REPORT")"
{
  echo "Tivi: $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"
  echo "KẾT LUẬN: Dịch vụ $verdict"
  echo; echo "=== Nhật ký trên tivi"; echo "$log"
} >"$REPORT"
echo "Dịch vụ $verdict"
echo "Đã lưu: $REPORT"
