#!/usr/bin/env bash
# Attend la fin du build Jenkins numero $1 du job code212-projets (lecture du volume, sans identifiants).
# Usage : scripts/attendre_build.sh <numero> [timeout_secondes]
export MSYS_NO_PATHCONV=1
n="$1"; limite="${2:-1500}"; debut=$(date +%s)
f="/var/jenkins_home/jobs/code212-projets/builds/$n/build.xml"
while true; do
  fini=$(docker exec code212-jenkins sh -c "[ -f $f ] && grep -c '<completed>true</completed>' $f" 2>/dev/null)
  if [ "${fini:-0}" -ge 1 ]; then
    r=$(docker exec code212-jenkins sh -c "grep -o '<result>[A-Z_]*</result>' $f")
    echo "build $n termine : $r"; exit 0
  fi
  if [ $(( $(date +%s) - debut )) -gt "$limite" ]; then echo "build $n : TIMEOUT"; exit 1; fi
  sleep 10
done
