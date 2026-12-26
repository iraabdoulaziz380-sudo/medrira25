# MEDIRA Backend Proxy (Sécurité API Gemini)

L'application Android **MEDIRA** ne contient aucune clé API Gemini dans l'APK.  
Les requêtes IA passent en HTTPS vers ce serveur proxy Node.js.

## Lancement local ou cloud (Render / Railway / Cloud Run / VPS)

```bash
cd backend
cp .env.example .env
# Ajoutez votre GEMINI_API_KEY dans .env
npm install
npm start
```

## Vérification

Ouvrez `https://votre-domaine/api/health` :
- Doit répondre `{"status":"ok","aiConfigured":true}`

Ensuite, dans l'application Android MEDIRA -> onglet **Profil** -> **Serveur IA HTTPS Sécurisé**, saisissez `https://votre-domaine` et appuyez sur **Enregistrer & Tester**.
