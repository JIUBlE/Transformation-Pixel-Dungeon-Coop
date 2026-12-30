#!/usr/bin/env bash
# Owner-local only. Creates two disposable emulators with the exact CI shape,
# then runs the real signed-APK acceptance. Never uploads keys or deploys.
set -euo pipefail
umask 077
if [[ $# -lt 2 || "$(uname -s)" != Linux || "$(uname -m)" != x86_64 ]]; then
  printf '%s\n' 'Usage: bash scripts/coop_owner_android_acceptance_linux.sh /absolute/Android/Sdk [owner-acceptance arguments excluding --sdk and --devices]' >&2
  exit 2
fi
if [[ ! -d "$1" ]]; then
  printf '%s\n' 'Android SDK directory does not exist. Provide the installed SDK path.' >&2; exit 2
fi
sdk="$(realpath -e -- "$1")"; shift
for arg in "$@"; do
  case "$arg" in --sdk|--sdk=*|--devices|--devices=*) printf '%s\n' 'Do not override the managed SDK or device pair.' >&2; exit 2;; esac
done
root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
adb="$sdk/platform-tools/adb"
emulator="$sdk/emulator/emulator"
manager="$sdk/cmdline-tools/latest/bin/avdmanager"
for x in "$adb" "$emulator" "$manager" "$sdk/build-tools/33.0.1/aapt" "$sdk/build-tools/33.0.1/apksigner"; do
  if [[ ! -x "$x" ]]; then printf '%s\n' 'Install the required Android SDK packages before running owner acceptance.' >&2; exit 2; fi
done
for x in "$sdk/platforms/android-33/android.jar" "$sdk/system-images/android-33/google_apis/x86_64/system.img"; do
  if [[ ! -s "$x" ]]; then printf '%s\n' 'Install Android platform 33 and the exact Google APIs x86_64 API33 system image first.' >&2; exit 2; fi
done
if ! command -v java >/dev/null || ! command -v keytool >/dev/null || ! command -v python3 >/dev/null ||
   ! python3 -c 'import sys; raise SystemExit(0 if sys.version_info >= (3,10) else 1)'; then
  printf '%s\n' 'Owner acceptance requires a JDK and Python 3.10 or newer.' >&2; exit 2
fi
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
  printf '%s\n' 'Owner acceptance requires host KVM access; no system permissions are changed.' >&2; exit 2
fi
if [[ -n "${ADB_SERVER_SOCKET:-}${ANDROID_ADB_SERVER_ADDRESS:-}${ANDROID_ADB_SERVER_PORT:-}${ADB_SERVER_PORT:-}" ]]; then
  printf '%s\n' 'Use a standard local adb server; custom/remote adb routing is refused.' >&2
  exit 2
fi
export ANDROID_HOME="$sdk" ANDROID_SDK_ROOT="$sdk"
export PATH="$sdk/platform-tools:$sdk/emulator:$sdk/cmdline-tools/latest/bin:$PATH"
# Fail clearly if the real emulator binary is missing runtime libraries (for
# example libpulse.so.0), even with -no-audio. Never install OS packages here.
if ! "$emulator" -version >/dev/null 2>&1 || ! "$emulator" -accel-check; then
  printf '%s\n' 'Android emulator runtime dependencies/KVM check failed; use a correctly prepared owner host.' >&2; exit 2
fi
# Refuse occupied ports and any existing instances; never stop a user's AVD.
"$adb" start-server
if "$adb" devices | grep -Eq '^emulator-(5554|5556)[[:space:]]'; then
  printf '%s\n' 'Ports 5554/5556 already have Android instances; close them yourself or use a dedicated host.' >&2
  exit 2
fi
python3 - <<'PY'
import socket
for port in (5554,5555,5556,5557):
    s=socket.socket()
    try:s.bind(("127.0.0.1",port))
    except OSError:raise SystemExit("Required emulator host port is already in use.")
    finally:s.close()
PY
private="$(mktemp -d -t tpd-owner-avd-XXXXXXXX)"
pids=()
cleanup() {
  result=$?
  trap - EXIT
  # Only these explicitly launched processes, not a global adb/emulator kill.
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
  for pid in "${pids[@]}"; do wait "$pid" 2>/dev/null || true; done
  rm -rf -- "$private"
  exit "$result"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
export ANDROID_USER_HOME="$private/user" ANDROID_AVD_HOME="$private/user/avd" ANDROID_EMULATOR_HOME="$private/user"
mkdir -p "$ANDROID_AVD_HOME"
boot() {
  local port="$1" avd="tpd-pair-$1" pid deadline
  printf 'Starting disposable Android API 33 instance %s\n' "$port"
  printf 'no\n' | "$manager" create avd --force -n "$avd" --path "$ANDROID_AVD_HOME/$avd.avd" -k 'system-images;android-33;google_apis;x86_64' --device 'pixel_2' > "$private/avd-$port.log" 2>&1 || return 1
  if [[ ! -s "$ANDROID_AVD_HOME/$avd.ini" || ! -s "$ANDROID_AVD_HOME/$avd.avd/config.ini" ]] ||
     ! "$emulator" -list-avds | grep -Fx -- "$avd" >/dev/null; then
    printf '%s\n' 'Disposable AVD identity was not found in its private home.' >&2; return 1
  fi
  "$emulator" -avd "$avd" -no-window -gpu swiftshader_indirect -no-audio -no-boot-anim -no-snapshot -memory 1536 -cores 2 -port "$port" > "$private/emulator-$port.log" 2>&1 &
  pid=$!; pids+=("$pid"); deadline=$((SECONDS+540))
  while (( SECONDS < deadline )); do
    kill -0 "$pid" || return 1
    if [[ "$(timeout 10 "$adb" -s "emulator-$port" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then
      "$adb" -s "emulator-$port" shell input keyevent 82 || return 1
      return 0
    fi
    sleep 3
  done
  return 1
}
boot 5554 || { printf "%s\n" "Seat 0 emulator failed to boot." >&2; exit 1; }
boot 5556 || { printf "%s\n" "Seat 1 emulator failed to boot." >&2; exit 1; }
cd "$root"
python3 scripts/coop_android_owner_acceptance.py --sdk "$sdk" --devices emulator-5554 emulator-5556 "$@"
