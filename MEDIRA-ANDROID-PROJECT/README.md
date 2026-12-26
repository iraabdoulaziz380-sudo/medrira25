# MEDIRA — Assistant Médical Intelligent (Android Natif)

**Slogan :** *Votre santé, notre expertise.*  
**Package Android :** `com.medira.app`  
**Stack :** Kotlin · Jetpack Compose · Material 3 · MVVM · Room · CameraX · Google Play Location · SpeechRecognizer / TTS · HTTPS AI Backend · Firebase (optionnel)

---

## Fonctionnalités incluses

1. **Identité & Design MEDIRA** : thème bleu nuit (`#0A1D37`), cyan électrique (`#06B6D4`), turquoise (`#14B8A6`), logo intelligent adaptatif (`@mipmap/ic_launcher` + croix médicale & tracé ECG), accueil épuré centré sur les **Outils de soins et d'intelligence**.
2. **Consultation Médicale IA (Chat multi-tours réel)** :
   - Connexion HTTPS vers le backend MEDIRA (`BuildConfig.DEFAULT_BACKEND_URL`, modifiable dans *Profil & Sécurité*).
   - Historique persistant dans Room (`chat_messages`), bouton **Nouveau**, indicateur de chargement, gestion d'erreurs réelle + bouton **Réessayer**.
   - Couche de sécurité clinique locale (`MedicalSafetyEngine`) détectant les signes d'alerte vitale avant toute réponse IA.
3. **Assistant Vocal Médical** :
   - Reconnaissance vocale Android `SpeechRecognizer` (`fr-FR` / `en-US`) avec permission runtime `RECORD_AUDIO`.
   - Onde sonore animée pendant l'écoute et bouton d'arrêt.
   - Envoi vers l'IA et lecture vocale `TextToSpeech` avec bouton **Stop**.
4. **Caméra CameraX, Galerie & Analyse Multimodale** :
   - Aperçu caméra intégré (`PreviewView`), capture réelle (`ImageCapture`), correction d'orientation EXIF, redimensionnement sécurisé (<= 1024 px).
   - Sélection depuis la galerie, aperçu, boutons **Reprendre** et **Supprimer**.
   - Envoi volontaire vers `/api/medira/analyze-media` pour ordonnances, bilans labo et photos cutanées.
5. **GPS & Structures de Santé Proches** :
   - Détection GPS ponctuelle (`FusedLocationProviderClient` + fallback `LocationManager`).
   - Recherche réelle des hôpitaux, cliniques, médecins et pharmacies proches via OpenStreetMap Overpass API avec calcul de distance exacte (km / m) et ouverture d'itinéraire / appel téléphonique.
6. **Sécurité** :
   - Aucune clé API dans l'APK ni dans le code Android.
   - `network_security_config.xml` imposant strictement HTTPS (`cleartextTrafficPermitted="false"`).
   - Code source complet du serveur proxy sécurisé inclus dans `backend/`.

---

## Structure du projet

- `app/` : Application Android Kotlin + Jetpack Compose
- `gradle/wrapper/` : Gradle Wrapper 8.10.2 complet (`gradle-wrapper.jar` inclus)
- `setup-termux.sh` : Préparation automatique JDK 17, `aapt2` ARM64 et Android SDK 35 sous Termux
- `build.sh` : Script de compilation (`./build.sh debug` / `./build.sh release` / `./build.sh clean`)
- `TERMUX_GUIDE.md` : Guide détaillé pour compiler sur téléphone Android
- `backend/` : Serveur Node.js/Express autonome prêt à déployer (Render, Railway, Cloud Run)
