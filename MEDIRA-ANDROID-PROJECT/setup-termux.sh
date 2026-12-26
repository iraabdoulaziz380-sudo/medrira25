#!/data/data/com.termux/files/usr/bin/bash
set -e

echo "=================================================="
echo "  MEDIRA Android - Initialisation Termux / Linux  "
echo "=================================================="

ARCH="$(uname -m)"
IS_TERMUX=false
if [ -d "/data/data/com.termux/files/usr" ] || command -v pkg >/dev/null 2>&1; then
  IS_TERMUX=true
fi

echo "Architecture détectée : $ARCH | Termux : $IS_TERMUX"

if [ "$IS_TERMUX" = true ]; then
  echo "[1/5] Mise à jour des paquets Termux et installation JDK (17/21) + aapt2..."
  pkg update -y
  pkg install -y wget unzip curl || true
  pkg install -y aapt2 || echo "Avertissement : aapt2 non installé automatiquement."
  if ! command -v java >/dev/null 2>&1; then
    pkg install -y openjdk-17 || pkg install -y openjdk-21 || {
      echo "ERREUR : Impossible d'installer openjdk-17 ou openjdk-21. Essayez : termux-change-repo"
      exit 1
    }
  fi
else
  echo "[1/5] Vérification des outils système (Java 17+, curl, unzip)..."
  for cmd in java curl unzip; do
    if ! command -v "$cmd" >/dev/null 2>&1; then
      echo "ERREUR : '$cmd' est manquant. Installez OpenJDK 17/21, curl et unzip."
      exit 1
    fi
  done
fi

echo "[2/5] Vérification de Java..."
if ! command -v java >/dev/null 2>&1; then
  echo "ERREUR : Java introuvable. Dans Termux : pkg install openjdk-21"
  exit 1
fi
java -version

echo "[3/5] Configuration du SDK Android (API 34)..."
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
mkdir -p "$ANDROID_HOME/cmdline-tools"

if [ ! -f "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "Téléchargement des Android Command Line Tools..."
  TMP_ZIP="$HOME/cmdline-tools-tmp.zip"
  curl -fL "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o "$TMP_ZIP"
  rm -rf "$ANDROID_HOME/cmdline-tools/tmp_extract"
  mkdir -p "$ANDROID_HOME/cmdline-tools/tmp_extract"
  unzip -q "$TMP_ZIP" -d "$ANDROID_HOME/cmdline-tools/tmp_extract"
  rm -rf "$ANDROID_HOME/cmdline-tools/latest"
  mv "$ANDROID_HOME/cmdline-tools/tmp_extract/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rm -rf "$ANDROID_HOME/cmdline-tools/tmp_extract" "$TMP_ZIP"
fi

export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

echo "[4/5] Acceptation des licences et installation des composants Android 34..."
yes | sdkmanager --sdk_root="$ANDROID_HOME" --licenses >/dev/null 2>&1 || true
sdkmanager --sdk_root="$ANDROID_HOME" \
  "platform-tools" \
  "platforms;android-34" \
  "build-tools;34.0.0"

if [ ! -f "$ANDROID_HOME/platforms/android-34/android.jar" ]; then
  echo "ERREUR : android-34/android.jar absent ou téléchargement incomplet. Relancez ./setup-termux.sh."
  exit 1
fi

echo "[5/5] Génération de local.properties et permissions d'exécution..."
printf "sdk.dir=%s\n" "$ANDROID_HOME" > local.properties
chmod +x gradlew build.sh setup-termux.sh

if [ -f "$HOME/.bashrc" ] && ! grep -q "ANDROID_HOME=" "$HOME/.bashrc"; then
  {
    echo ""
    echo "# MEDIRA Android SDK"
    echo "export ANDROID_HOME=\"$ANDROID_HOME\""
    echo "export ANDROID_SDK_ROOT=\"$ANDROID_HOME\""
    echo "export PATH=\"\$ANDROID_HOME/cmdline-tools/latest/bin:\$ANDROID_HOME/platform-tools:\$PATH\""
  } >> "$HOME/.bashrc"
fi

echo ""
echo "Configuration terminée !"
echo "Prochaine étape : lancez ./build.sh debug"
if [ "$ARCH" = "aarch64" ] || [ "$ARCH" = "arm64" ]; then
  if ! command -v aapt2 >/dev/null 2>&1; then
    echo "NOTE ARM64 : installez 'pkg install aapt2' dans Termux pour éviter une erreur d'exécution x86_64."
  fi
fi
