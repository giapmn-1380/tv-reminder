#!/usr/bin/env bash
# Bước 0: thử trên tivi thật những điều chưa chắc, trước khi viết tiếp ứng dụng.
#   scripts/spike-check.sh <thiết bị>            cài bản thử và hỏi từng bước
#   scripts/spike-check.sh <thiết bị> --report   chỉ lấy nhật ký (sau khi khởi động lại, hoặc để qua đêm)
set -euo pipefail

PKG=com.giapmn.tvreminder
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"
[ $# -ge 1 ] || { sed -n '2,4p' "$0"; exit 2; }
DEVICE="$1"
REPORT="$ROOT/plans/261230-1817-tv-reminder/reports/spike-$(date +%y%m%d-%H%M).txt"
mkdir -p "$(dirname "$REPORT")"

tv()   { "$ADB" -s "$DEVICE" shell "$@" </dev/null | tr -d '\r'; }
cmd()  { tv am broadcast -a "$PKG.SPIKE" -p "$PKG" --es cmd "$1" >/dev/null; sleep "${2:-1}"; }
note() { echo "$1" >>"$REPORT"; }
wait_enter() { printf '\n\033[1m%s\033[0m\n   Xong thì nhấn Enter... ' "$1"; read -r _; }
ask()  { local a; printf '   %s (c/k): ' "$1"; read -r a; note "HỎI: $1 → $a"; }

[[ "$DEVICE" == *:* ]] && "$ADB" connect "$DEVICE" >/dev/null
note "Tivi: $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release), SDK $(tv getprop ro.build.version.sdk)"

if [ "${2:-}" != --report ]; then
  "$ROOT/scripts/setup-tv.sh" "$DEVICE" | tee -a "$REPORT"
  tv run-as "$PKG" rm -f files/spike.log

  wait_enter "1. Mở YouTube, phát một video có tiếng."
  cmd status 2; cmd show 4
  ask "Màn hình nhắc có che kín tivi không?"
  ask "Còn nghe tiếng video không?"
  wait_enter "2. Trên điều khiển, bấm lần lượt: HOME, đổi nguồn vào (Input), trợ lý giọng nói, tăng âm lượng, Netflix hoặc YouTube."
  cmd status 2
  ask "Có lúc nào màn hình nhắc bị che hoặc biến mất không?"
  ask "Có lúc nào nghe thấy tiếng không?"
  wait_enter "3. Dùng phím mũi tên và OK bấm ba nút Trái, Giữa, Phải trên màn hình nhắc."
  ask "Dòng 'Nút vừa bấm' có đổi theo không?"
  cmd hide 2
  ask "Màn hình nhắc biến mất, tivi có tiếng lại không?"

  wait_enter "4. Chuyển sang HDMI hoặc truyền hình đang có hình và tiếng. Không có thì nhấn Enter rồi trả lời k."
  ask "Tivi đang ở HDMI hoặc truyền hình?"
  cmd status 2; cmd show 4
  ask "Màn hình nhắc có che kín không?"
  ask "Còn nghe tiếng không?"
  cmd home 3; cmd status 2; cmd hide 2
  ask "Sau khi màn hình nhắc tắt, tivi đã về màn hình chính chưa?"
fi

{ echo; echo "=== Nhật ký trên tivi"; tv run-as "$PKG" cat files/spike.log; } >>"$REPORT"
echo; echo "Đã lưu kết quả: $REPORT"
if [ "${2:-}" != --report ]; then
  cat <<EOF

Còn hai việc cần thời gian, làm xong thì chạy: scripts/spike-check.sh $DEVICE --report
  a. Rút điện tivi, cắm lại, bật lên và chờ 2 phút.
  b. Tắt tivi bằng điều khiển, để qua đêm, sáng bật lên và chờ 2 phút.
EOF
fi
