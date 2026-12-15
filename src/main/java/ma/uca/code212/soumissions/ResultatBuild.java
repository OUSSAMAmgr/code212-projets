package ma.uca.code212.soumissions;

/** Résultat publié par Jenkins pour une révision : le contrat porte commit, buildNumber et passed. */
public record ResultatBuild(String commit, long buildNumber, boolean passed) {
    public ResultatBuild {
        if (commit == null || commit.isBlank()) {
            throw new IllegalArgumentException("Commit obligatoire dans le résultat de build");
        }
        if (buildNumber <= 0) {
            throw new IllegalArgumentException("Numéro de build invalide");
        }
    }
}
