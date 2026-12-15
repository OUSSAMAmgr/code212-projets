package ma.uca.code212.soumissions;

import java.util.List;
import java.util.Optional;

/** Stockage des soumissions : en mémoire pour la démo, PostgreSQL au chantier 01. */
public interface DepotSoumissions {

    /** Crée une soumission VERIFYING ; refuse un couple projet/révision déjà soumis. */
    Soumission creer(String projet, String version, String sha);

    Optional<Soumission> trouver(long id);

    /** Enregistre le nouvel état d'une soumission existante. */
    Soumission enregistrer(Soumission soumission);

    List<Soumission> lister();
}
