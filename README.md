# PharmaLink Backend

Backend Spring Boot de la plateforme PharmaLink.

PharmaLink aide les patients à rechercher des medicaments, consulter des pharmacies, envoyer des ordonnances, creer des reservations et suivre leurs notifications. Le backend centralise la logique metier, l'authentification, les controles d'acces, la persistence des donnees et l'integration avec le microservice OCR.

## Sommaire

- [Vue d'ensemble](#vue-densemble)
- [Fonctionnalites principales](#fonctionnalites-principales)
- [Roles geres](#roles-geres)
- [Architecture fonctionnelle](#architecture-fonctionnelle)
- [Stack technique](#stack-technique)
- [Structure du projet](#structure-du-projet)
- [Demarrage local](#demarrage-local)
- [Configuration](#configuration)
- [Documentation API](#documentation-api)
- [Securite](#securite)
- [Repos associes](#repos-associes)

## Vue d'ensemble

Le projet expose une API REST consommee par le frontend MedFinder. Il couvre notamment :

- l'authentification JWT des utilisateurs
- la gestion des comptes patient, pharmacien, assistant et admin
- la recherche de pharmacies et de medicaments
- la gestion du stock en pharmacie
- le cycle de vie des reservations
- la gestion des ordonnances et leur extraction via OCR
- les notifications applicatives et web push
- les reclamations et certaines statistiques d'administration
- le workflow de demandes d'approvisionnement

## Fonctionnalites principales

### Authentification et comptes

- connexion JWT pour les utilisateurs standard et pour l'administration
- verification d'email et reinitialisation de mot de passe
- activation des comptes pharmacien et assistant
- gestion de profil utilisateur et mise a jour de photo/mot de passe

### Recherche patient

- recherche de pharmacies a partir d'un medicament
- recherche depuis une ordonnance scannee
- consultation des profils pharmacies exposes au frontend
- prise en compte de la localisation patient

### Stock et medicaments

- gestion du stock par pharmacie
- alertes stock et operations CRUD cote personnel
- endpoints d'administration pour le catalogue medicaments

### Reservations et ordonnances

- creation, consultation, mise a jour de statut et suppression des reservations
- upload d'ordonnance en multipart ou en JSON
- recuperation securisee d'image d'ordonnance
- extraction OCR via microservice externe

### Notifications

- boite de notifications applicatives
- marquage lu / non lu
- flux temps reel SSE pour l'interface
- abonnements web push et preferences utilisateur

### Approvisionnements

- creation d'une demande d'approvisionnement par le patient
- consultation et annulation cote patient
- consultation, traitement et suppression cote staff pharmacie
- acces a l'ordonnance associee a une demande
- notifications reliees au cycle de traitement

### Administration

- gestion des comptes utilisateurs
- gestion des pharmacies en attente de validation
- configuration de regles systeme
- consultation d'indicateurs statistiques
- traitement des reclamations

## Roles geres

Le backend distingue les roles suivants :

| Role | Responsabilites principales |
| --- | --- |
| `PATIENT` | recherche, ordonnances, reservations, approvisionnements, notifications |
| `PHARMACIEN` | gestion pharmacie, stock, reservations, assistants, notifications |
| `ASSISTANT` | operations staff selon permissions attribuees |
| `ADMIN` | administration globale, utilisateurs, statistiques, regles systeme |

## Architecture fonctionnelle

L'organisation du code suit une separation claire entre domaine et cas d'usage :

- `domain/` contient les entites, enums et repositories metier
- `features/` contient les controllers, DTO, services et mappers par fonctionnalite
- `security/` centralise JWT, filtres et configuration Spring Security
- `config/` regroupe le chargement de configuration et l'initialisation applicative
- `storage/` sert au stockage local des fichiers applicatifs en environnement local

L'application peut dialoguer avec un microservice OCR externe via HTTP pour l'extraction du contenu d'ordonnances.

## Stack technique

| Technologie | Usage |
| --- | --- |
| Java 17 | langage principal |
| Spring Boot 3.5 | socle applicatif |
| Spring Web | API REST |
| Spring Data JPA | acces aux donnees |
| Spring Security | authentification et autorisation |
| JWT | sessions stateless |
| PostgreSQL | base de donnees |
| Maven | build et gestion des dependances |
| Lombok | reduction du boilerplate |
| Springdoc OpenAPI | documentation Swagger |
| Web Push | notifications navigateur |
| Java HttpClient | integration OCR |

## Structure du projet

```text
src/main/java/pharmalink/app
|-- config/
|-- domain/
|   |-- approvisionnements/
|   |-- comptes/
|   |-- medicaments/
|   |-- notifications/
|   |-- ordonnances/
|   |-- pharmacies/
|   |-- reclamations/
|   |-- reservations/
|   |-- stocks/
|   `-- systemRules/
|-- features/
|   |-- adminUsers/
|   |-- approvisionnements/
|   |-- auth/
|   |-- medicaments/
|   |-- myProfile/
|   |-- notifications/
|   |-- ocr/
|   |-- ordonnances/
|   |-- patientProfile/
|   |-- pharmacy/
|   |-- pharmacyProfile/
|   |-- recherchepharmacies/
|   |-- reclamations/
|   |-- reservations/
|   |-- statistics/
|   |-- stock/
|   `-- systemRules/
`-- security/
```

## Demarrage local

### Prerequis

- Java 17
- Maven 3.9+
- PostgreSQL
- un fichier `.env` a la racine du projet
- le microservice OCR si vous voulez tester l'extraction d'ordonnance

### 1. Creer la base de donnees

Exemple PostgreSQL :

```sql
CREATE DATABASE pharmalink;
```

### 2. Configurer les variables d'environnement

Le projet charge automatiquement les variables depuis `.env` via `DotenvConfig`.

Exemple minimal :

```env
DB_URL=jdbc:postgresql://localhost:5432/pharmalink
DB_USER=postgres
DB_PASS=postgres

JWT_SECRET=change-me-with-a-long-secret
JWT_EXPIRATION=86400000
JWT_TEMP_EXPIRATION=900000
JWT_REMEMBER_EXPIRATION=2592000000

ADMIN_EMAIL=admin@pharmalink.local
ADMIN_PASSWORD=change-me
ADMIN_NOM=Admin
ADMIN_PRENOM=Systeme

JWT_ACTIVATION_EXPIRATION=86400000
FRONTEND_ACTIVATION_URL=http://localhost:4200/auth/activate
FRONTEND_ASSISTANT_ACTIVATION_URL=http://localhost:4200/auth/assistant-activate

MAIL_HOST=localhost
MAIL_PORT=1025
MAIL_USERNAME=
MAIL_PASSWORD=
MAIL_SMTP_AUTH=false
MAIL_SMTP_STARTTLS_ENABLE=false

APP_FRONTEND_VERIFY_URL=http://localhost:8080/api/auth/verify-email
APP_FRONTEND_RESET_PASSWORD_URL=http://localhost:4200/auth/reset-password
APP_MAIL_FROM=no-reply@pharmalink.local
APP_EMAIL_VERIFICATION_EXPIRATION_MINUTES=1440
APP_PASSWORD_RESET_EXPIRATION_MINUTES=30

APP_DEMO_SEED_ENABLED=false
APP_RESERVATIONS_EXPIRATION_FIXED_DELAY_MS=60000

APP_PUSH_ENABLED=false
APP_PUSH_VAPID_PUBLIC_KEY=
APP_PUSH_VAPID_PRIVATE_KEY=
APP_PUSH_VAPID_SUBJECT=mailto:no-reply@pharmalink.local

OCR_SERVICE_URL=http://localhost:5000
```

### 3. Lancer l'application

```bash
./mvnw spring-boot:run
```

Sous Windows PowerShell :

```powershell
.\mvnw.cmd spring-boot:run
```

Par defaut, l'API est disponible sur `http://localhost:8080`.

### 4. Lancer les tests

```bash
./mvnw test
```

## Configuration

Les proprietes principales sont definies dans `src/main/resources/application.properties` et completees par les variables du fichier `.env`.

### Points de configuration utiles

| Cle | Description |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASS` | connexion PostgreSQL |
| `JWT_*` | secret et durees des tokens |
| `ADMIN_*` | compte admin initialise au demarrage |
| `MAIL_*` | configuration SMTP |
| `APP_FRONTEND_*` | URLs frontend pour verification et reset |
| `APP_PUSH_*` | configuration Web Push / VAPID |
| `OCR_SERVICE_URL` | URL du microservice OCR |
| `APP_RESERVATIONS_EXPIRATION_FIXED_DELAY_MS` | frequence du traitement des reservations expirees |

## Documentation API

Swagger UI :

- `http://localhost:8080/swagger-ui.html`
- ou `http://localhost:8080/swagger-ui/index.html`

Documentation OpenAPI :

- `http://localhost:8080/v3/api-docs`

### Groupes d'endpoints importants

| Domaine | Base path |
| --- | --- |
| Authentification | `/api/auth` |
| Administration | `/api/admin` |
| Profil courant | `/api/me/profile` |
| Profil patient | `/api/patient/profile` |
| Recherche pharmacies | `/api/patient/pharmacies` |
| Medicaments | `/api/medications` |
| Stock | `/api/pharmacies/{pharmacieId}/stocks` |
| Reservations | `/api/reservations` |
| Ordonnances patient | `/api/patient/ordonnances` |
| Notifications | `/api/notifications` |
| Web push | `/api/push-subscriptions` |
| Reclamations | `/api/reclamations` |
| Approvisionnements patient | `/api/approvisionnements` |
| Approvisionnements staff | `/api/staff/approvisionnements` |

## Securite

- authentification stateless basee sur JWT
- controle d'acces par role et par endpoint
- endpoints publics limites aux parcours d'inscription, login, activation et reset
- configuration CORS parametrable
- exposition Swagger autorisee pour le developpement

## Repos associes

| Repo | Description |
| --- | --- |
| [MedFinder_Frontend](https://github.com/ChadhaCap/MedFinder_Frontend) | interface Angular consommatrice de l'API |
| [MedFinder_AI](https://github.com/ChadhaCap/MedFinder_AI) | microservice OCR pour l'extraction d'ordonnances |

## Notes

- Le dossier `storage/` est utilise pour les fichiers applicatifs en local et n'est pas versionne.
- Les fichiers locaux de configuration comme `.env` ne doivent pas etre pushes.
- Le README decrit le backend tel qu'il fonctionne actuellement, mais la source de verite reste le code et la documentation Swagger.
