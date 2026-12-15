#!/usr/bin/env python3
"""Chantier 06 : compare les durées des runs « avant » et « après » une amélioration du pipeline.

Lit docs/preuves/C06-runs.csv (etiquette,run,build,revision), interroge l'API wfapi de Jenkins
(lecture anonyme locale) et produit un CSV de mesures, un résumé JSON et une page HTML.
"""
import argparse
import csv
import html
import json
import statistics
import urllib.request


def run_jenkins(base, job, numero):
    with urllib.request.urlopen(f"{base}/job/{job}/{numero}/wfapi/describe", timeout=15) as r:
        d = json.load(r)
    etapes = {}
    for s in d["stages"]:
        etapes[s["name"]] = round(s["durationMillis"] / 1000, 1)
    return {"build": numero, "statut": d["status"], "total_s": round(d["durationMillis"] / 1000, 1),
            "etapes": etapes}


def resume(valeurs):
    return {"n": len(valeurs), "moyenne_s": round(statistics.mean(valeurs), 1),
            "mediane_s": round(statistics.median(valeurs), 1),
            "min_s": min(valeurs), "max_s": max(valeurs),
            "ecart_type_s": round(statistics.stdev(valeurs), 1) if len(valeurs) > 1 else None}


def barres(mesures):
    hauteur, largeur_barre, ecart = 220, 46, 18
    vmax = max(m["total_s"] for m in mesures) * 1.15
    largeur = 60 + len(mesures) * (largeur_barre + ecart)
    elements = [f'<line x1="50" y1="{hauteur}" x2="{largeur}" y2="{hauteur}" stroke="#4A5568"/>']
    for i, m in enumerate(mesures):
        h = m["total_s"] / vmax * (hauteur - 20)
        x = 60 + i * (largeur_barre + ecart)
        couleur = "#4A5568" if m["etiquette"] == "avant" else "#0F7C70"
        elements.append(f'<rect x="{x}" y="{hauteur - h:.0f}" width="{largeur_barre}" height="{h:.0f}" fill="{couleur}"/>')
        elements.append(f'<text x="{x + largeur_barre / 2}" y="{hauteur - h - 6:.0f}" font-size="12" text-anchor="middle">{m["total_s"]:.0f} s</text>')
        elements.append(f'<text x="{x + largeur_barre / 2}" y="{hauteur + 16}" font-size="11" text-anchor="middle">#{m["build"]}</text>')
        elements.append(f'<text x="{x + largeur_barre / 2}" y="{hauteur + 30}" font-size="11" text-anchor="middle" fill="{couleur}">{m["etiquette"]}</text>')
    return (f'<svg width="{largeur + 20}" height="{hauteur + 40}" role="img" '
            f'aria-label="Durée totale de chaque build de mesure">{"".join(elements)}</svg>')


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--runs", default="docs/preuves/C06-runs.csv")
    p.add_argument("--jenkins", default="http://127.0.0.1:8090")
    p.add_argument("--job", default="code212-projets")
    p.add_argument("--csv", default="docs/preuves/C06-mesures-runs.csv")
    p.add_argument("--json", default="docs/preuves/C06-comparaison.json")
    p.add_argument("--html", default="docs/preuves/html/C06-comparaison.html")
    p.add_argument("--contexte", default="")
    p.add_argument("--conclusion", default="")
    a = p.parse_args()

    with open(a.runs, encoding="utf-8") as f:
        runs = list(csv.DictReader(f))
    mesures = []
    for r in runs:
        m = run_jenkins(a.jenkins, a.job, int(r["build"]))
        m.update(etiquette=r["etiquette"], revision=r["revision"][:7])
        mesures.append(m)

    groupes = {e: resume([m["total_s"] for m in mesures if m["etiquette"] == e]) for e in ("avant", "apres")
               if any(m["etiquette"] == e for m in mesures)}
    gain = None
    if "avant" in groupes and "apres" in groupes:
        gain = round(groupes["avant"]["mediane_s"] - groupes["apres"]["mediane_s"], 1)

    with open(a.csv, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["etiquette", "build", "revision", "statut", "total_s", "etapes"])
        for m in mesures:
            w.writerow([m["etiquette"], m["build"], m["revision"], m["statut"], m["total_s"],
                        "; ".join(f"{k}={v}" for k, v in m["etapes"].items())])
    resultat = {"groupes": groupes, "gain_median_s": gain, "mesures": mesures, "contexte": a.contexte, "conclusion": a.conclusion}
    with open(a.json, "w", encoding="utf-8") as f:
        json.dump(resultat, f, indent=2, ensure_ascii=False)

    lignes = "".join(
        f"<tr><td>{m['etiquette']}</td><td>#{m['build']}</td><td>{m['revision']}</td><td>{m['statut']}</td>"
        f"<td><b>{m['total_s']}</b></td><td>{html.escape('; '.join(f'{k} {v}' for k, v in m['etapes'].items()))}</td></tr>"
        for m in mesures)
    synth = "".join(
        f"<tr><td>{e}</td><td>{g['n']}</td><td>{g['mediane_s']}</td><td>{g['moyenne_s']}</td>"
        f"<td>{g['min_s']} – {g['max_s']}</td><td>{g['ecart_type_s']}</td></tr>" for e, g in groupes.items())
    page = f"""<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>C06 comparaison</title>
<style>body{{font-family:Segoe UI,Arial,sans-serif;margin:28px;color:#1B2433;background:#F5F6F2}}
table{{border-collapse:collapse;margin:8px 0 18px;font-size:13px}}th{{background:#0E1726;color:#fff;padding:6px 9px;text-align:left}}
td{{border-bottom:1px solid #DDE2E8;padding:5px 9px;vertical-align:top}}h1{{font-size:22px}}h2{{font-size:16px;color:#0F7C70}}
.st{{color:#4A5568}}</style></head><body>
<h1>Chantier 06 — Durée du pipeline avant / après amélioration</h1>
<p class="st">{html.escape(a.contexte)}</p>
<h2>Synthèse (secondes)</h2>
<table><tr><th>Groupe</th><th>n</th><th>Médiane</th><th>Moyenne</th><th>Min – max</th><th>Écart-type</th></tr>{synth}</table>
<p><b>Écart des médianes (avant − après) : {gain} s</b></p>
<p>{html.escape(a.conclusion)}</p>
{barres(mesures)}
<h2>Détail par build (durée totale et par stage, s)</h2>
<table><tr><th>Groupe</th><th>Build</th><th>Révision</th><th>Statut</th><th>Total</th><th>Stages</th></tr>{lignes}</table>
</body></html>"""
    with open(a.html, "w", encoding="utf-8") as f:
        f.write(page)
    print(json.dumps({"groupes": groupes, "gain_median_s": gain}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
