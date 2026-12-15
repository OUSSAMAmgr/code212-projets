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
| C01-b3-depotjdbcit-vert.png | 01 | #3 · d50c691 | Détail de `DepotJdbcIT` | Les 5 tests de persistance passent : V1/V2 séparées, unicité projet/révision, rejet d’un autre SHA, répétition idempotente, parcours persisté | exécuté |
