# MathKey

Mathematics + English Android keyboard with **on-device** speech-to-text and grammar checking.

**Prebuilt APK:** [`app/deliver/MathKey-v1.0.apk`](app/deliver/MathKey-v1.0.apk) (74 MB, signature verified, install directly on Android 7.0+ arm64/armeabi-v7a).

## Features

- **MATH layout** — variables `x y z a b c f g`, functions `sin cos tan log ln`, constants `π θ e`, operators `^ √ ∫ ∑ ∞ ≠ ≤ ≥ ± ×`, Greek `α β γ λ μ σ Δ ∂`, digits and brackets.
- **EN layout** — full QWERTY with shift, digits, punctuation.
- **Offline speech-to-text** — Vosk `vosk-model-small-en-us-0.15` bundled inside the APK; microphone audio is decoded entirely on device. No network permission, no cloud API.
- **Offline grammar check** — rule engine fixing typos (`teh→the`, `recieve→receive`), subject–verb agreement (`he are→he is`), `a/an`, repeated words, punctuation/spacing, sentence capitals. It detects math syntax and avoids corrupting variables (`x` stays `x`).
- **FIX** button checks the clipboard (or current input field); **APPLY** replaces the corrected text.

## Install

1. Install `MathKey-v1.0.apk`.
2. Open the app → **ENABLE KEYBOARD** → switch MathKey on.
3. **CHOOSE INPUT METHOD** → select MathKey.
4. Open any text field; use `MATH`/`EN` to switch layouts, `MIC` for voice, `FIX` for grammar.

Microphone permission is requested by an in-IME dialog that links to system settings (IMEs cannot use the runtime permission dialog directly).

## Build from source

The build uses the minimal `aapt + javac(8) + d8 + zipalign + apksigner` toolchain — no Gradle, no Android Studio.

Prerequisites on the host: `aapt`, `aapt2`, `zipalign`, `apksigner`, JDK 11 at `/usr/lib/jvm/java-11-openjdk-arm64`, `android.jar` (API 34), `d8.jar`, and a signing keystore. Paths are configured at the top of [`app/build.sh`](app/build.sh).

Download the two dependencies (not committed to keep the repo small):

```bash
mkdir -p work/vosk/aar work/jna/aar
curl -sL -o work/vosk.aar https://repo1.maven.org/maven2/com/alphacephei/vosk-android/0.3.47/vosk-android-0.3.47.aar
curl -sL -o work/jna.aar  https://repo1.maven.org/maven2/net/java/dev/jna/jna/5.13.0/jna-5.13.0.aar
curl -sL -o work/model.zip https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip
# unpack AARs into work/vosk/aar and work/jna/aar (classes.jar -> classes/, jni/*.so -> jni/),
# unpack model.zip contents into app/assets/model/
cd app && ./build.sh
```

## Tests

Grammar engine unit test (pure Java, no Android needed):

```bash
javac -d /tmp/mkclasses app/src/com/hufung/mathkeyboard/Grammar.java app/test/GrammarTest.java
java -cp /tmp/mkclasses GrammarTest   # 11 pass / 0 fail
```

The APK also ships a `SelfTestActivity` that extracts the model, loads Vosk, feeds a waveform into the recognizer, and writes a `selftest.txt` report — verified on device with `MODEL LOAD OK / RECOGNIZER OK / WAVEFORM ACCEPTED / RESULT PASS`.

## Limitations

- The speech model is English-only. Math symbols are typed on the MATH layout; spoken "square root of x" produces English words, not `√x`.
- The grammar engine is rule-based (fast, private), not a neural model.

## Licence

Own project. Vosk and JNA are included under their respective Apache 2.0 licences.
