# Compiler et installer MEDIRA avec GitHub (sur ordinateur)

Cette méthode est **la plus simple et la plus fiable** : votre ordinateur envoie le code sur **GitHub**, puis **GitHub Actions** compile automatiquement le fichier `app-debug.apk` dans le cloud (sans installer Android Studio ni Termux).

---

## Étape 1 — Télécharger et extraire le projet sur l'ordinateur

1. Téléchargez `MEDIRA-ANDROID-PROJECT.zip` depuis l'application web MEDIRA (onglet **Profil → Paramètres**).
2. Faites un clic droit sur le fichier ZIP puis **Extraire tout...**.
3. Ouvrez le dossier `MEDIRA-ANDROID-PROJECT` : vous devez y voir `app/`, `gradle/`, `gradlew`, `build.gradle.kts`, `settings.gradle.kts`, `.github/`, `.gitignore`, etc.

---

## Étape 2 — Créer un dépôt GitHub

1. Connectez-vous sur **https://github.com** (ou créez un compte gratuit).
2. Cliquez sur **+** (en haut à droite) → **New repository**.
3. Remplissez :
   - **Repository name** : `medira-android`
   - Visibilité : **Private** (recommandé) ou **Public**.
   - **Ne cochez pas** *Add a README file* ni *.gitignore*.
4. Cliquez sur **Create repository**.

---

## Étape 3 — Envoyer le projet sur GitHub (avec Git)

Ouvrez un terminal (**Git Bash** sous Windows, ou **Terminal** sous macOS/Linux) **à l'intérieur du dossier `MEDIRA-ANDROID-PROJECT`** :

```bash
git init
git add .
git commit -m "Initial commit MEDIRA Android"
git branch -M main
git remote add origin https://github.com/VOTRE_PSEUDO/medira-android.git
git push -u origin main
```

*(Remplacez `VOTRE_PSEUDO` par votre vrai nom d'utilisateur GitHub.)*

> **Important :** le dossier `.github/workflows/build-apk.yml` doit être envoyé à la racine du dépôt. L'envoi via `git` (ci-dessus) ou **GitHub Desktop** est recommandé, car le glisser-déposer dans le navigateur ignore parfois les dossiers cachés commençant par un point (`.github`).

---

## Étape 4 — Lancer la compilation automatique & télécharger l'APK

1. Sur la page de votre dépôt GitHub, cliquez sur l'onglet **Actions**.
2. Vous verrez le workflow **Build MEDIRA Android APK** en cours (icône jaune qui tourne — environ **4 à 8 minutes**).
3. Attendez la coche verte ✅, puis cliquez sur le nom de l'exécution.
4. En bas de la page, dans la section **Artifacts**, cliquez sur **`MEDIRA-debug-apk`** pour télécharger le ZIP contenant l'APK.
5. Décompressez ce ZIP : vous obtenez **`app-debug.apk`** (vous pouvez le renommer en `MEDIRA.apk`).

---

## Étape 5 — Installer sur votre téléphone Android (TECNO)

1. Transférez `app-debug.apk` sur votre téléphone (câble USB, WhatsApp vers vous-même, Telegram Messages enregistrés, ou Google Drive).
2. Touchez le fichier **`app-debug.apk`** sur le téléphone.
3. Si Android affiche un avertissement de sécurité, activez **Autoriser l'installation depuis cette source**, puis validez **Installer**.

---

## (Optionnel) Compiler en local dans Android Studio

Si vous souhaitez aussi ouvrir et modifier l'app sur votre ordinateur :
1. Installez **Android Studio** (https://developer.android.com/studio).
2. Cliquez sur **Open** → sélectionnez le dossier `MEDIRA-ANDROID-PROJECT`.
3. Laissez Gradle synchroniser, puis menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
