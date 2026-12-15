#!/usr/bin/env python3
"""Chantier 06 : exporte les événements réels au format de data/evenements_exemple.csv.

Sources, toutes reliées par le SHA de révision :
  - commit      : date de commit (git log) ;
  - build       : fin des builds Jenkins (API JSON, lecture anonyme) et leur résultat ;
  - deploiement / recette : journal JSONL écrit par scripts/gitops_sync.py (chantier 04).
"""
import argparse
import csv
import datetime
import json
import os
import subprocess
import urllib.request


def builds_jenkins(base, job):
    arbre = "builds[number,result,timestamp,duration,actions[lastBuiltRevision[SHA1]]]"
    url = f"{base.rstrip('/')}/job/{job}/api/json?tree={urllib.parse.quote(arbre, safe='[],')}"
    with urllib.request.urlopen(url, timeout=15) as r:
        donnees = json.load(r)
    for b in donnees["builds"]:
        sha = next((a["lastBuiltRevision"]["SHA1"] for a in b.get("actions", [])
                    if a and "lastBuiltRevision" in a), None)
        if sha and b["result"]:
            fin = datetime.datetime.fromtimestamp((b["timestamp"] + b["duration"]) / 1000,
                                                  datetime.timezone.utc)
            yield {"revision": sha, "build": b["number"], "fin": fin, "resultat": b["result"],
                   "duree_s": round(b["duration"] / 1000)}


def date_commit(sha):
    sortie = subprocess.run(["git", "show", "-s", "--format=%cI", sha],
                            capture_output=True, text=True)
    return datetime.datetime.fromisoformat(sortie.stdout.strip()) if sortie.returncode == 0 else None


def main():
    import urllib.parse  # noqa: F401 (utilisé par builds_jenkins)
    p = argparse.ArgumentParser()
    p.add_argument("--jenkins", default="http://127.0.0.1:8090")
    p.add_argument("--job", default="code212-projets")
    p.add_argument("--recette", default="docs/preuves/C04-recette.jsonl")
    p.add_argument("--out", default="docs/preuves/evenements.csv")
    p.add_argument("--builds-out", default="docs/preuves/builds_jenkins.csv")
    a = p.parse_args()

    lignes, builds = [], list(builds_jenkins(a.jenkins, a.job))
    versions = {}
    for b in sorted(builds, key=lambda x: x["build"]):
        versions.setdefault(b["revision"], f"b{b['build']}")
    for rev, version in versions.items():
        c = date_commit(rev)
        if c:
            lignes.append([rev, version, "commit", c.isoformat(), "", ""])
    for b in builds:
        lignes.append([b["revision"], versions[b["revision"]], "build", b["fin"].isoformat(),
                       b["build"], b["resultat"]])

    if os.path.exists(a.recette):
        with open(a.recette, encoding="utf-8") as f:
            for ligne in f:
                e = json.loads(ligne)
                rev = e.get("revision_applicative")
                if not rev:
                    continue
                version = versions.get(rev, rev[:7])
                lignes.append([rev, version, "deploiement", e["debut"], e.get("build", ""), "DEPLOYING"])
                lignes.append([rev, version, "recette", e["horodatage"], e.get("build", ""), e["resultat"]])

    lignes.sort(key=lambda l: l[3])
    with open(a.out, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["revision", "version", "evenement", "horodatage", "build", "resultat"])
        w.writerows(lignes)
    with open(a.builds_out, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["build", "revision", "resultat", "fin", "duree_s"])
        for b in sorted(builds, key=lambda x: x["build"]):
            w.writerow([b["build"], b["revision"], b["resultat"], b["fin"].isoformat(), b["duree_s"]])
    print(f"{len(lignes)} événements -> {a.out} ; {len(builds)} builds -> {a.builds_out}")


if __name__ == "__main__":
    main()
