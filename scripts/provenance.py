#!/usr/bin/env python3
"""Chantier 03 : manifeste de provenance produit par le job de confiance.

Variante documentée de l'attestation : le registre de TP (registry:2) ne stocke pas d'attestation
signée, donc Jenkins écrit ce manifeste, l'archive avec une empreinte (fingerprint) et le relit
avant toute promotion. Il lie le SHA du commit, le build et le digest de l'image publiée.
"""
import argparse
import datetime
import hashlib
import json
import pathlib


def sha256_fichier(chemin):
    empreinte = hashlib.sha256()
    with open(chemin, "rb") as f:
        for bloc in iter(lambda: f.read(65536), b""):
            empreinte.update(bloc)
    return empreinte.hexdigest()


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--sha", required=True)
    p.add_argument("--job", required=True)
    p.add_argument("--build", required=True)
    p.add_argument("--image", required=True, help="dépôt de l'image, sans tag")
    p.add_argument("--digest", required=True, help="sha256:... relevé dans le registre")
    p.add_argument("--jar", required=True)
    p.add_argument("--sbom", required=True)
    p.add_argument("--out", required=True)
    a = p.parse_args()

    if not a.digest.startswith("sha256:") or len(a.digest) != 71:
        raise SystemExit(f"Digest invalide : {a.digest}")

    manifeste = {
        "type": "code212/provenance-v1",
        "sujet": {"image": a.image, "digest": a.digest, "reference": f"{a.image}@{a.digest}"},
        "source": {"commit": a.sha},
        "build": {"job": a.job, "numero": int(a.build)},
        "artefacts": {
            "jar": {"chemin": a.jar, "sha256": sha256_fichier(a.jar)},
            "sbom": {"chemin": a.sbom, "format": "CycloneDX JSON",
                     "perimetre": "JAR et dependances Maven runtime (hors image de base)",
                     "sha256": sha256_fichier(a.sbom)},
        },
        "genere_le": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
    }
    pathlib.Path(a.out).write_text(json.dumps(manifeste, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(manifeste, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
