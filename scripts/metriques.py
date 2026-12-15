#!/usr/bin/env python3
"""Chantier 06 : délai commit -> recette et fréquence de livraison, à partir d'un CSV d'événements.

Format : revision,version,evenement,horodatage,build,resultat
  evenement ∈ {commit, build, deploiement, recette} ; horodatage ISO 8601 avec fuseau.
Règles :
  - une version est « livrée » si elle a un événement recette au résultat READY ;
  - délai = recette READY - commit, pour les seules versions livrées (V1 en échec est exclue) ;
  - fréquence = nombre de livraisons dont la recette tombe dans [debut, fin[ / durée de la période.
"""
import argparse
import csv
import datetime
import json
import statistics
import sys
from collections import defaultdict


def lire(chemin):
    par_revision = defaultdict(list)
    with open(chemin, newline="", encoding="utf-8") as f:
        for ligne in csv.DictReader(f):
            ligne["t"] = datetime.datetime.fromisoformat(ligne["horodatage"])
            par_revision[ligne["revision"]].append(ligne)
    return par_revision


def analyser(par_revision, debut, fin):
    versions = []
    for revision, evts in par_revision.items():
        commit = min((e["t"] for e in evts if e["evenement"] == "commit"), default=None)
        recettes = [e for e in evts if e["evenement"] == "recette" and e["resultat"] == "READY"]
        livree = commit is not None and bool(recettes)
        recette = min(e["t"] for e in recettes) if recettes else None
        derniere = max(evts, key=lambda e: e["t"])
        versions.append({
            "revision": revision[:12], "version": evts[0]["version"],
            "commit": commit.isoformat() if commit else None,
            "recette_ready": recette.isoformat() if recette else None,
            "etat_final": derniere["resultat"] or derniere["evenement"],
            "livree": livree,
            "delai_min": round((recette - commit).total_seconds() / 60, 1) if livree else None,
        })
    versions.sort(key=lambda v: v["commit"] or "")
    delais = [v["delai_min"] for v in versions if v["livree"]]
    dans_periode = [v for v in versions if v["livree"]
                    and debut <= datetime.datetime.fromisoformat(v["recette_ready"]) < fin]
    heures = (fin - debut).total_seconds() / 3600
    return {
        "periode": {"debut": debut.isoformat(), "fin": fin.isoformat(), "heures": round(heures, 2)},
        "versions": versions,
        "livraisons_dans_periode": len(dans_periode),
        "frequence_par_jour": round(len(dans_periode) / (heures / 24), 2) if heures else None,
        "delai_median_min": statistics.median(delais) if delais else None,
        "delai_moyen_min": round(statistics.mean(delais), 1) if delais else None,
        "echantillon_delai": len(delais),
    }


def afficher(r):
    print(f"Période : {r['periode']['debut']} -> {r['periode']['fin']} ({r['periode']['heures']} h)")
    print(f"{'Version':8} {'Révision':13} {'État final':14} {'Livrée':7} Délai commit->recette")
    for v in r["versions"]:
        delai = f"{v['delai_min']} min" if v["delai_min"] is not None else "exclue (non livrée)"
        print(f"{v['version']:8} {v['revision']:13} {v['etat_final']:14} {'oui' if v['livree'] else 'non':7} {delai}")
    print(f"Délai médian : {r['delai_median_min']} min (échantillon : {r['echantillon_delai']} version(s) livrée(s))")
    print(f"Fréquence    : {r['livraisons_dans_periode']} livraison(s) sur la période, "
          f"soit {r['frequence_par_jour']} par jour")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("csv")
    p.add_argument("--debut", help="début de période ISO 8601 (défaut : premier événement)")
    p.add_argument("--fin", help="fin de période ISO 8601 (défaut : dernier événement + 1 s)")
    p.add_argument("--json", help="écrit aussi le résultat en JSON")
    a = p.parse_args()

    donnees = lire(a.csv)
    instants = [e["t"] for evts in donnees.values() for e in evts]
    debut = datetime.datetime.fromisoformat(a.debut) if a.debut else min(instants)
    fin = (datetime.datetime.fromisoformat(a.fin) if a.fin
           else max(instants) + datetime.timedelta(seconds=1))
    resultat = analyser(donnees, debut, fin)
    afficher(resultat)
    if a.json:
        with open(a.json, "w", encoding="utf-8") as f:
            json.dump(resultat, f, indent=2, ensure_ascii=False)
    return 0


if __name__ == "__main__":
    sys.exit(main())
