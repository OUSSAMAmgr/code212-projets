# Légendes des captures

Format : chantier · build Jenkins / SHA · action réalisée · ce que la capture prouve.
Mode : **exécuté** = démonstration réelle sur Jenkins local (Docker) ; **simulé** = contrôle reproduit sans cluster.

| Fichier | Chantier | Build / SHA | Action réalisée | Ce que la capture prouve | Mode |
|---|---|---|---|---|---|
| C00-b1-build-reference-vert.png | 00 | #1 · 1ba7ef0 | Premier build du job `code212-projets`, déclenché par scrutation du dépôt GitHub | Le pipeline construit la révision soumise : tests, persistance, contrat et promotion au vert | exécuté |
| C01-b2-migration-rouge-detail.png | 01 | #2 · dd9674c | Ajout de `V2__index_statut.sql` référençant une colonne inexistante (`etat`) | Flyway échoue (SQL State 42703) sur le PostgreSQL éphémère : la migration en cause est identifiée | exécuté |
| C01-b2-stageview-rouge.png | 01 | #2 · dd9674c | Même build, vue des étapes | Le stage « Persistance PostgreSQL » échoue, les stages suivants et la promotion ne passent pas : la CI bloque avant livraison | exécuté |
| C01-b3-tests-vert.png | 01 | #3 · d50c691 | Migration rétablie (`statut`), même suite relancée | Rapport de tests au vert (aucun échec) | exécuté |
| C02-b4-pact-rouge-commit-manquant.png | 02 | #4 · ba5dab1 | Le fournisseur retire le champ `commit` de sa réponse | La vérification Pact côté fournisseur échoue : « Actual map is missing the following keys: commit » | exécuté |
| C02-b4-console-promotion-bloquee.png | 02 | #4 · ba5dab1 | Fin de la console du même build | Le stage Promotion n’est pas exécuté : « PROMOTION BLOQUÉE », build FAILURE | exécuté |
| C02-b5-pact-vert.png | 02 | #5 · e50667b | Champ `commit` rétabli, ajout du test métier `ResultatBuildMetierTest` | Contrat Pact vert (consommateur + fournisseur) et test métier refusant un SHA différent au vert | exécuté |
| C01-C02-b1-b5-stageview.png | 01-02 | #1 à #5 | Vue d’ensemble des builds | Alternance vert / rouge / vert / rouge / vert, chaque échec isolé à son stage | exécuté |
| C03-b6-build-digest-artefacts.png | 03 | #6 · 5592a88 | Build complet avec image Docker, SBOM et provenance | Artefacts archivés avec empreinte : JAR, `bom.json`, `provenance.json` | exécuté |
| C03-b6-image-publiee-console.png | 03 | #6 · 5592a88 | `docker build` + `docker push` vers le registre de TP, relevé du digest | Image `localhost:5000/code212-projets@sha256:31a56d6f…` liée au commit 5592a88 ; le manifeste de provenance lie SHA, build #6 et digest | exécuté |
| C03-b6-verification-acceptee.png | 03 | #6 · 5592a88 | Contrôle du digest de l’image candidate avant promotion | Digest observé = digest attesté : « PROMOTION ACCEPTÉE » | exécuté |
| C03-b6-sbom-cyclonedx.png | 03 | #6 · 5592a88 | SBOM CycloneDX 1.6 généré par `cyclonedx-maven-plugin` | Périmètre : JAR `reservations 1.0.0` et ses 7 dépendances Maven runtime (Flyway, pilote PostgreSQL, Jackson…) ; l’image de base JRE n’est pas couverte | exécuté |
| C03-b7-refus-image-differente.png | 03 | #7 · cdc1685 | L’image `code212-projets:intrus` (autre contenu) est soumise à la promotion | Digest observé ≠ digest attesté : « REFUS DE PROMOTION », build FAILURE, promotion non exécutée | exécuté |
| C04-rev1-rev2-revisions.png | 04 | config 74dda06 → e211e57 · builds #6 et #8 | Révision 1 (digest du build #6), puis intégration de la proposition GitOps archivée par Jenkins au build #8 après vérification du digest | Pour chaque révision Git de configuration : image déclarée par digest = image réellement lancée, `/health` ok, recette READY | simulé (sans cluster) |
| C04-revert-image-precedente.png | 04 | config 72e9580 · build #6 | `git revert` de la révision 2, nouvelle synchronisation | Le digest précédent est rétabli par Git ; l’image relancée est celle du build #6 et le service est sain : retour arrière reproductible | simulé (sans cluster) |
| C05-b8-mesures-stable-degradee-decision.png | 05 | image du build #8 (digest 8d7798…) | Même charge (4 clients, 60 s) sur la stable (build #6) et sur la candidate : saine puis dégradée (DELAI_MS=300) | Seuil p95 200 ms : candidate saine promue (p95 35,2 ms) ; candidate dégradée interrompue (p95 334,9 ms), la stable reste accessible | simulé (sans cluster) |
| C06-delai-frequence.png | 06 | builds #1 à #18 | Calcul du délai commit → recette et de la fréquence sur le CSV d’exemple puis sur les événements réels (API Jenkins, git log, recette C04) | V2 = 13 min, V1 et V3 exclues ; en réel : médiane 13,7 min, 2 livraisons sur la journée | exécuté |
| C06-b11-b18-avant-apres.png | 06 | #11-13 (avant), #15, #16, #18 (après) | 3 runs de chaque côté, caches chauds, contrôles 01 et 02 parallélisés | Médiane 128,5 s → 152,7 s : pas de gain sur 4 CPU, amélioration non retenue (retour au séquentiel) ; #17 écarté (réseau) | exécuté |
| C01-b3-depotjdbcit-vert.png | 01 | #3 · d50c691 | Détail de `DepotJdbcIT` | Les 5 tests de persistance passent : V1/V2 séparées, unicité projet/révision, rejet d’un autre SHA, répétition idempotente, parcours persisté | exécuté |
