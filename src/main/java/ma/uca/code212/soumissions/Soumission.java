package ma.uca.code212.soumissions;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Une version soumise au Centre Code 212 : un projet, un commit Git précis et ce qui en découle
 * (résultat de build, digest d'image approuvé, Product Label).
 */
public record Soumission(long id, String projet, String version, String sha, Statut statut,
                         Long buildNumber, String digest, String label) {

    private static final Pattern SHA = Pattern.compile("[0-9a-f]{7,40}");
    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}");

    public Soumission {
        if (projet == null || projet.isBlank()) {
            throw new IllegalArgumentException("Projet obligatoire");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Version obligatoire");
        }
        if (sha == null || !SHA.matcher(sha).matches()) {
            throw new IllegalArgumentException("SHA de commit invalide : " + sha);
        }
        Objects.requireNonNull(statut, "Statut obligatoire");
        if (digest != null && !DIGEST.matcher(digest).matches()) {
            throw new IllegalArgumentException("Digest invalide : " + digest);
        }
        if (label != null && statut != Statut.READY) {
            throw new IllegalStateException("Un Product Label exige le statut READY");
        }
    }

    public static Soumission nouvelle(long id, String projet, String version, String sha) {
        return new Soumission(id, projet, version, sha, Statut.VERIFYING, null, null, null);
    }

    public static boolean digestValide(String digest) {
        return digest != null && DIGEST.matcher(digest).matches();
    }

    Soumission avecStatut(Statut cible) {
        if (!statut.peutPasserA(cible)) {
            throw new IllegalStateException("Transition interdite : " + statut + " -> " + cible);
        }
        return new Soumission(id, projet, version, sha, cible, buildNumber, digest, label);
    }

    Soumission avecBuild(long numero) {
        return new Soumission(id, projet, version, sha, statut, numero, digest, label);
    }

    Soumission avecDigest(String nouveauDigest) {
        return new Soumission(id, projet, version, sha, statut, buildNumber, nouveauDigest, label);
    }

    Soumission avecLabel(String nouveauLabel) {
        return new Soumission(id, projet, version, sha, statut, buildNumber, digest, nouveauLabel);
    }

    @Override
    public String toString() {
        return projet + " " + version + " sha=" + sha + " statut=" + statut
            + " build=" + (buildNumber == null ? "-" : buildNumber)
            + " digest=" + (digest == null ? "-" : digest)
            + " label=" + (label == null ? "-" : label);
    }
}
