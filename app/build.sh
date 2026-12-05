#!/bin/bash
# MathKey APK build — aapt + javac8 + d8 + zipalign + apksigner. No Gradle.
set -e
ROOT=/root/mathkeyboard
SDK=/root/drinkmap/sdk/plat/android-34/android.jar
D8=/root/drinkmap/sdk/bt/android-14/lib/d8.jar
J11=/usr/lib/jvm/java-11-openjdk-arm64/bin
KS=/root/drinkmap/drinkmap.keystore
PASS=drinkmap123
ALIAS=drink
OUT="$ROOT/deliver/MathKey-v1.0.apk"
cd "$ROOT/apk"
rm -rf build out gen && mkdir -p build/classes out/dex gen

FOREIGN=$(mktemp -d)
mkdir -p "$FOREIGN/classes" "$FOREIGN/lib/arm64-v8a" "$FOREIGN/lib/armeabi-v7a"
(cd "$ROOT/work/vosk/aar/classes" && find . -name '*.class') | while read f; do
  mkdir -p "$FOREIGN/classes/$(dirname "$f")"; cp "$ROOT/work/vosk/aar/classes/$f" "$FOREIGN/classes/$f"
done
(cd "$ROOT/work/jna/aar/classes" && find . -name '*.class') | while read f; do
  mkdir -p "$FOREIGN/classes/$(dirname "$f")"; cp "$ROOT/work/jna/aar/classes/$f" "$FOREIGN/classes/$f"
done
cp "$ROOT/work/vosk/aar/jni/arm64-v8a/libvosk.so" "$FOREIGN/lib/arm64-v8a/"
cp "$ROOT/work/vosk/aar/jni/armeabi-v7a/libvosk.so" "$FOREIGN/lib/armeabi-v7a/"
cp "$ROOT/work/jna/aar/jni/arm64-v8a/libjnidispatch.so" "$FOREIGN/lib/arm64-v8a/"
cp "$ROOT/work/jna/aar/jni/armeabi-v7a/libjnidispatch.so" "$FOREIGN/lib/armeabi-v7a/"

echo "== 1/7 resources + assets + native libs"
# -0: model binaries and .so must be STORED (uncompressed) for Android to mmap them
aapt package -f -m -J gen -M AndroidManifest.xml -S res -A assets \
  -0 so -0 mdl -0 fst -0 int -0 conf -0 stats -0 dubm -0 ie -0 dat \
  -I "$SDK" -F build/base.apk
(cd "$FOREIGN" && zip -q -r "$ROOT/apk/build/base.apk" lib classes)

echo "== 2/7 javac (source/target 8 — d8 cannot read class 55+)"
# aapt -m -J gen emits the real R.java with exact resource IDs from res/.
# (Do NOT hand-write R.java here; aapt assigns ids by its own order.)
"$J11/javac" -source 8 -target 8 -Xlint:-options -bootclasspath "$SDK" \
  -cp "$FOREIGN/classes" -d build/classes $(find src gen -name '*.java')

echo "== 3/7 dex (app + vosk + jna)"
# Build a single flat list of ALL .class inputs (app + vosk + jna).
# Do NOT use a pipe/while subshell here: array writes in a subshell are lost.
: > build/classlist.txt
find build/classes -name '*.class' >> build/classlist.txt
find "$FOREIGN/classes" -name '*.class' >> build/classlist.txt
mapfile -t CLASSES < build/classlist.txt
echo "   class inputs: ${#CLASSES[@]}"
"$J11/java" -cp "$D8" com.android.tools.r8.D8 --min-api 24 --lib "$SDK" \
  --output out/dex "${CLASSES[@]}"

echo "== 4/7 inject classes.dex"
cp build/base.apk build/unsigned.apk
(cd out/dex && aapt add "$ROOT/apk/build/unsigned.apk" classes.dex >/dev/null)

echo "== 5/7 align (4-byte; .so pages already aligned by -0)"
zipalign -f -p 4 build/unsigned.apk build/aligned.apk

echo "== 6/7 sign"
apksigner sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass pass:$PASS \
  --out "$OUT" build/aligned.apk
apksigner verify "$OUT" && echo SIGN-OK

echo "== 7/7 report"
aapt dump badging "$OUT" | grep -E '^package|application-label|sdkVersion|targetSdk' | head -6
echo "--- native libs in APK ---"
unzip -l "$OUT" | grep -E 'lib/.*\.so' | head -8
echo "--- model files in APK ---"
unzip -l "$OUT" | grep -c 'assets/model/'
ls -lh "$OUT"
echo APK-BUILD-OK
