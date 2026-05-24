# Plan D'Implementation OCR Et Flux Scan

## Objectif

Ce document decrit une proposition de mise en oeuvre propre pour :

- brancher reellement le microservice OCR FastAPI au backend Spring Boot ;
- fiabiliser le flux patient "scan / upload d'ordonnance" de bout en bout ;
- eviter la duplication des ordonnances entre le module `ordonnances` et le module `reservations` ;
- conserver l'architecture actuelle autant que possible, avec un refactor minimal mais coherent.

L'idee n'est pas de changer toute l'architecture, mais de remettre en ligne ce qui existe deja :

- le frontend envoie une image au backend ;
- le backend persiste l'ordonnance ;
- le backend appelle le microservice OCR ;
- le backend persiste le resultat OCR sur la meme ordonnance ;
- la reservation reference cette ordonnance existante au lieu d'en recreer une autre.

## Architecture Actuelle

### Frontend

- La page de scan est dediee : `MedFinder_Frontend/src/app/pages/patient/pages/scan`.
- Le frontend appelle deja deux endpoints backend :
  - `POST /api/patient/ordonnances`
  - `POST /api/patient/ordonnances/{id}/extract`
- Le frontend distingue deja deux sources d'ordonnance dans son state :
  - `scanned`
  - `uploaded`

### Backend

- Une feature dediee existe deja : `src/main/java/pharmalink/app/features/ordonnances`.
- Une entite `Ordonnance` existe deja en base.
- L'image est deja sauvegardee sur disque dans `storage/ordonnances/...`.
- Le service `OrdonnanceServiceImpl.extract(...)` est encore un placeholder : il ne contacte pas le microservice OCR.
- La creation de reservation recree actuellement une nouvelle `Ordonnance` a partir de `ordonnanceImageUrl`, ce qui duplique la donnee.

### Microservice OCR

- Le microservice OCR est bien expose via FastAPI.
- Son endpoint principal est `POST /ocr/extract`.
- Il est stateless du point de vue metier.
- La reponse publique envoyee au backend est maintenant simplifiee a :
  - `medications: [{ name, dosage }]`
- Les metriques, traces techniques, matching detaille et informations de debug restent internes au microservice.
- Il effectue deja :
  - reception de l'image ;
  - preprocessing ;
  - appel provider LLM/VLM ;
  - normalisation du resultat ;
  - production d'une liste finale simple prete a etre exploitee par le backend.

## Principes A Respecter

### 1. Une ordonnance doit avoir un cycle de vie unique

Une image d'ordonnance uploadee ou scannee doit correspondre a une seule entite `Ordonnance` dans le backend, enrichie progressivement :

- creation de l'ordonnance ;
- stockage de l'image ;
- extraction OCR ;
- liaison eventuelle a une reservation.

### 2. Le microservice OCR reste specialise et sans persistance metier

Le microservice OCR ne doit pas devenir responsable de la verite metier.

Il doit :

- recevoir une image ;
- retourner un resultat structure minimal et stable ;
- rester independant de la base du backend.

La persistance metier doit rester dans le backend Spring.

### 3. Le frontend ne doit pas porter la logique metier OCR

Le frontend peut piloter l'experience utilisateur, mais la logique de :

- stockage ;
- appel OCR ;
- matching avec les medicaments backend ;
- gestion du statut d'ordonnance

doit rester cote backend.

### 4. Le refactor doit rester incremental

On privilegie un enchainement de petites etapes testables plutot qu'une reecriture globale.

## Plan Par Etapes

## Point D'Avancement Actuel

Au moment actuel, les etapes suivantes sont deja engagees dans le code :

- Etape 1 : les DTOs OCR backend existent ;
- Etape 2 : le client OCR backend existe ;
- Etape 3 : le branchement OCR dans `OrdonnanceServiceImpl.extract(...)` a ete prepare ;
- Etape 4 backend : un flux de recherche scan dedie existe deja dans `features/recherchepharmacies`, sans modifier le endpoint manuel historique.

Les fichiers backend scan deja presents sont :

- `PatientScanRecherchePharmaciesController.java`
- `ScanRecherchePharmaciesRequest.java`
- `ScanRecherchePharmaciesService.java`
- `ScanRecherchePharmaciesServiceImpl.java`

Cela confirme que la separation suivante est bien respectee :

- recherche manuelle : `GET /api/patient/pharmacies/search`
- recherche scan OCR : `POST /api/patient/pharmacies/search-from-scan`

Le chantier restant sur l'etape 4 est donc surtout frontend :

- afficher tous les medicaments OCR ;
- stocker la liste validee du scan ;
- declencher la recherche scan depuis l'ecran resultats ;
- afficher les medicaments trouves dans les pharmacies sans casser le flux manuel.

## Etape 1 - Figer Le Contrat Cible Entre Backend Et OCR

### But

Definir clairement ce que le backend attend du microservice OCR, pour eviter un couplage fragile ou des mappings improvises dans le service Spring.

### Constat actuel

- le microservice retourne maintenant uniquement une charge utile publique de type :
  - `medications: [{ name, dosage }]`
- la tracabilite OCR existe toujours, mais elle reste interne au microservice ;
- le backend `OrdonnanceServiceImpl` n'utilise encore aucun vrai resultat OCR.

### Travail a faire

- documenter le schema OCR utilise par le backend ;
- figer le schema V1 de la reponse OCR ;
- introduire cote backend des DTOs de reponse OCR explicites ;
- isoler ce contrat dans une petite couche `ocr` dediee, au lieu de parser la reponse directement dans `OrdonnanceServiceImpl`.

### Recommandation d'implementation

Creer une couche backend dediee du type :

- `features/ocr/dto`
- `features/ocr/client`
- `features/ocr/service` si necessaire

Le service `ordonnances` reste proprietaire du cas d'usage metier, mais il ne connait pas les details HTTP bas niveau.

Le contrat Java cible cote backend doit etre volontairement minimal, par exemple :

- `OcrExtractResponse`
- `List<OcrMedicationItem>`
- `name`
- `dosage`

Le backend ne doit pas dependre des details de tracabilite interne du microservice.

### Utilite

- rend l'integration stable ;
- facilite les tests ;
- permet de changer le provider OCR plus tard sans casser la feature `ordonnances`.

### Critere de validation

Le backend dispose d'un contrat Java clair representant la reponse du microservice OCR.

## Etape 2 - Ajouter Un Client OCR Dedie Cote Backend

### But

Brancher proprement le backend Spring au microservice FastAPI via un client HTTP dedie.

### Constat actuel

- la documentation backend parle deja d'un `ocr.service.url` ;
- le code actuel n'a pas encore de `RestTemplate`, `WebClient` ou client equivalent branche sur `/ocr/extract`.

### Travail a faire

- ajouter la configuration `ocr.service.url` dans la configuration active ;
- creer un client OCR Spring ;
- envoyer le fichier image en `multipart/form-data` au microservice ;
- mapper la reponse JSON simplifiee `medications[]` ;
- convertir proprement les erreurs reseau, timeout, 4xx, 5xx en exceptions metier backend.

### Recommandation d'implementation

Preferer une petite abstraction du type :

- `OcrClient`
- `OcrClientImpl`

avec une methode de style :

- `extractPrescription(Path imagePath, String filename, String contentType)`

ou

- `extractPrescription(byte[] imageBytes, String filename, String contentType)`

Si l'image est deja stockee localement, le plus simple sera souvent de relire le fichier depuis le backend puis de l'envoyer au microservice.

### Utilite

- separation claire entre logique metier et integration externe ;
- gestion propre des erreurs OCR ;
- facilite les tests unitaires avec mock du client OCR.

### Critere de validation

Depuis le backend, on peut appeler le microservice OCR de facon deterministe et recuperer une reponse Java mappee.

## Etape 3 - Remplacer Le Placeholder Dans `OrdonnanceServiceImpl.extract(...)`

### But

Faire de `extract(...)` le vrai orchestrateur metier de l'extraction.

### Constat actuel

La methode :

- charge l'ordonnance ;
- met le statut a `PROCESSING` ;
- genere un faux resultat a partir du catalogue medicaments ;
- sauvegarde en `PROCESSED`.

### Travail a faire

- charger l'ordonnance et son image ;
- resoudre le chemin physique du fichier image ;
- appeler le client OCR ;
- nettoyer l'ancien resultat OCR s'il existe ;
- reconstruire `extractedText` a partir de la liste finale si ce champ reste utile ;
- persister les lignes de medicaments extraits a partir du couple `name + dosage` ;
- mettre le statut a `PROCESSED` ou `ERROR` selon le cas.

### Recommandation d'implementation

La methode `extract(...)` doit rester le point d'entree metier principal. Elle doit :

1. verifier que l'ordonnance appartient au patient courant ;
2. verifier que le fichier image existe ;
3. appeler le client OCR ;
4. transformer la reponse OCR simple en `MedicamentExtrait` ;
5. lancer, si le produit le demande, un rapprochement backend avec le catalogue medicaments ;
6. sauvegarder sur la meme entite `Ordonnance`.

### Utilite

- garde la responsabilite metier au bon endroit ;
- evite d'avoir de la logique OCR dispersee entre controller, repository et reservation ;
- permet de rejouer une extraction sur une ordonnance deja stockee.

### Critere de validation

Un appel a `POST /api/patient/ordonnances/{id}/extract` remplit reellement la table `ordonnances_medicaments_extraits` a partir du microservice OCR.

## Etape 4 - Utiliser La Liste Validee Par Le Patient Puis Filtrer Au Moment De La Recherche

### But

Separer clairement :

- l'extraction OCR ;
- la validation utilisateur ;
- la recherche dans le catalogue backend.

Ici, on ne cherche pas a reconnaitre tous les medicaments des l'etape scan. On garde d'abord la liste telle qu'elle est validee par le patient, puis on ne compare au catalogue qu'au moment de la recherche.

### Constat actuel

- le microservice ne renvoie plus les details de matching au backend ;
- le frontend filtre aujourd'hui les resultats pour ne garder que ceux qui ont deja `medicationId != null` ;
- la recherche pharmacie actuelle fonctionne a partir de `medicationIds` deja resolus ;
- ce flux est trop strict pour les medicaments extraits non matchees et pour les medicaments ajoutes manuellement.

### Travail a faire

- afficher tous les medicaments extraits sans filtrage precoce ;
- autoriser le patient a supprimer une ligne extraite ;
- autoriser le patient a ajouter librement un medicament ;
- envoyer au backend la liste finale validee par le patient au clic sur `Rechercher` ;
- faire le filtrage avec le catalogue backend uniquement a ce moment-la ;
- chercher les pharmacies seulement avec les medicaments retrouves dans ce catalogue.

### Recommandation d'implementation

Pour rester propre dans l'architecture actuelle :

- le microservice OCR fournit la liste finale normalisee ;
- le backend persiste cette extraction telle quelle ;
- le frontend affiche toute la liste au patient ;
- la correction se fait simplement par suppression + ajout ;
- le backend garde la responsabilite de filtrer la liste avec sa base `Medicament` au moment de la recherche.

Le catalogue utilise pour la recherche pharmacie doit rester la base `Medicament` du backend, car c'est cette base qui porte les identifiants relies aux stocks des pharmacies.

Le fichier OCR comme `medication_names_tn.json` peut rester utile a l'extraction et a la normalisation cote microservice, mais il ne devient pas la source de verite pour la disponibilite pharmacie.

Le flux cible simple est :

1. le backend recoit l'OCR et retourne tous les medicaments extraits ;
2. le frontend affiche toute la liste au patient ;
3. le patient peut supprimer un medicament extrait ;
4. le patient peut ajouter un nouveau medicament librement ;
5. au clic sur `Rechercher`, le frontend envoie la liste finale au backend ;
6. le backend compare cette liste au catalogue `Medicament` ;
7. la recherche des pharmacies se fait uniquement avec les medicaments trouves dans ce catalogue ;
8. le frontend affiche les pharmacies avec les medicaments trouves chez elles.

### Sous-etapes introduites

#### 4.1 - Afficher tous les medicaments extraits

Le frontend ne filtre plus les resultats OCR avant affichage.

Utilite :

- l'utilisateur voit reellement ce que l'ordonnance a produit.

#### 4.2 - Autoriser l'ajout libre

Le patient peut ajouter un medicament sans etre bloque par un filtre catalogue.

Utilite :

- simple pour l'utilisateur ;
- pas de dependance forte au catalogue a ce moment-la.

#### 4.3 - Utiliser suppression + ajout comme correction

Corriger un medicament revient a :

- supprimer la ligne incorrecte ;
- ajouter une nouvelle ligne correcte.

Utilite :

- simple a developper ;
- coherent avec le fonctionnement deja discute.

#### 4.4 - Envoyer la liste finale validee au backend

Le frontend envoie toute la liste apres validation utilisateur.

Cette liste contient :

- les medicaments extraits conserves ;
- les medicaments ajoutes manuellement.

Utilite :

- le backend travaille sur la version finale validee, pas seulement sur l'OCR brut.

#### 4.5 - Filtrer cette liste avec le catalogue backend

Le backend compare tous les noms recus avec la base `Medicament`.

Utilite :

- preparer la recherche pharmacie avec les medicaments reellement exploitables dans le systeme.

Etat actuel :

- cette sous-etape est deja implementee cote backend via `ScanRecherchePharmaciesServiceImpl`.

#### 4.6 - Chercher les pharmacies uniquement avec les medicaments trouves

La recherche de stock et de disponibilite se fait seulement avec les medicaments reconnus dans la base.

Utilite :

- rester coherent avec le modele actuel des stocks pharmacies.

Etat actuel :

- cette sous-etape est deja assuree en reutilisant `RecherchePharmaciesService.search(...)`.

#### 4.7 - Afficher les pharmacies avec les medicaments trouves

Le frontend resultats affiche les pharmacies et les medicaments que le backend a effectivement retrouves et compares.

Utilite :

- rester simple dans l'implementation ;
- garder le comportement principal attendu.

Etat actuel :

- cette sous-etape reste a finaliser cote frontend.

### Utilite

- on ne perd plus les medicaments extraits uniquement parce qu'ils ne sont pas matchees trop tot ;
- la validation utilisateur garde du sens ;
- le backend conserve le controle de sa propre base de reference ;
- l'implementation reste simple et proche du flux deja en place.

### Critere de validation

Le patient voit tous les medicaments extraits, peut supprimer et ajouter librement, puis la recherche pharmacie s'appuie uniquement sur les medicaments de la liste finale que le backend retrouve dans sa base.

## Etape 5 - Eliminer La Duplication `Ordonnance` Lors De La Reservation

### But

Faire en sorte qu'une reservation reference l'ordonnance deja creee, au lieu d'en recreer une seconde a partir du simple `imageUrl`.

### Constat actuel

Aujourd'hui, le scan/upload cree deja une `Ordonnance`, puis la reservation recree encore une nouvelle `Ordonnance` avec :

- `patient`
- `imageUrl`
- `status`
- `reservation`

Cela cree un doublon metier et coupe le lien avec les resultats OCR de la premiere ordonnance.

### Travail a faire

- faire remonter `ordonnanceId` jusqu'au frontend ;
- conserver cet identifiant dans le state patient ;
- faire evoluer la creation de reservation pour accepter `ordonnanceId` ;
- lier l'ordonnance existante a la reservation au lieu d'en recreer une autre.

### Recommandation d'implementation

Faire evoluer le contrat de reservation de :

- `hasOrdonnance`
- `ordonnanceImageUrl`

vers :

- `hasOrdonnance`
- `ordonnanceId`

`ordonnanceImageUrl` peut rester temporairement pour compatibilite, mais la cible propre est de raisonner par identifiant metier.

### Utilite

- une seule ordonnance par flux utilisateur ;
- conservation du resultat OCR ;
- suppression d'un doublon de persistence ;
- meilleure tracabilite.

### Critere de validation

Apres scan puis reservation, la reservation est liee a l'ordonnance existante deja extraite, sans creation d'une seconde ligne `ordonnances`.

## Etape 6 - Faire Evoluer Le State Frontend Sans Casser Le Parcours Actuel

### But

Adapter le frontend pour qu'il transporte la bonne information metier, sans refondre toute l'UX.

### Constat actuel

Le state patient retient surtout :

- `imageUrl`
- `source`

mais pas l'identifiant d'ordonnance cree cote backend, et le scan actuel attend encore indirectement des resultats avec `medicationId`.

### Travail a faire

- enrichir le state frontend avec `ordonnanceId` ;
- le conserver aussi bien pour `scanned` que pour `uploaded` ;
- transmettre cet identifiant lors de la reservation ;
- adapter le mapping des resultats scan si le backend ne renvoie plus uniquement des lignes deja matchees ;
- ne pas changer inutilement les composants existants.

### Recommandation d'implementation

Faire evoluer le contexte d'ordonnance du facade patient pour contenir :

- `attached`
- `source`
- `imageUrl`
- `ordonnanceId`

Le scan et l'upload simple doivent tous les deux alimenter la meme structure de state.

Il faut aussi aligner le frontend avec le vrai contrat de sortie du backend :

- soit il continue a recevoir des lignes enrichies avec `medicationId` quand le backend a pu matcher ;
- soit il accepte des lignes OCR plus simples et gere mieux la validation utilisateur.

### Utilite

- supprime le couplage au simple chemin d'image ;
- garde les composants actuels presque inchanges ;
- rend le flux reservation plus robuste.

### Critere de validation

Le frontend peut reserver a partir d'une ordonnance scannee ou uploadee en transmettant `ordonnanceId`.

## Etape 7 - Corriger Le Sens Fonctionnel De L'Etape `adjust`

### But

Rendre l'etape `adjust` coherente avec ce qu'elle promet.

### Constat actuel

`adjust` est aujourd'hui une etape visuelle d'attente ou de confirmation, sans veritable traitement de l'image.

### Travail a faire

Choisir l'une des deux directions suivantes :

- soit renommer/repositionner cette etape comme etape de confirmation ;
- soit implementer un vrai ajustement image cote frontend.

### Recommandation d'implementation

Dans un refactor minimal, il est plus propre de :

- assumer que `adjust` = confirmation avant analyse ;
- corriger le wording UI si necessaire ;
- laisser le preprocessing technique au microservice OCR.

Un vrai crop/rotation frontend peut etre traite plus tard comme une evolution UX separee.

### Utilite

- aligne le produit avec le comportement reel ;
- evite une ambiguite pour l'utilisateur et pour l'equipe.

### Critere de validation

L'ecran intermediaire n'induit plus une promesse technique fausse.

## Etape 8 - Renforcer Les Regles De Statut Et De Gestion D'Erreur

### But

Rendre le traitement d'ordonnance observable et recuperable en cas d'echec.

### Constat actuel

Le statut `Ordonnance` supporte deja :

- `UPLOADED`
- `PROCESSING`
- `PROCESSED`
- `ERROR`

mais le flux reel d'erreur OCR n'est pas encore mis en valeur.

### Travail a faire

- passer proprement a `PROCESSING` avant l'appel OCR ;
- basculer en `ERROR` en cas d'echec OCR ;
- conserver un message d'erreur technique cote logs ;
- retourner une erreur frontend propre et comprehensible.

### Recommandation d'implementation

En cas d'echec OCR :

- ne pas supprimer l'ordonnance ;
- conserver l'image source ;
- sauvegarder l'etat `ERROR` ;
- permettre plus tard une relance d'extraction si besoin.

### Utilite

- rend le flux resilient ;
- facilite le support et le debug ;
- evite les etats silencieux incoherents.

### Critere de validation

Une panne OCR ou une image invalide produit un etat backend coherent et un retour frontend exploitable.

## Etape 9 - Revoir L'Exposition Et La Confidentialite Des Images D'Ordonnance

### But

Securiser le stockage et l'acces aux ordonnances, car ce sont des documents medicaux.

### Constat actuel

- les images sont servies depuis `/uploads/ordonnances/**` ;
- cette route est actuellement accessible publiquement ;
- le texte UI parle de masquage des informations sensibles, mais ce masquage n'apparait pas dans le code actuel.

### Travail a faire

- decider si l'acces public direct aux fichiers est acceptable ;
- privilegier si possible l'acces via endpoint controle par autorisation ;
- clarifier si les informations sensibles sont masquees ou non ;
- documenter le comportement reel.

### Recommandation d'implementation

Pour rester coherent et minimal :

- conserver temporairement le stockage local actuel ;
- privilegier, a terme, la consultation via `GET /api/reservations/{id}/ordonnance` ou un endpoint equivalent controle ;
- ne pas promettre de masquage si le masquage n'est pas implemente.

### Utilite

- reduit le risque produit et RGPD ;
- aligne la doc et l'UI avec la realite technique ;
- prepare une evolution securisee du module ordonnance.

### Critere de validation

Le mode d'acces a l'ordonnance est explicite, controle et coherent avec les exigences de confidentialite.

## Etape 10 - Ajouter Les Tests De Flux Et Les Tests D'Integration

### But

Verifier le flux reel, pas seulement les morceaux isoles.

### Travail a faire

- tests backend du client OCR ;
- tests service `OrdonnanceServiceImpl` avec mock OCR ;
- tests de mapping de la reponse OCR simplifiee `name + dosage` ;
- tests reservation avec `ordonnanceId` ;
- tests de non-duplication des ordonnances ;
- tests d'erreur OCR ;
- si possible, test de parcours frontend principal.

### Cas de test prioritaires

- upload ordonnance -> extraction OCR OK -> reservation OK ;
- upload ordonnance -> OCR KO -> statut `ERROR` ;
- upload ordonnance -> OCR OK avec lignes non matchees -> comportement frontend/backend coherent ;
- reservation avec ordonnance deja creee -> aucune duplication ;
- consultation pharmacie/admin d'une ordonnance liee a reservation ;
- upload simple sans extraction immediate -> reservation OK.

### Utilite

- securise le refactor ;
- reduit le risque de regression sur un flux central ;
- donne de la confiance avant integration equipe.

### Critere de validation

Le flux scan est verifie de bout en bout sur les cas heureux et les cas d'echec.

## Ordre D'Implementation Recommande

L'ordre conseille pour minimiser le risque est maintenant :

1. finaliser le flux frontend scan jusqu'a l'ecran resultats ;
2. verifier la recherche scan dediee de bout en bout ;
3. faire remonter `ordonnanceId` au frontend ;
4. modifier la creation de reservation pour reutiliser l'ordonnance existante ;
5. ajuster l'UX `adjust` ;
6. renforcer erreurs, securite et tests.

## Proposition De Refactor Minimal

Le refactor minimal recommande est le suivant :

- garder la feature `ordonnances` comme point central ;
- ne pas deplacer la logique metier OCR dans `reservations` ;
- ne pas donner de base de donnees au microservice OCR ;
- ajouter une petite couche backend `ocr` pour l'integration HTTP ;
- consommer cote backend uniquement le JSON final simplifie renvoye par le microservice ;
- faire evoluer le frontend vers `ordonnanceId` sans rework global de l'UX.

## Ce Qu'Il Ne Faut Pas Faire

- ne pas appeler directement le microservice OCR depuis le frontend ;
- ne pas laisser `reservations` recreer une ordonnance si une ordonnance existe deja ;
- ne pas parser la reponse OCR "a la main" dans plusieurs classes ;
- ne pas faire porter au microservice OCR la persistance metier ;
- ne pas reintroduire dans le contrat public OCR des details de tracabilite dont seul le microservice a besoin ;
- ne pas annoncer du masquage ou de l'ajustement image si ce n'est pas reellement implemente.

## Resultat Attendu

A la fin de ce chantier, le flux cible doit etre :

1. le patient scanne ou upload une ordonnance ;
2. le frontend envoie l'image au backend ;
3. le backend cree une seule `Ordonnance` et sauvegarde l'image ;
4. le backend appelle le microservice OCR ;
5. le backend recoit une liste finale simple `name + dosage` ;
6. le backend persiste les medicaments extraits sur cette meme ordonnance ;
7. le backend enrichit ces lignes si un matching catalogue est necessaire ;
8. le frontend affiche les resultats de validation ;
9. lors de la reservation, le frontend transmet `ordonnanceId` ;
10. le backend lie la reservation a l'ordonnance existante ;
11. la pharmacie consulte la meme ordonnance et non une copie reconstruite.

Ce flux respecte l'architecture actuelle, reduit le risque de duplication, garde l'OCR comme service specialise, et rend le parcours scan beaucoup plus coherent.
