#!/usr/bin/env python3
"""Chantier 04 : synchronisation GitOps SIMULÉE (mode sans cluster).

Joue le rôle d'Argo CD sur la machine locale :
  1. lit la révision Git de configuration et rend l'overlay de recette (kubectl kustomize, hors ligne) ;
  2. extrait l'image déclarée par digest ;
  3. (re)lance le conteneur de recette avec exactement cette référence ;
  4. vérifie /health et relève l'image réellement lancée ;
  5. ajoute une ligne JSON au journal de recette.
"""
import argparse
import datetime
import json
import re
import subprocess
import sys
import time
import urllib.request


def executer(*commande):
    return subprocess.run(commande, check=True, capture_output=True, text=True).stdout.strip()


def sante(url, essais=30):
    for _ in range(essais):
        try:
            with urllib.request.urlopen(url, timeout=2) as r:
                corps = r.read().decode().strip()
                if r.status == 200 and corps == "ok":
                    return True, corps
        except OSError:
            pass
        time.sleep(1)
    return False, "pas de réponse ok"


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--overlay", default="deploy/k8s/overlays/recette")
    p.add_argument("--conteneur", default="code212-recette")
    p.add_argument("--port", type=int, default=18081)
    p.add_argument("--journal", default="docs/preuves/C04-recette.jsonl")
    a = p.parse_args()

    revision = executer("git", "rev-parse", "HEAD")
    revision_overlay = executer("git", "log", "-1", "--format=%H", "--", a.overlay)
    rendu = executer("kubectl", "kustomize", a.overlay)
    images = re.findall(r"^\s*image:\s*(\S+)\s*$", rendu, re.MULTILINE)
    if len(images) != 1 or "@sha256:" not in images[0]:
        sys.exit(f"Overlay invalide : une image par digest attendue, trouvé {images}")
    image = images[0]
    digest_declare = image.split("@", 1)[1]

    print(f"Révision Git de configuration : {revision}")
    print(f"Dernier commit de l'overlay   : {revision_overlay}")
    print(f"Image déclarée                : {image}")

    debut = datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")
    subprocess.run(["docker", "rm", "-f", a.conteneur], capture_output=True)
    executer("docker", "run", "-d", "--name", a.conteneur, "-p", f"127.0.0.1:{a.port}:8080",
             "--label", f"code212.config-revision={revision}", image)
    ok, detail = sante(f"http://127.0.0.1:{a.port}/health")

    image_lancee = executer("docker", "inspect", "--format", "{{.Config.Image}}", a.conteneur)
    repo_digests = executer("docker", "image", "inspect", "--format", "{{json .RepoDigests}}", image)
    etiquettes = json.loads(executer("docker", "image", "inspect", "--format",
                                     "{{json .Config.Labels}}", image) or "{}") or {}
    digest_lance = image_lancee.split("@", 1)[1] if "@" in image_lancee else None
    conforme = ok and digest_lance == digest_declare

    entree = {
        "debut": debut,
        "horodatage": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
        "revision_applicative": etiquettes.get("org.opencontainers.image.revision"),
        "build": etiquettes.get("ma.uca.code212.build"),
        "evenement": "recette",
        "mode": "SIMULATION sans cluster (docker run pour Argo CD)",
        "revision_config": revision,
        "revision_overlay": revision_overlay,
        "image_declaree": image,
        "image_lancee": image_lancee,
        "repo_digests": json.loads(repo_digests),
        "sante": detail,
        "resultat": "READY" if conforme else "DEPLOY_FAILED",
    }
    with open(a.journal, "a", encoding="utf-8") as f:
        f.write(json.dumps(entree, ensure_ascii=False) + "\n")

    print(f"Image réellement lancée       : {image_lancee}")
    print(f"Santé /health                 : {detail}")
    print(f"Résultat de recette           : {entree['resultat']}")
    return 0 if conforme else 1


if __name__ == "__main__":
    sys.exit(main())
