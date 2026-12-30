#!/usr/bin/env bash
# Safe first-install rollback: stop/disable only this exact MOD; retain all files.
set -euo pipefail
[[ $EUID -eq 0 && "$(cat /etc/tpd-coop-native/private/owned-commit 2>/dev/null)" == d254ce301cb954ebe6083864c5359101e5e5fc5c ]] || { echo "STOP: ownership not established."; exit 1; }
[[ "$(systemctl show --property=FragmentPath --value tpd-coop-native.service)" == /etc/systemd/system/tpd-coop-native.service ]] || { echo "STOP: unexpected service path."; exit 1; }
systemctl stop tpd-coop-native.service
systemctl disable tpd-coop-native.service
echo "Only the dedicated MOD was stopped and disabled; room and other services retained."
