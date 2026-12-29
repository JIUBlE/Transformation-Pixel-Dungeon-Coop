#!/usr/bin/env bash
# READ ONLY. Intended for an authorized deployment agent after release acceptance.
# Never inspect other service configs, process arguments, environment, or data.
set -euo pipefail
umask 077
if ! command -v ss >/dev/null || ! command -v systemctl >/dev/null; then
    echo "STOP: ss and systemd required; do not alter the host automatically."; exit 1
fi
for tool in java df free nproc stat; do
    command -v "$tool" >/dev/null || { echo "STOP: missing $tool"; exit 1; }
done
echo "Java runtime version:"
if [ ! -x /usr/bin/java ] || ! /usr/bin/java -version 2>&1 | grep -Eq 'version "17([."]|$)'; then
    echo "STOP: template requires /usr/bin/java JDK/JRE 17; do not install or upgrade host globally."
    exit 1
fi
/usr/bin/java -version
echo "Available memory:"; free -m
echo "CPU count:"; nproc
echo "Available dedicated filesystem capacity:"; df -Pk /opt /var/lib /etc
# Never display process IDs or arguments; only the exact intended TCP listen port.
listeners="$(ss -H -ltn 'sport = :27182')" || { echo "STOP: could not verify TCP 27182."; exit 1; }
if [ -n "$listeners" ]; then
    echo "STOP: TCP 27182 is already listening. Identify only the dedicated MOD after authorization; never stop unrelated processes."
    exit 1
fi
if getent passwd tpd-coop-native >/dev/null || getent group tpd-coop-native >/dev/null; then
    echo "STOP: existing dedicated account or group; distinguish a verified previous MOD install from collision."
    exit 1
fi
for path in /opt/tpd-coop-native /var/lib/tpd-coop-native /etc/tpd-coop-native /etc/systemd/system/tpd-coop-native.service; do
    if [ -e "$path" ] || [ -L "$path" ]; then
        echo "STOP: dedicated candidate path already exists: $path"
        exit 1
    fi
done
state="$(systemctl show --property=LoadState --value tpd-coop-native.service 2>/dev/null || true)"
if [ "$state" != "not-found" ]; then
    echo "STOP: existing dedicated service unit; no automatic collision resolution."
    exit 1
fi
echo "Read-only first-install scope clear. Verify CPU/RAM/disk reserve and NAT externally; this is not deploy authorization."
