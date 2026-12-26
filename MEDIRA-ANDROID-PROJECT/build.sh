#!/usr/bin/env bash
set -e

MODE="${1:-debug}"
ARCH="$(uname -m)"

echo "============================================"
echo "  MEDIRA Android Build ($MODE) [$ARCH]"
echo "============================================"

if ! command -v java >/dev/null 2>&1; then
  echo "ERREUR : Java JDK 17/21 requis. Exécutez : pkg install -y openjdk-21 aapt2 && ./setup-termux.sh"
  exit 1
fi

if [ ! -f "gradle/wrapper/gradle-wrapper.jar" ]; then
  echo "ERREUR : gradle/wrapper/gradle-wrapper.jar est introuvable."
  exit 1
fi

export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

if [ ! -f "$ANDROID_HOME/platforms/android-34/android.jar" ]; then
  echo "ERREUR : $ANDROID_HOME/platforms/android-34/android.jar est introuvable ou incomplet."
  echo "Exécutez d'abord : ./setup-termux.sh"
  exit 1
fi

if [ ! -f "local.properties" ]; then
  printf "sdk.dir=%s\n" "$ANDROID_HOME" > local.properties
  echo "local.properties généré automatiquement -> $ANDROID_HOME"
fi

GRADLE_FLAGS="--no-daemon --max-workers=2"

# On Termux ARM64 phones, Maven's x86_64 aapt2 binary cannot run directly.
if [ "$ARCH" = "aarch64" ] || [ "$ARCH" = "arm64" ] || [ -d "/data/data/com.termux/files/usr" ]; then
  if command -v aapt2 >/dev/null 2>&1; then
    AAPT2_BIN="$(command -v aapt2)"
    echo "Utilisation de aapt2 natif ARM64 : $AAPT2_BIN"
    GRADLE_FLAGS="$GRADLE_FLAGS -Pandroid.aapt2FromMavenOverride=$AAPT2_BIN"
  else
    echo "ATTENTION : binaire 'aapt2' natif absent. Sur téléphone ARM64, installez-le avec : pkg install aapt2"
  fi
fi

chmod +x gradlew

case "$MODE" in
  clean)
    ./gradlew clean $GRADLE_FLAGS
    echo "Nettoyage terminé."
    ;;
  check)
    ./gradlew tasks $GRADLE_FLAGS
    ;;
  release)
    ./gradlew assembleRelease $GRADLE_FLAGS
    APK_PATH="app/build/outputs/apk/release/app-release-unsigned.apk"
    [ -f "app/build/outputs/apk/release/app-release.apk" ] && APK_PATH="app/build/outputs/apk/release/app-release.apk"
    echo "Build Release terminé : $APK_PATH"
    ;;
  debug|*)
    ./gradlew assembleDebug $GRADLE_FLAGS
    APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
    if [ -f "$APK_PATH" ]; then
      echo ""
      echo "SUCCÈS ! APK prêt à installer :"
      echo "  $(pwd)/$APK_PATH"
      echo ""
      echo "Pour copier dans Téléchargements (Termux) :"
      echo "  cp $APK_PATH ~/storage/downloads/MEDIRA-debug.apk"
    fi
    ;;
esac
