#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
adb="$sdk/platform-tools/adb"
emulator="$sdk/emulator/emulator"
apk=build/outputs/apk/debug/Mensaplan-debug.apk
avd="${1:-Medium_Phone_API_37.0}"
if [[ ! -f "$apk" ]]; then
    echo "APK fehlt. Zuerst ./gradlew assembleDebug ausführen." >&2
    exit 1
fi
find_device() {
    local serial
    while read -r serial; do
        if [[ "$("$adb" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | head -1)" == "$avd" ]]; then
            echo "$serial"
            return
        fi
    done < <("$adb" devices | awk '/^emulator-/ && $2=="device" {print $1}')
}
device=$(find_device)
if [[ -z "$device" ]]; then
    echo "Starte $avd …"
    log=$(mktemp)
    QT_QPA_PLATFORM=xcb nohup "$emulator" -avd "$avd" >"$log" 2>&1 </dev/null &
    emulator_pid=$!
    echo "Emulator-Protokoll: $log"
fi
for ((i=0;i<120;i++)); do
    device=$(find_device)
    if [[ -n "$device" ]] && [[ "$("$adb" -s "$device" shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then
        "$adb" -s "$device" install -r "$apk"
        "$adb" -s "$device" shell am start -W -n org.mensaplan.app/.MainActivity
        if [[ -n "${emulator_pid:-}" ]]; then
            echo "Mensaplan läuft. Terminal bis zum Schließen des Emulators offen lassen."
            wait "$emulator_pid"
        fi
        exit 0
    fi
    sleep 2
done
echo "Emulator wurde nicht rechtzeitig bereit." >&2
exit 1
