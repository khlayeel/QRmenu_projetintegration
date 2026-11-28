# QR Menu : projet complet (backend Spring Boot)

```
qr-menu/
  backend-springboot/   NOUVELLE API (Spring Boot + H2, port 8000)  <- à lancer
  backend-fastapi-old/  ancienne API FastAPI, gardée en secours (ne pas lancer en même temps : même port)
  frontend/             page client React (inchangée)
QrMenuWaiter/           application Android serveur / gérant (Kotlin, inchangée)
```

* Lancer l'API : voir `qr-menu/backend-springboot/README.md`.
* Page client : `cd qr-menu/frontend`, `npm install`, `npm run dev` (elle vise le port 8000 : rien à changer).
* Application Kotlin : adresse par défaut `http://10.0.2.2:8000/` (émulateur) ; sur téléphone : *Paramètres du serveur* -> `IP_DU_PC:8000`.
* Liens des QR codes : affichés dans la console de l'API au premier lancement.
* Dans `qr-menu/backend-springboot/.env` n'existe pas : les réglages se donnent par variables d'environnement
  (`CLIENT_URL=http://192.168.x.x:5173` pour que les QR codes pointent vers le PC sur le Wi-Fi), voir `application.properties`.

**État de vérification** : le code Spring Boot a été écrit et relu, mais n'a pas pu être compilé ni lancé dans l'environnement où il a été produit
(accès à Maven Central bloqué). Les 13 tests de `backend-springboot/tests/test_contract.py` ont été validés contre l'ancienne API FastAPI
(13/13) ; il reste à les lancer contre la nouvelle. Si Maven ou le lancement signale une erreur, copiez-la : elle se corrige en quelques lignes.
