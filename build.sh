#!/bin/zsh
set -euo pipefail
cd "$(dirname "$0")"

SDK="$HOME/Library/Android/sdk"
BT="$SDK/build-tools/36.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
KS="$HOME/.android/debug.keystore"

build_one() {
  local src_manifest="$1" res_dir="$2" java_root="$3" work="$4" out="$5"
  rm -rf "$work"
  mkdir -p "$work/classes" "$work/dex"
  local link_args=(link -o "$work/unsigned.apk" -I "$ANDROID_JAR" --manifest "$src_manifest" --min-sdk-version 26 --target-sdk-version 34)
  if [[ -d "$res_dir" ]]; then
    "$BT/aapt2" compile --dir "$res_dir" -o "$work/res.zip"
    link_args+=("$work/res.zip")
  fi
  "$BT/aapt2" "${link_args[@]}"

  local sources=()
  while IFS= read -r f; do sources+=("$f"); done < <(find "$java_root" -name '*.java' | sort)
  javac -encoding UTF-8 --release 8 -Xlint:-options -cp "$ANDROID_JAR" -d "$work/classes" "${sources[@]}"
  local classes=()
  while IFS= read -r f; do classes+=("$f"); done < <(find "$work/classes" -name '*.class' | sort)
  "$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$work/dex" "${classes[@]}"

  python3 - "$work/unsigned.apk" "$work/dex/classes.dex" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1], 'a', compression=zipfile.ZIP_STORED) as z:
    z.write(sys.argv[2], 'classes.dex')
PY

  "$BT/zipalign" -f 4 "$work/unsigned.apk" "$work/aligned.apk"
  "$BT/apksigner" sign --ks "$KS" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$out" "$work/aligned.apk"
  "$BT/apksigner" verify --verbose "$out"
  "$BT/zipalign" -c 4 "$out"
}

mkdir -p deliverables
build_one "src/AndroidManifest.xml" "res" "src" "build/app" "$PWD/deliverables/doubao-phone-1.0.0.apk"
"$BT/aapt" dump badging deliverables/doubao-phone-1.0.0.apk | head -6
ls -lh deliverables/doubao-phone-1.0.0.apk
