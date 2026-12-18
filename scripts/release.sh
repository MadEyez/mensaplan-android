#!/usr/bin/env bash
# Build exactly HEAD twice. Pass --sign only on the release machine.
set -euo pipefail
cd "$(dirname "$0")/.."
[[ $# == 0 || ( $# == 1 && $1 == --sign ) ]] || exit 2
commit=$(git rev-parse HEAD)
[[ -z $(git status --porcelain) ]] || { echo "Commit or stash changes first." >&2; exit 1; }
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/35.0.0"
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
apk=build/outputs/apk/release/Mensaplan-release-unsigned.apk
for run in first second; do
    mkdir "$work/$run"
    git archive "$commit" | tar -x -C "$work/$run"
    (
        cd "$work/$run"
        ./gradlew --no-build-cache --no-configuration-cache assembleRelease
        if [[ $run == first ]]; then
            ./gradlew --no-build-cache --no-configuration-cache check lintRelease checkFdroidMetadata
        fi
    )
done
sourceApk="$work/first/$apk"
cmp "$sourceApk" "$work/second/$apk"
"$tools/zipalign" -c -P 16 4 "$sourceApk"
version=$(sed -n 's/^ *versionName = "\(.*\)"$/\1/p' "$work/first/build.gradle.kts")
code=$(sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p' "$work/first/build.gradle.kts")
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ && $code =~ ^[0-9]+$ ]]
check_package() {
    "$tools/aapt" dump badging "$1" | grep -F "package: name='org.mensaplan.app' versionCode='$code' versionName='$version'"
}
check_package "$sourceApk"
echo "Verified commit $commit"
sha256sum "$sourceApk"
[[ $# == 1 ]] || exit 0
name="Mensaplan-$version.apk"
mkdir -p build/distributions
out="build/distributions/$name"
[[ ! -e $out ]] || { echo "$out already exists" >&2; exit 1; }
signed="$work/$name"
"$tools/apksigner" sign --ks "${KEYSTORE:?Set KEYSTORE}" --ks-key-alias mensaplan \
    --alignment-preserved true --v4-signing-enabled false --out "$signed" "$sourceApk"
"$tools/apksigner" verify --verbose --print-certs "$signed" | tee /dev/stderr |
    grep -Fx 'Signer #1 certificate SHA-256 digest: ef465b73ed9beac8cd5ff4b3d40a4902b60a8f44e147e3f161d5d851ebbbc415'
"$tools/zipalign" -c -P 16 4 "$signed"
check_package "$signed"
[[ $(git rev-parse HEAD) == "$commit" ]]
cp --no-clobber "$signed" "$out"
cmp "$signed" "$out"
(cd build/distributions && sha256sum "$name" | tee "$name.sha256")
