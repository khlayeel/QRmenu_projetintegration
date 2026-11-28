# API QR Menu : Spring Boot (remplace FastAPI)

Même contrat que l'ancienne API (mêmes URL, mêmes JSON, mêmes codes HTTP, **même port 8000**) :
le client React (`../frontend`) et l'application Kotlin (`../../QrMenuWaiter`) ne changent pas.

## Lancer

Prérequis : **JDK 17 ou plus**. Deux façons :

1. **IntelliJ IDEA** : *Open* → ce dossier (`backend-springboot`) → attendre le téléchargement Maven → clic droit sur
   `src/main/java/com/example/qrmenu/QrMenuApplication.java` → *Run*.
2. **Terminal** (Maven installé), dans ce dossier :
   ```
   mvn spring-boot:run
   ```

Au premier lancement, la console affiche les comptes et **un lien par table** (à mettre dans les QR codes).
Test rapide : http://localhost:8000/health doit répondre `{"ok":true}`.

> Arrêtez l'ancienne API FastAPI avant : il ne doit y avoir **qu'un seul** serveur sur le port 8000.

## Comptes de démonstration (créés au premier lancement)

| Rôle | Email | Mot de passe |
|---|---|---|
| Super admin | admin@qrmenu.local | ChangeMe123! |
| Gérant du café | admin@bahri.local | Admin1234! |
| Serveur (tables 1-4) | serveur@bahri.local | Serveur1234! |
| Serveur (tables 5-8) | sana@bahri.local | Serveur1234! |

## Base de données (H2)

Fichier `data/qrmenu.mv.db`, créé automatiquement. Pour repartir de zéro : arrêter l'API, supprimer le dossier `data/`, relancer.
Console web : http://localhost:8000/h2-console (JDBC URL `jdbc:h2:file:./data/qrmenu`, utilisateur `sa`, mot de passe vide).

## Vérifier la compatibilité avec l'ancienne API (13 tests)

API lancée sur une base neuve (dossier `data/` supprimé), dans un autre terminal, dans ce dossier :
```
pip install pytest httpx
python -m pytest tests/test_contract.py -v
```
Ce sont les tests de l'ancienne API, joués en HTTP. S'ils passent, l'application Kotlin et le client React ne verront pas la différence.

## Architecture (même organisation que StudyLab)

```
src/main/java/com/example/qrmenu/
  QrMenuApplication.java        démarrage
  controller/                   routes HTTP seulement (appellent un service)
    AuthController              /auth/login, /auth/register, /auth/me
    PublicController            /cafes/{slug}/menu, /tables/{token}, /orders   (sans connexion, client)
    CatalogController           /admin/cafe, /categories, /products, /upload   (gérant)
    TableController             /admin/tables, /admin/staff                    (gérant)
    OrderController             /orders, /orders/{id}/status                   (serveur, gérant)
    SuperAdminController        /superadmin/...
  service/                      logique métier (règles, vérifications, statuts)
  repository/                   accès à la base (JpaRepository)
  model/                        entités JPA : Cafe, User, Category, Product, CafeTable, CustomerOrder, OrderItem
  dto/                          formes JSON (requêtes validées, réponses)
  security/                     JwtService (jeton), JwtInterceptor (vigile), CafeScope (isolation entre cafés)
  config/                       WebConfig (intercepteur, CORS, images), PasswordConfig (BCrypt), DataInitializer (données de départ)
  exception/                    GlobalExceptionHandler : toutes les erreurs au format {"detail": "..."}
```

## Équivalences avec l'ancienne API FastAPI

| FastAPI | Spring Boot |
|---|---|
| `routers/*.py` | `controller/*Controller.java` |
| logique dans les routers | `service/*Service.java` |
| `models.py` (SQLAlchemy) | `model/*.java` (JPA) |
| `schemas.py` (Pydantic) | `dto/*Dtos.java` + annotations de validation |
| `security.py` (`current_user`, `require_roles`) | `JwtService` + `JwtInterceptor` |
| `HTTPException(404, "...")` | `throw new ApiException(HttpStatus.NOT_FOUND, "...")` |
| `seed.py` + démarrage dans `main.py` | `DataInitializer` |
| `.env` (`SECRET_KEY`, `CLIENT_URL`...) | variables d'environnement de mêmes noms (`application.properties`) |

## Pièges du contrat (déjà traités, à connaître pour l'oral)

* La connexion se fait en **formulaire** (`username` = email, `password`), pas en JSON : c'est ce qu'envoie l'application Kotlin. Le JSON `{"email","password"}` est aussi accepté (Postman).
* Les erreurs sont `{"detail": "..."}` (et non `{"message": ...}`) : c'est la clé que lit `BaseRepository.kt`.
* Les requêtes utilisent `snake_case` (`category_id`, `waiter_id`, `is_active`, `table_token`) et les réponses `camelCase` (`categoryId`, `qrUrl`...) : annotations `@JsonProperty` champ par champ.
* Statuts de commande : `new`, `accepted`, `preparing`, `ready`, `done`, `cancelled`. Rôles : `super_admin`, `cafe_admin`, `waiter`.
* Une table : le jeton du QR code ne change jamais (renuméroter ne casse pas le QR imprimé).
