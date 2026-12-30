#!/usr/bin/env bash
# FIRST INSTALL ONLY. Invoked by the local authorized deployment agent.
set -Eeuo pipefail
umask 077
cd -- "$(dirname -- "$(realpath -- "$0")")"
[[ ${EUID} -eq 0 && ${1:-} == --confirmed-release && $# -eq 4 ]] || { echo "STOP: gated root first-install only."; exit 1; }
seed=$2; hero0=$3; hero1=$4
[[ "$seed" =~ ^-?[0-9]{1,19}$ && "$hero0" =~ ^(WARRIOR|MAGE|ROGUE|HUNTRESS|DUELIST|CLERIC)$ && "$hero1" =~ ^(WARRIOR|MAGE|ROGUE|HUNTRESS|DUELIST|CLERIC)$ ]] || { echo "STOP: invalid room settings."; exit 1; }
python3 guard.py --remote-gate gate.json
commit=d254ce301cb954ebe6083864c5359101e5e5fc5c
sha=df14e402d53881ad6b52bcedf9dbb411710b8a055abd75eb92e821ef93fd7d0c
printf '%s  %s\n' "$sha" TPD-coop-native-server.zip | sha256sum -c -
bash tpd-coop-native-preflight.sh
for t in python3 /usr/bin/keytool openssl install useradd groupadd; do command -v "$t" >/dev/null || { echo "STOP: missing dependency; no global package changes."; exit 1; }; done
# Conservative headroom; no swapping existing services out for the MOD.
available=$(awk '/^MemAvailable:/{print $2}' /proc/meminfo)
[[ "$available" =~ ^[0-9]+$ && "$available" -ge 1179648 ]] || { echo "STOP: less than 1152 MiB available RAM."; exit 1; }
for p in /opt /var/lib /etc; do
    avail=$(df -Pk "$p" | awk 'END{print $4}')
    [[ "$avail" -ge 1048576 ]] || { echo "STOP: less than 1 GiB disk reserve."; exit 1; }
done
cores=$(nproc)
for i in 1 2 3; do
    awk -v n="$cores" '{exit !($1 < 0.75*n)}' /proc/loadavg || { echo "STOP: existing load too high."; exit 1; }
    if [[ "$i" != 3 ]]; then sleep 2; fi
done
# Stage and verify extraction BEFORE writing to the dedicated paths.
staged=$(mktemp -d)
trap 'rm -rf -- "$staged"' EXIT
mkdir -m 0700 "$staged/runtime"
python3 - "$staged/runtime" <<'PYEX'
import pathlib,stat,sys,zipfile
root=pathlib.Path(sys.argv[1]).resolve()
with zipfile.ZipFile("TPD-coop-native-server.zip") as z:
    names=set()
    for row in z.infolist():
        n=row.filename
        p=pathlib.PurePosixPath(n)
        if (not n or p.is_absolute() or ".." in p.parts or "\\" in n or n in names
                or stat.S_ISLNK(row.external_attr>>16) or not (root/n).resolve().is_relative_to(root)):
            raise SystemExit("STOP: unsafe ZIP")
        names.add(n)
    if z.testzip() is not None or "LICENSE.txt" not in names or not any(n.startswith("lib/") and n.endswith(".jar") for n in names):
        raise SystemExit("STOP: invalid runtime")
    if sum(r.file_size for r in z.infolist())>256*1024*1024:
        raise SystemExit("STOP: unexpected runtime size")
    z.extractall(root)
PYEX
# Recheck collision after staging. No overwrite / no reuse of an unrelated account or service.
bash tpd-coop-native-preflight.sh
groupadd --system tpd-coop-native
useradd --system --gid tpd-coop-native --no-create-home --shell /usr/sbin/nologin tpd-coop-native
install -d -m 0755 -o root -g root /opt/tpd-coop-native /opt/tpd-coop-native/releases
install -d -m 0700 -o tpd-coop-native -g tpd-coop-native /var/lib/tpd-coop-native /var/lib/tpd-coop-native/room
install -d -m 0750 -o root -g tpd-coop-native /etc/tpd-coop-native
install -d -m 0700 -o root -g root /etc/tpd-coop-native/private
release=/opt/tpd-coop-native/releases/$commit
mkdir -m 0755 -- "$release"
cp -a -- "$staged/runtime/." "$release/"
chown -R root:root "$release"
find "$release" -type d -exec chmod 0755 {} +
find "$release" -type f -exec chmod 0644 {} +
ln -s -- "$release" /opt/tpd-coop-native/current
# Credentials stay in restricted files. No command line secrets; no echo.
export TPD_TEST_KEY_PASSWORD
TPD_TEST_KEY_PASSWORD=$(openssl rand -hex 32)
slot0=$(openssl rand -hex 32); slot1=$(openssl rand -hex 32)
[[ "$slot0" != "$slot1" ]]
/usr/bin/keytool -genkeypair -alias room -keyalg RSA -keysize 2048 -sigalg SHA256withRSA \
    -validity 365 -dname 'CN=TPD private cooperative room' -storetype PKCS12 \
    -keystore /etc/tpd-coop-native/room.p12 -storepass:env TPD_TEST_KEY_PASSWORD \
    -keypass:env TPD_TEST_KEY_PASSWORD -noprompt >/dev/null 2>&1
chown root:tpd-coop-native /etc/tpd-coop-native/room.p12
chmod 0640 /etc/tpd-coop-native/room.p12
pin=$(/usr/bin/keytool -exportcert -alias room -keystore /etc/tpd-coop-native/room.p12 -storepass:env TPD_TEST_KEY_PASSWORD 2>/dev/null | sha256sum | cut -d' ' -f1)
[[ "$pin" =~ ^[0-9a-f]{64}$ ]]
{
  printf 'TPD_NATIVE_SEED=%s\nTPD_NATIVE_CLASS0=%s\nTPD_NATIVE_CLASS1=%s\n' "$seed" "$hero0" "$hero1"
  printf 'TPD_NATIVE_BIND=0.0.0.0\nTPD_NATIVE_TLS_KEYSTORE=/etc/tpd-coop-native/room.p12\n'
  printf 'TPD_NATIVE_TLS_PASSWORD=%s\nTPD_NATIVE_SLOT0_TOKEN=%s\nTPD_NATIVE_SLOT1_TOKEN=%s\n' "$TPD_TEST_KEY_PASSWORD" "$slot0" "$slot1"
} > /etc/tpd-coop-native/room.env
printf '%s\n' "$pin" > /etc/tpd-coop-native/private/fingerprint
printf '%s\n' "$slot0" > /etc/tpd-coop-native/private/seat0
printf '%s\n' "$slot1" > /etc/tpd-coop-native/private/seat1
unset TPD_TEST_KEY_PASSWORD slot0 slot1 pin
printf '%s\n' "$commit" > /etc/tpd-coop-native/private/owned-commit
# Service user is read-only for release/certificate; distinct room state. 
install -o root -g root -m 0644 tpd-coop-native.service /etc/systemd/system/tpd-coop-native.service
failed() {
    status=$?
    trap - ERR
    systemctl stop tpd-coop-native.service >/dev/null 2>&1 || true
    systemctl disable tpd-coop-native.service >/dev/null 2>&1 || true
    echo "STOP: dedicated MOD stopped; its files retained for review, other services not touched."
    exit "$status"
}
trap failed ERR
systemctl daemon-reload
systemctl start tpd-coop-native.service
for i in $(seq 1 30); do
    if systemctl is-active --quiet tpd-coop-native.service && [[ -n "$(ss -H -ltn 'sport = :27182')" ]]; then
        # External two-seat TLS health check must happen before enable.
        echo "STAGED: dedicated service started; awaiting true external TLS check."
        exit 0
    fi
    sleep 1
done
false
