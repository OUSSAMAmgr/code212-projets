package ma.uca.code212.soumissions;

/** Rejoue le parcours de l'énoncé : V1 -> TO_FIX, V2 -> READY + label, V3 -> DEPLOY_FAILED. */
public final class DemoParcours {
    public static final String PROJET = "code212-projets";
    public static final String SHA_V1 = "1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b";
    public static final String SHA_V2 = "2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c";
    public static final String SHA_V3 = "3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d";
    public static final String DIGEST_V2 = "sha256:" + "a2".repeat(32);
    public static final String DIGEST_V3 = "sha256:" + "a3".repeat(32);
    public static final String DIGEST_AUTRE = "sha256:" + "ff".repeat(32);

    private DemoParcours() {}

    public static void executer(ServiceSoumissions service) {
        var v1 = service.soumettre(PROJET, "V1", SHA_V1);
        service.enregistrerBuild(v1.id(), new ResultatBuild(SHA_V1, 1, false));

        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        service.autoriserDeploiement(v2.id(), DIGEST_V2);
        service.confirmerRecette(v2.id(), DIGEST_V2, true);
        service.attribuerLabel(v2.id(), "Product Label Code 212");

        var v3 = service.soumettre(PROJET, "V3", SHA_V3);
        service.enregistrerBuild(v3.id(), new ResultatBuild(SHA_V3, 3, true));
        service.autoriserDeploiement(v3.id(), DIGEST_V3);
        service.confirmerRecette(v3.id(), DIGEST_AUTRE, false);
    }
}
