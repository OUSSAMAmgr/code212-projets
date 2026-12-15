#!/usr/bin/env python3
"""Met en page des journaux de terminal (docs/preuves/*.log) en HTML lisible, pour les captures.

Usage : journal_html.py --titre "..." --sous-titre "..." --out page.html fichier1.log[:Titre] ...
"""
import argparse
import html
import pathlib

GABARIT = """<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>{titre}</title>
<style>
body{{font-family:Segoe UI,Arial,sans-serif;background:#F5F6F2;color:#1B2433;margin:32px}}
h1{{font-size:26px;margin:0 0 4px}} .st{{color:#4A5568;margin:0 0 20px;font-size:15px}}
h2{{font-size:17px;margin:22px 0 8px;color:#0F7C70}}
pre{{background:#0E1726;color:#E6ECF3;padding:16px 18px;border-radius:10px;font:14px/1.5 Consolas,monospace;
white-space:pre-wrap;word-break:break-all;margin:0}}
.ok{{color:#4FD1C1;font-weight:bold}} .ko{{color:#FF9B6A;font-weight:bold}} .add{{color:#7EE787}} .del{{color:#FF9B9B}}
</style></head><body><h1>{titre}</h1><p class="st">{sous_titre}</p>{sections}</body></html>"""

MOTS_OK = ("READY", "PROMOTION ACCEPT", "PROMOUVOIR", "ok", "SUCCESS")
MOTS_KO = ("DEPLOY_FAILED", "REFUS", "INTERROMPRE", "FAILURE", "BLOQU")


def colorer(ligne):
    texte = html.escape(ligne)
    if ligne.startswith("+") and not ligne.startswith("+++"):
        return f'<span class="add">{texte}</span>'
    if ligne.startswith("-") and not ligne.startswith("---"):
        return f'<span class="del">{texte}</span>'
    if any(m in ligne for m in MOTS_KO):
        return f'<span class="ko">{texte}</span>'
    if any(m in ligne for m in MOTS_OK[:3]):
        return f'<span class="ok">{texte}</span>'
    return texte


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--titre", required=True)
    p.add_argument("--sous-titre", default="")
    p.add_argument("--out", required=True)
    p.add_argument("fichiers", nargs="+")
    a = p.parse_args()
    sections = []
    for entree in a.fichiers:
        chemin, _, titre = entree.partition(":")
        if len(chemin) == 1 and titre:  # lettre de lecteur Windows (C:\...)
            reste, _, titre = titre.partition(":")
            chemin = chemin + ":" + reste
        contenu = pathlib.Path(chemin).read_text(encoding="utf-8", errors="replace").rstrip()
        corps = "\n".join(colorer(l) for l in contenu.splitlines())
        sections.append(f"<h2>{html.escape(titre or pathlib.Path(chemin).name)}</h2><pre>{corps}</pre>")
    pathlib.Path(a.out).write_text(GABARIT.format(titre=html.escape(a.titre),
                                                  sous_titre=html.escape(a.sous_titre),
                                                  sections="".join(sections)), encoding="utf-8")
    print(a.out)


if __name__ == "__main__":
    main()
