# Code 212 Projets — du dépôt Git au Product Label

Projet de classe 02 · Ingénierie logicielle · ENSA Marrakech.

Plateforme de suivi des versions soumises au Centre Code 212. Chaque soumission indique un projet
et un commit Git ; le pipeline relie ce commit au résultat des tests, à l'image réellement
déployée (digest) et au Product Label.

> **Point de départ.** Le dossier fourni ne contenait que le kit des TP Jenkins (service de
> réservation de matériel). Le modèle des soumissions, la démonstration V1/V2/V3, le Dockerfile et
> le CSV d'événements ont été créés pour ce projet. Le code du kit (réservations) est conservé.

## Parcours V1 / V2 / V3

| Version | Parcours | État final |
|---|---|---|
| V1 | build en échec | `TO_FIX` |
| V2 | build vert → image autorisée (digest conservé) → recette (digest + santé) | `READY` + Product Label |
| V3 | build vert → image autorisée → recette en échec (digest observé différent) | `DEPLOY_FAILED` |

Règles codées dans `ServiceSoumissions` : unicité projet/révision, refus d'un résultat de build
associé à un autre SHA, répétition idempotente d'un même résultat, transitions contrôlées,
Product Label uniquement sur `READY`.

## Prérequis réellement utilisés

Windows 10, Docker Desktop 29.8 (4 CPU, ~4,8 Go), JDK 21 en local (cible de compilation Java 17),
Maven 3.9.9, Python 3.13, `kubectl` 1.36 (uniquement `kubectl kustomize`, hors ligne).
Jenkins LTS (JDK 17) et un registre OCI `registry:2` tournent dans Docker (`jenkins/`).

## Démarrage

```sh
# Infrastructure : Jenkins http://127.0.0.1:8090 et registre 127.0.0.1:5000
docker compose -f jenkins/docker-compose.yml up -d --build

# Build et tests (unitaires, Pact consommateur, PostgreSQL Testcontainers, Pact fournisseur)
mvn -B clean verify

# Service local
java -jar target/reservations-1.0.0.jar 8080
curl http://127.0.0.1:8080/health        # ok
curl http://127.0.0.1:8080/soumissions   # V1 TO_FIX, V2 READY + label, V3 DEPLOY_FAILED
```

Le job Jenkins `code212-projets` (Pipeline from SCM, `Jenkinsfile`) est décrit dans
`jenkins/jobs/code212-projets/config.xml` ; il scrute le dépôt toutes les 2 minutes.
Aucun identifiant n'est stocké dans le dépôt.

## Chantiers

| N° | Contenu | Fichiers | Mode |
|---|---|---|---|
| 01 | Migration Flyway, dépôt PostgreSQL, tests Testcontainers | `db/migration/`, `DepotJdbc`, `DepotJdbcIT` | exécuté |
| 02 | Contrat Pact du résultat de build (`commit`, `buildNumber`, `passed`) | `ClientResultatBuild`, `FournisseurResultatBuild`, `*Pact*` | exécuté |
| 03 | Image par commit, SBOM CycloneDX, manifeste de provenance, contrôle du digest | `Dockerfile`, `scripts/provenance.py`, `scripts/verifier_digest.py`, `promotion/` | exécuté (provenance : variante manifeste) |
| 04 | Manifestes de recette par digest, synchronisation GitOps, retour arrière | `deploy/k8s/`, `scripts/proposer_gitops.py`, `scripts/gitops_sync.py` | simulé sans cluster |
| 05 | Candidate saine / dégradée, seuil p95, interruption | `scripts/charge.py`, `DELAI_MS` | simulé sans cluster |
| 06 | Délai commit → recette, fréquence, avant/après | `data/evenements_exemple.csv`, `scripts/metriques.py`, `scripts/export_evenements.py` | exécuté |

Reproduire les mesures :

```sh
python scripts/metriques.py data/evenements_exemple.csv          # V2 = 13 min, V1 exclue
python scripts/gitops_sync.py                                     # recette de l'overlay courant
python scripts/charge.py --stable http://127.0.0.1:18081 --candidate http://127.0.0.1:18082 --out decision.json
python scripts/export_evenements.py                               # événements réels -> docs/preuves/
```

## Preuves

Captures légendées : `docs/captures/` (légendes dans `docs/captures/legendes.md`).
Journaux et exports : `docs/preuves/`. Rapport : `docs/rapport/`.
