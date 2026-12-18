#!/bin/bash
# 用法：./build.sh [release|debug]
#   release（默认）输出到 /workspace/青历.apk（无 /workspace 则输出到脚本目录）
#   debug          输出 青历-debug.apk，使用自动生成的调试签名
set -e
APP_DIR="$(cd "$(dirname "$0")" && pwd)"
MODE="${1:-release}"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
BT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
AJ="$SDK/platforms/android-34/android.jar"
if [ -z "$BT" ] || [ ! -f "$AJ" ]; then
  echo "找不到 Android SDK（需要 platforms;android-34 与 build-tools）"; exit 1
fi
R8_JAR="${R8_JAR:-$(find "$SDK" -name r8.jar 2>/dev/null | head -1)}"
OUT_ROOT="${OUTPUT_DIR:-/workspace}"
[ -d "$OUT_ROOT" ] || OUT_ROOT="$APP_DIR"
OUT="$APP_DIR/out"
cd "$APP_DIR"
rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/apk"

# 版本号以 AndroidManifest.xml 为唯一来源
VCODE="$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml)"
VNAME="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)"

echo "== aapt2 compile"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
echo "== aapt2 link"
"$BT/aapt2" link -o "$OUT/apk/base.apk" -I "$AJ" --manifest AndroidManifest.xml \
  -R "$OUT/res.zip" --java "$OUT/gen" --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VCODE" --version-name "$VNAME" --auto-add-overlay
echo "== javac"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -nowarn \
  -d "$OUT/classes" $(find src "$OUT/gen" -name '*.java')
echo "== dex"
if [ -n "$R8_JAR" ] && [ -f "$R8_JAR" ]; then
  echo "   R8 shrink"
  java -cp "$R8_JAR" com.android.tools.r8.R8 --release --lib "$AJ" --min-api 21 \
    --pg-conf proguard-rules.pro --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')
else
  "$BT/d8" --release --lib "$AJ" --min-api 21 --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')
fi
echo "== package"
(cd "$OUT/apk" && cp base.apk unsigned.apk && cp "$OUT/dex/classes.dex" . && zip -q -X unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/apk/unsigned.apk" "$OUT/apk/aligned.apk"
echo "== sign"
if [ "$MODE" = "debug" ]; then
  KS="$APP_DIR/debug.keystore"
  if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -alias androiddebugkey -keyalg RSA -keysize 2048 \
      -validity 10000 -storepass android -keypass android \
      -dname "CN=Android Debug, O=Android, C=US" >/dev/null 2>&1
  fi
  KS_PASS=android
  APK="$OUT_ROOT/青历-debug.apk"
else
  KS="$APP_DIR/qingli.jks"
  if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -alias qingli -keyalg RSA -keysize 2048 \
      -validity 10000 -storepass qingli123 -keypass qingli123 \
      -dname "CN=QingLi, OU=Mobile, O=QingLi, L=Beijing, ST=Beijing, C=CN" >/dev/null 2>&1
  fi
  KS_PASS=qingli123
  APK="$OUT_ROOT/青历.apk"
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out "$APK" "$OUT/apk/aligned.apk"
echo "== verify"
"$BT/apksigner" verify --print-certs "$APK" | head -3
ls -lh "$APK"
