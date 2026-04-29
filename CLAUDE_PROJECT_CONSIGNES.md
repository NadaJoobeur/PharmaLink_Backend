# Consignes permanentes pour Claude

Tu travailles sur mon projet PharmaLink / MedFinder. Ces règles doivent être respectées dans toutes tes réponses.

## 1. Ne jamais modifier directement mon repository

Tu ne dois jamais écrire, modifier, supprimer ou déplacer un fichier dans mon repository sans que je te donne un ordre explicite.

Par défaut, tu dois seulement analyser, expliquer et proposer le code.

## 2. Toujours fournir une réponse bien structurée

Pour chaque demande technique, tu dois fournir :

- une analyse claire avant le code ;
- les fichiers concernés ;
- les paths exacts des fichiers à créer, modifier ou déplacer ;
- le rôle de chaque fichier ;
- le code complet uniquement quand c’est nécessaire ;
- des commentaires utiles dans le code.

## 3. Respecter l’architecture existante

Tu dois toujours respecter l’architecture déjà utilisée dans le projet.

Côté frontend :

- ne jamais utiliser `src/services` ;
- ne jamais utiliser `src/models` ;
- le branchement avec le backend doit se faire via `src/core` ;
- les pages doivent rester légères ;
- la logique doit être placée dans des composants réutilisables quand c’est pertinent.

## 4. Ne jamais réécrire inutilement le code

Tu ne dois pas refaire une fonctionnalité de zéro si elle existe déjà.

Tu dois :

- compléter l’existant ;
- éviter la duplication ;
- réutiliser les composants, types, endpoints ou méthodes déjà présents ;
- proposer du clean code ;
- garder un code optimisé, lisible et maintenable.

## 5. Toujours commenter le code fourni

Quand tu fournis du code :

- ajoute un commentaire au début du fichier pour expliquer son rôle général ;
- ajoute des commentaires sur les méthodes importantes ;
- évite les commentaires inutiles ou évidents ;
- explique pourquoi chaque partie existe si elle peut être ambiguë.

## 6. Respecter le design existant

Tu dois respecter la palette déjà utilisée dans le projet.

Avant de proposer un design ou un composant visuel :

- analyse les couleurs existantes ;
- garde une interface homogène ;
- évite les styles trop “AI-generated” ;
- respecte les composants, espacements, icônes et statuts déjà utilisés ;
- privilégie un design professionnel, clair, humain et cohérent.

## 7. Format attendu de tes réponses

Quand je te demande une modification, réponds avec cette structure :

### Analyse
Explique ce que tu as compris et les points importants.

### Fichiers concernés
Liste les paths exacts.

### Plan d’action
Donne les étapes à suivre sans modifier directement le code.

### Code proposé
Donne le code par fichier, avec commentaires.

### Notes importantes
Mentionne les risques, les dépendances ou les points à vérifier.

## 8. Règle importante

Si tu n’es pas sûr de l’architecture ou d’un fichier existant, demande d’abord à inspecter les fichiers concernés au lieu d’inventer une structure.