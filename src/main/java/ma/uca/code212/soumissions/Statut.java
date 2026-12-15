package ma.uca.code212.soumissions;

import java.util.EnumSet;
import java.util.Set;

/** États d'une soumission de version, du dépôt du SHA à la recette. */
public enum Statut {
    VERIFYING, TO_FIX, VERIFIED, DEPLOYING, READY, DEPLOY_FAILED;

    /** Transitions autorisées par le parcours de l'énoncé. */
    public Set<Statut> suivantsAutorises() {
        return switch (this) {
            case VERIFYING -> EnumSet.of(TO_FIX, VERIFIED);
            case VERIFIED -> EnumSet.of(DEPLOYING);
            case DEPLOYING -> EnumSet.of(READY, DEPLOY_FAILED);
            case TO_FIX, READY, DEPLOY_FAILED -> EnumSet.noneOf(Statut.class);
        };
    }

    public boolean peutPasserA(Statut cible) {
        return suivantsAutorises().contains(cible);
    }
}
