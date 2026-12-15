#!/usr/bin/env bash
# Chantier 06 : déclenche N builds de mesure comparables (commits vides poussés un par un,
# chaque build attendu avant le suivant, machine sans autre charge).
# Usage : scripts/runs_mesure.sh <N> <etiquette>   ex. scripts/runs_mesure.sh 3 avant
set -euo pipefail
n="$1"; etiquette="$2"
cd "$(dirname "$0")/.."
for i in $(seq "${3:-1}" "$n"); do
  prochain=$(curl -s "http://127.0.0.1:8090/job/code212-projets/api/json?tree=nextBuildNumber" \
             | python -c "import json,sys;print(json.load(sys.stdin)['nextBuildNumber'])")
  git commit -q --allow-empty -m "C06 run de mesure ${etiquette} ${i}/${n}"
  git push -q origin main
  echo "run ${etiquette} ${i}/${n} : commit $(git rev-parse --short HEAD), build attendu #${prochain}"
  scripts/attendre_build.sh "$prochain" 1800
  echo "${etiquette},${i},${prochain},$(git rev-parse HEAD)" >> docs/preuves/C06-runs.csv
done
