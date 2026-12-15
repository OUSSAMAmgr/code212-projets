#!/usr/bin/env python3
"""Chantier 04 : prépare la modification Git de l'overlay de recette.

Appelé par Jenkins APRÈS la vérification du digest (chantier 03) : écrit le kustomization.yaml
proposé, qui déclare l'image par digest. Le fichier est archivé par le build ; il n'est intégré
dans deploy/k8s/overlays/recette qu'après cette vérification (commit dédié).
"""
import argparse
import pathlib

MODELE = """apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
# Overlay de recette : généré par le build #{build} après vérification du digest.
resources:
  - ../../base
commonAnnotations:
  code212/revision-applicative: "{sha}"
  code212/build: "{build}"
images:
  - name: code212-projets
    newName: {depot}
    digest: {digest}
"""


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--sha", required=True)
    p.add_argument("--build", required=True)
    p.add_argument("--depot", default="localhost:5000/code212-projets")
    p.add_argument("--digest", required=True)
    p.add_argument("--out", required=True)
    a = p.parse_args()
    if not a.digest.startswith("sha256:") or len(a.digest) != 71:
        raise SystemExit(f"Digest invalide : {a.digest}")
    contenu = MODELE.format(sha=a.sha, build=a.build, depot=a.depot, digest=a.digest)
    pathlib.Path(a.out).write_text(contenu, encoding="utf-8")
    print(contenu)


if __name__ == "__main__":
    main()
