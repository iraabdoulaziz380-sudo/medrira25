# Guide complet de compilation MEDIRA sur téléphone Android avec Termux

Ce guide explique étape par étape comment compiler votre application native **MEDIRA** (`app-debug.apk`) directement depuis votre téléphone Android (ex. TECNO), sans PC ni Android Studio.

---

## Prérequis matériels & logiciels

- Téléphone Android 8.0+ (ARM64 recommandé, au moins **4 Go de RAM** et **4 Go d'espace libre**).
- Connexion Internet stable (premier téléchargement SDK + dépendances Gradle ≈ 900 Mo à 1,4 Go).
- **Termux installé depuis F-Droid** (la version Google Play Store est obsolète et ne doit pas être utilisée).

---

## Étape 1 — Installer et préparer Termux

1. Installez **Termux** depuis `f-droid.org`.
2. Ouvrez Termux et autorisez l'accès au dossier Téléchargements :

```bash
termux-setup-storage
```

Acceptez la demande d'autorisation à l'écran.

---

## Étape 2 — Extraire le projet `MEDIRA-ANDROID-PROJECT.zip`

Si vous avez téléchargé `MEDIRA-ANDROID-PROJECT.zip` dans votre dossier Téléchargements (`Download`) :

```bash
pkg update -y && pkg install -y unzip
mkdir -p ~/projects
unzip ~/storage/downloads/MEDIRA-ANDROID-PROJECT.zip -d ~/projects
cd ~/projects/MEDIRA-ANDROID-PROJECT
```

---

## Étape 3 — Configurer Java 17/21, `aapt2` et le SDK Android 34

Exécutez le script d'initialisation fourni :

```bash
chmod +x setup-termux.sh build.sh gradlew
./setup-termux.sh
```

Ce script va :
1. Installer `openjdk-17` (ou `openjdk-21`), `wget`, `unzip`, `curl` et **`aapt2`** (indispensable sur processeur ARM64 de téléphone).
2. Télécharger Android SDK Command Line Tools.
3. Installer Android `platform-tools`, `platforms;android-34` et `build-tools;34.0.0`.
4. Créer automatiquement `local.properties` adapté à votre téléphone.

---

## Étape 4 — Compiler l'application Android (`app-debug.apk`)

Lancez simplement :

```bash
./build.sh debug
```

Le premier build peut durer **5 à 15 minutes** selon votre connexion et votre téléphone, car Gradle télécharge Jetpack Compose, CameraX, Room, Play Services Location et Firebase.

Une fois terminé avec succès, le fichier APK est généré ici :

```
app/build/outputs/apk/debug/app-debug.apk
```

---

## Étape 5 — Installer l'APK sur votre téléphone TECNO / Android

Copiez l'APK dans votre dossier Téléchargements :

```bash
cp app/build/outputs/apk/debug/app-debug.apk ~/storage/downloads/MEDIRA.apk
```

Puis :
1. Ouvrez le gestionnaire de fichiers de votre téléphone -> dossier **Download / Téléchargements**.
2. Touchez **`MEDIRA.apk`**.
3. Autorisez l'installation depuis cette source si Android le demande, puis validez **Installer**.

---

## (Optionnel) Activer Firebase Auth & Cloud Firestore

Le projet compile **sans** `google-services.json` (le stockage local Room, le chat IA HTTPS, la voix, CameraX et le GPS fonctionnent immédiatement).  
Si vous souhaitez connecter votre propre projet Firebase pour la synchronisation cloud :
1. Placez votre fichier `google-services.json` dans `MEDIRA-ANDROID-PROJECT/app/google-services.json`.
2. Relancez `./build.sh debug`.

---

## Résolution des problèmes courants dans Termux

### 1. Gradle s'arrête ou affiche `OutOfMemoryError` / processus tué
Votre téléphone manque temporairement de RAM. Fermez les autres applications puis réduisez la mémoire Gradle dans `gradle.properties` :
```properties
org.gradle.jvmargs=-Xmx1024m -Dfile.encoding=UTF-8
```
Puis relancez :
```bash
./gradlew assembleDebug --no-daemon --max-workers=1 -Pandroid.aapt2FromMavenOverride=$(command -v aapt2)
```

### 2. Erreur `AAPT2 aapt2-... Daemon startup failed` / `Exec format error`
Sur ARM64, Gradle essaie parfois d'exécuter l'outil x86_64. Assurez-vous d'avoir installé `pkg install aapt2` et utilisez `./build.sh debug` qui injecte automatiquement `-Pandroid.aapt2FromMavenOverride=$(command -v aapt2)`.

### 3. Nettoyer et recompiler
```bash
./build.sh clean
./build.sh debug
```
