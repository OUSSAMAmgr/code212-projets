#!/usr/bin/env python3
"""Chantier 03 : contrôle avant promotion.

Résout dans le registre le digest de l'image candidate et le compare au digest attesté par le
manifeste de provenance du build courant. Sort en erreur (code 1) en cas de différence.
"""
import argparse
import json
import sys
import urllib.request

ACCEPT = ", ".join([
    "application/vnd.oci.image.index.v1+json",
    "application/vnd.docker.distribution.manifest.list.v2+json",
    "application/vnd.oci.image.manifest.v1+json",
    "application/vnd.docker.distribution.manifest.v2+json",
])


def digest_du_registre(registre, reference):
    """reference = depot:tag ou depot@sha256:..., sans le préfixe d'hôte."""
    if "@" in reference:
        depot, version = reference.split("@", 1)
    else:
        depot, version = reference.rsplit(":", 1)
    url = f"{registre.rstrip('/')}/v2/{depot}/manifests/{version}"
    requete = urllib.request.Request(url, method="HEAD", headers={"Accept": ACCEPT})
    with urllib.request.urlopen(requete, timeout=10) as reponse:
        return reponse.headers["Docker-Content-Digest"]


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--provenance", required=True)
    p.add_argument("--candidate", required=True, help="image soumise, ex. code212-projets:abc123")
    p.add_argument("--registry", required=True, help="ex. http://registry:5000")
    p.add_argument("--sha", required=True, help="SHA du commit en cours de promotion")
    a = p.parse_args()

    with open(a.provenance, encoding="utf-8") as f:
        provenance = json.load(f)
    attendu = provenance["sujet"]["digest"]
    observe = digest_du_registre(a.registry, a.candidate)

    print(f"Image candidate      : {a.candidate}")
    print(f"Digest observé       : {observe}")
    print(f"Digest attesté       : {attendu}")
    print(f"Commit attesté       : {provenance['source']['commit']}")
    print(f"Build attesté        : {provenance['build']['job']} #{provenance['build']['numero']}")

    erreurs = []
    if provenance["source"]["commit"] != a.sha:
        erreurs.append("le manifeste ne concerne pas le commit en cours")
    if observe != attendu:
        erreurs.append("le digest de l'image candidate diffère du digest attesté")
    if erreurs:
        print("REFUS DE PROMOTION : " + " ; ".join(erreurs))
        return 1
    print("PROMOTION ACCEPTÉE : l'image candidate est celle du build validé.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
