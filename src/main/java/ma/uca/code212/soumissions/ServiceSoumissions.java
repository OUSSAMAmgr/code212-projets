package ma.uca.code212.soumissions;

import java.util.List;

/**
 * Règles du parcours : chaque étape vérifie l'état courant et le lien avec le commit soumis.
 * VERIFYING -> TO_FIX | VERIFIED -> DEPLOYING -> READY | DEPLOY_FAILED, label uniquement sur READY.
 */
public final class ServiceSoumissions {
    private final DepotSoumissions depot;

    public ServiceSoumissions(DepotSoumissions depot) {
        this.depot = depot;
    }

    /** L'équipe soumet une version en indiquant le SHA du commit. */
    public Soumission soumettre(String projet, String version, String sha) {
        return depot.creer(projet, version, sha);
    }

    /** Jenkins publie le résultat de la révision construite. */
    public Soumission enregistrerBuild(long id, ResultatBuild resultat) {
        var soumission = charger(id);
        if (!soumission.sha().equals(resultat.commit())) {
            throw new IllegalArgumentException("Build " + resultat.buildNumber()
                + " associé au commit " + resultat.commit()
                + " et non au commit soumis " + soumission.sha());
        }
        var attendu = resultat.passed() ? Statut.VERIFIED : Statut.TO_FIX;
        boolean repetition = soumission.statut() == attendu
            && Long.valueOf(resultat.buildNumber()).equals(soumission.buildNumber());
        if (repetition) {
            return soumission;
        }
        return depot.enregistrer(soumission.avecStatut(attendu).avecBuild(resultat.buildNumber()));
    }

    /** L'encadrant autorise l'image attestée : le digest approuvé est conservé. */
    public Soumission autoriserDeploiement(long id, String digestApprouve) {
        if (!Soumission.digestValide(digestApprouve)) {
            throw new IllegalArgumentException("Digest approuvé invalide : " + digestApprouve);
        }
        var soumission = charger(id);
        return depot.enregistrer(soumission.avecStatut(Statut.DEPLOYING).avecDigest(digestApprouve));
    }

    /** La recette compare le digest observé au digest approuvé et contrôle la santé du service. */
    public Soumission confirmerRecette(long id, String digestObserve, boolean serviceSain) {
        var soumission = charger(id);
        boolean conforme = serviceSain && soumission.digest() != null
            && soumission.digest().equals(digestObserve);
        var cible = conforme ? Statut.READY : Statut.DEPLOY_FAILED;
        return depot.enregistrer(soumission.avecStatut(cible));
    }

    /** Le validateur de démo attribue le Product Label, uniquement à une version READY. */
    public Soumission attribuerLabel(long id, String label) {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Label obligatoire");
        }
        var soumission = charger(id);
        if (soumission.statut() != Statut.READY) {
            throw new IllegalStateException("Product Label refusé : la soumission est "
                + soumission.statut() + ", READY attendu");
        }
        return depot.enregistrer(soumission.avecLabel(label));
    }

    public List<Soumission> lister() {
        return depot.lister();
    }

    private Soumission charger(long id) {
        return depot.trouver(id)
            .orElseThrow(() -> new IllegalArgumentException("Soumission inconnue : " + id));
    }
}
