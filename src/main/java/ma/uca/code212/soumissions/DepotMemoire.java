package ma.uca.code212.soumissions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dépôt en mémoire, utilisé par la démonstration et les tests unitaires. */
public final class DepotMemoire implements DepotSoumissions {
    private final Map<Long, Soumission> soumissions = new LinkedHashMap<>();
    private long prochainId = 1;

    @Override
    public synchronized Soumission creer(String projet, String version, String sha) {
        boolean dejaSoumise = soumissions.values().stream()
            .anyMatch(s -> s.projet().equals(projet) && s.sha().equals(sha));
        if (dejaSoumise) {
            throw new IllegalStateException("Révision déjà soumise pour ce projet : " + sha);
        }
        var soumission = Soumission.nouvelle(prochainId++, projet, version, sha);
        soumissions.put(soumission.id(), soumission);
        return soumission;
    }

    @Override
    public synchronized Optional<Soumission> trouver(long id) {
        return Optional.ofNullable(soumissions.get(id));
    }

    @Override
    public synchronized Soumission enregistrer(Soumission soumission) {
        if (!soumissions.containsKey(soumission.id())) {
            throw new IllegalArgumentException("Soumission inconnue : " + soumission.id());
        }
        soumissions.put(soumission.id(), soumission);
        return soumission;
    }

    @Override
    public synchronized List<Soumission> lister() {
        var liste = new ArrayList<>(soumissions.values());
        liste.sort(Comparator.comparingLong(Soumission::id));
        return List.copyOf(liste);
    }
}
