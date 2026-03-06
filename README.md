# PharmaLink — Backend

PharmaLink est une app web et mobile conçue pour faciliter l'accès aux médicaments dans les pharmacies. Face aux difficultés rencontrées par de nombreux patients pour trouver leurs traitements, PharmaLink met en relation les patients avec les pharmacies proches qui ont les médicaments disponibles, en temps réel.

Ce Repo contient le backend de la plateforme, développé avec Spring Boot. Il expose l'API REST consommée par l'application Angular et l'application Flutter, gère l'ensemble de la logique métier, et coordonne les échanges avec le microservice OCR pour le traitement des ordonnances.

---

## Stack technique

- **Framework** : Spring Boot 3.x
- **Langage** : Java 17
- **Sécurité** : Spring Security + JWT
- **Base de données** : MySQL 8
- **ORM** : Spring Data JPA / Hibernate
- **Build** : Maven
- **Documentation API** : Springdoc OpenAPI (Swagger UI)
- **Tâches planifiées** : Spring Scheduler (expiration automatique des réservations)
- **Notifications** : Firebase Admin SDK (FCM)

---

## Structure du projet

```
src/main/java/com/PharmaLink/
├── auth/            # Authentification, JWT, configuration Spring Security
├── user/            # Gestion des comptes patients et pharmaciens
├── pharmacy/        # Profils pharmacies, horaires, localisation
├── medication/      # Catalogue médicaments, recherche, génériques
├── stock/           # Gestion du stock par pharmacie
├── reservation/     # Cycle de vie des réservations
├── notification/    # Envoi de notifications FCM
├── ocr/             # Intégration avec le microservice OCR
├── geolocation/     # Requêtes spatiales et filtrage par rayon
├── admin/           # Administration et configuration système
└── shared/          # Utilitaires communs, gestion des exceptions
```

---

## Modules

### Authentification et gestion des comptes

Gère les accès pour quatre types d'acteurs : Patient, Pharmacien, Assistant et Admin.

- Authentification stateless par JWT
- Contrôle d'accès par rôle via les annotations Spring Security
- L'inscription d'un pharmacien passe par une validation admin avant activation du compte
- Gestion des profils : patient et pharmacie

### Recherche de médicaments

La recherche est accessible aux patients et au personnel de pharmacie, avec un comportement légèrement différent selon le rôle.

- Recherche par nom commercial ou DCI (principe actif)
- Endpoint d'autocomplétion pour les suggestions en temps réel
- Mise en cache des recherches fréquentes
- Validation des saisies
- Suggestions d'équivalents génériques retournées uniquement pour les patients

### Gestion de la pharmacie et du stock

Expose les endpoints utilisés par l'application web.

- CRUD du profil pharmacie : nom, adresse, coordonnées GPS, horaires
- Gestion du stock par pharmacie : ajout, mise à jour des quantités, suppression
- La disponibilité du stock est ce qui est exposé aux patients lors des recherches

### Géolocalisation et recherche

Quand un patient cherche un médicament, la requête est croisée avec ses coordonnées GPS pour ne retourner que les pharmacies dans le rayon configuré qui ont l'article en stock.

- Calcul de distance par formule de Haversine
- Rayon de recherche configurable (défini par l'admin)
- Nombre maximum de résultats configurable

### Gestion des réservations

Gère le cycle de vie complet d'une réservation, de la création jusqu'à la clôture.

**Statuts de réservation**

| Statut | Description |
|---|---|
| `EN_ATTENTE` | Créée par le patient, en attente de réponse de la pharmacie |
| `CONFIRMEE` | Acceptée par la pharmacie |
| `RECUPEREE` | Médicament récupéré par le patient |
| `REFUSEE` | Refusée par la pharmacie |
| `ANNULEE` | Annulée par le patient |
| `EXPIREE` | Délai de récupération dépassé sans passage du patient |

Une tâche planifiée fait passer automatiquement les réservations confirmées au statut `EXPIREE` lorsque la deadline est atteinte.

### Notifications

Les notifications FCM sont envoyées aux moments clés du cycle de réservation.

- La pharmacie est notifiée à chaque nouvelle réservation
- Le patient est notifié quand sa réservation est confirmée ou refusée
- Le patient est notifié quand une réservation expire ou est annulée

Le backend résout le token FCM du destinataire avant chaque envoi.

### Intégration OCR

Le backend sert d'intermédiaire entre l'application mobile et le microservice Python. Quand un patient soumet une image d'ordonnance :

1. L'image est reçue depuis l'application mobile
2. Elle est transmise au microservice OCR
3. La liste de médicaments extraite est reçue en retour
4. Chaque nom est validé contre la base de médicaments
5. La liste validée est renvoyée au client, prête pour la recherche et la réservation

### Administration

Endpoints réservés au rôle Admin.

- Lister, approuver ou rejeter les inscriptions de pharmacies en attente
- Gérer les comptes patients et pharmaciens
- Configurer les paramètres système : rayon de recherche min/max, limite de résultats
- Accéder aux statistiques agrégées pour le tableau de bord

---

## Installation

### Prérequis

- Java 17+
- Maven 3.8+
- MySQL 8+

### Base de données

```sql
CREATE DATABASE PharmaLink CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Configuration

Copier `src/main/resources/application.example.properties` en `application.properties` et renseigner :

```properties
# Base de données
spring.datasource.url=jdbc:mysql://localhost:3306/PharmaLink
spring.datasource.username=votre_utilisateur
spring.datasource.password=votre_mot_de_passe

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# JWT
jwt.secret=votre_clé_secrète_minimum_256_bits
jwt.expiration.ms=86400000

# Microservice OCR
ocr.service.url=http://localhost:5000

# Firebase
firebase.credentials.path=classpath:firebase-service-account.json
```

Placer le fichier JSON du compte de service Firebase dans `src/main/resources/`.

### Lancement

```bash
mvn spring-boot:run
```

L'API sera disponible sur `http://localhost:8080`.

### Documentation API

Swagger UI accessible sur :

```
http://localhost:8080/swagger-ui.html
```

### Tests

```bash
mvn test
```

---

## Sécurité

- Tous les endpoints sauf `/api/auth/**` requièrent un JWT valide dans le header `Authorization: Bearer <token>`
- Les vérifications de rôle sont appliquées au niveau de la couche service
- Les images d'ordonnances transmises au microservice OCR ne sont pas conservées après traitement
- Les informations personnelles visibles sur une ordonnance (patient, médecin) sont supprimées avant toute persistance

---

## Repos associés

- **[Medfinder-frontend](https://github.com/ChadhaCap/MedFinder_Frontend)** — Application web Angular et application mobile Flutter
- **[Medfinder-ai](https://github.com/ChadhaCap/MedFinder_AI)** — Microservice de lecture d'ordonnances (Python, OpenCV, PaddleOCR)

