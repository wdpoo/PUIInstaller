#!/usr/bin/env bash
# 构建 MIUI / HyperOS 安装器：固定包名，保持 APK 未签名。
# 产物：out/PUIInstaller-miui-<versionName>-<versionCode>.apk
set -euo pipefail

cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/c/Program Files/Android/Android Studio/jbr}"
export ANDROID_HOME="${ANDROID_HOME:-/c/Users/wdp/AppData/Local/Android/Sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

VERSION=$(grep -oP 'versionName = "\K[^"]+' composeApp/build.gradle.kts)
CODE=$(grep -oP 'versionCode = \K\d+' composeApp/build.gradle.kts)
OUT="out/PUIInstaller-miui-${VERSION}-${CODE}.apk"
mkdir -p out

# Release 没有 signingConfig，Gradle 会产出 unsigned APK；不调用 apksigner。
./gradlew :composeApp:assembleRelease --console=plain

INPUT=$(find composeApp/build/outputs/apk/release -maxdepth 1 -type f -name '*.apk' | head -n 1)
[ -n "$INPUT" ] || { echo "未找到 Release APK" >&2; exit 1; }
cp -f "$INPUT" "$OUT"

printf 'APK: %s\n' "$OUT"
printf 'package: com.miui.packageinstaller\n'
printf 'signature: unsigned\n'
printf 'bytes: '
wc -c < "$OUT"
printf 'sha256: '
sha256sum "$OUT" | cut -d' ' -f1

