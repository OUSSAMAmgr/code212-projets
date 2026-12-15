#!/usr/bin/env python3
"""Chantier 05 : analyse de version candidate, en SIMULATION du déploiement progressif (sans cluster).

Envoie la même charge à la version stable et à la candidate, mesure la latence, applique la règle
de décision puis, si la candidate est dégradée, l'interrompt et vérifie que la stable répond.

Règle (fixée avant la mesure) :
  métrique = latence p95 de GET /soumissions ; seuil = 200 ms ;
  durée d'observation = 60 s par version ; minimum = 300 requêtes ; erreurs HTTP < 1 %.
"""
import argparse
import concurrent.futures
import datetime
import json
import statistics
import subprocess
import sys
import threading
import time
import urllib.request


def percentile(valeurs, p):
    if not valeurs:
        return None
    rangees = sorted(valeurs)
    k = max(0, min(len(rangees) - 1, round(p / 100 * len(rangees) + 0.5) - 1))
    return rangees[k]


def mesurer(url, duree, concurrence, pause):
    fin = time.monotonic() + duree
    latences, erreurs, verrou = [], 0, threading.Lock()

    def travailleur():
        nonlocal erreurs
        while time.monotonic() < fin:
            debut = time.perf_counter()
            try:
                with urllib.request.urlopen(url, timeout=5) as r:
                    r.read()
                    succes = r.status == 200
            except OSError:
                succes = False
            ms = (time.perf_counter() - debut) * 1000
            with verrou:
                if succes:
                    latences.append(ms)
                else:
                    erreurs += 1
            time.sleep(pause)

    with concurrent.futures.ThreadPoolExecutor(concurrence) as pool:
        for _ in range(concurrence):
            pool.submit(travailleur)
    total = len(latences) + erreurs
    return {
        "url": url, "duree_s": duree, "concurrence": concurrence, "pause_s": pause,
        "requetes": total, "erreurs": erreurs,
        "taux_erreur": round(erreurs / total, 4) if total else None,
        "p50_ms": round(statistics.median(latences), 1) if latences else None,
        "p95_ms": round(percentile(latences, 95), 1) if latences else None,
        "max_ms": round(max(latences), 1) if latences else None,
    }


def repond(url):
    try:
        with urllib.request.urlopen(url, timeout=3) as r:
            return r.status == 200
    except OSError:
        return False


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--stable", required=True, help="URL de base de la version stable")
    p.add_argument("--candidate", required=True, help="URL de base de la version candidate")
    p.add_argument("--conteneur-candidat", help="conteneur à interrompre si la candidate échoue")
    p.add_argument("--duree", type=int, default=60)
    p.add_argument("--concurrence", type=int, default=4)
    p.add_argument("--pause", type=float, default=0.05,
                   help="pause entre deux requêtes d'un client (charge stable, évite d'épuiser les ports)")
    p.add_argument("--seuil-p95-ms", type=float, default=200)
    p.add_argument("--min-requetes", type=int, default=300)
    p.add_argument("--max-taux-erreur", type=float, default=0.01)
    p.add_argument("--out", required=True)
    a = p.parse_args()

    regle = {"metrique": "latence p95 de GET /soumissions", "seuil_p95_ms": a.seuil_p95_ms,
             "duree_observation_s": a.duree, "min_requetes": a.min_requetes,
             "max_taux_erreur": a.max_taux_erreur,
             "charge": f"{a.concurrence} clients, pause {a.pause} s entre requêtes, identique pour les deux versions"}
    print("Règle :", json.dumps(regle, ensure_ascii=False))

    resultats = {}
    for nom, base in (("stable", a.stable), ("candidate", a.candidate)):
        print(f"Mesure de la version {nom} ({base}) pendant {a.duree} s…", flush=True)
        resultats[nom] = mesurer(base.rstrip("/") + "/soumissions", a.duree, a.concurrence, a.pause)
        print(f"  {json.dumps(resultats[nom], ensure_ascii=False)}", flush=True)

    c = resultats["candidate"]
    motifs = []
    if c["requetes"] < a.min_requetes:
        motifs.append(f"échantillon insuffisant ({c['requetes']} < {a.min_requetes})")
    if c["taux_erreur"] is None or c["taux_erreur"] > a.max_taux_erreur:
        motifs.append(f"taux d'erreur {c['taux_erreur']}")
    if c["p95_ms"] is None or c["p95_ms"] > a.seuil_p95_ms:
        motifs.append(f"p95 {c['p95_ms']} ms > seuil {a.seuil_p95_ms} ms")
    decision = "INTERROMPRE la candidate" if motifs else "PROMOUVOIR la candidate"

    if motifs and a.conteneur_candidat:
        subprocess.run(["docker", "stop", a.conteneur_candidat], capture_output=True)
    stable_accessible = repond(a.stable.rstrip("/") + "/health")
    candidate_accessible = repond(a.candidate.rstrip("/") + "/health")

    rapport = {
        "mode": "SIMULATION du déploiement progressif : deux conteneurs locaux sous la même charge",
        "horodatage": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
        "regle": regle, "mesures": resultats, "decision": decision, "motifs": motifs,
        "apres_decision": {"stable_accessible": stable_accessible,
                           "candidate_accessible": candidate_accessible},
    }
    with open(a.out, "w", encoding="utf-8") as f:
        json.dump(rapport, f, indent=2, ensure_ascii=False)
    print("Décision :", decision, "|", "; ".join(motifs) if motifs else "tous les critères respectés")
    print(f"Après décision : stable accessible={stable_accessible}, "
          f"candidate accessible={candidate_accessible}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
