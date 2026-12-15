package ma.uca.code212.soumissions;

import static ma.uca.code212.soumissions.DemoParcours.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ServiceSoumissionsTest {
    private final ServiceSoumissions service = new ServiceSoumissions(new DepotMemoire());

    @Test
    void uneNouvelleSoumissionEstVerifying() {
        var v1 = service.soumettre(PROJET, "V1", SHA_V1);
        assertEquals(Statut.VERIFYING, v1.statut());
        assertEquals(SHA_V1, v1.sha());
    }

    @Test
    void unBuildEnEchecPasseLaSoumissionEnToFix() {
        var v1 = service.soumettre(PROJET, "V1", SHA_V1);
        var apres = service.enregistrerBuild(v1.id(), new ResultatBuild(SHA_V1, 1, false));
        assertEquals(Statut.TO_FIX, apres.statut());
        assertEquals(1L, apres.buildNumber());
    }

    @Test
    void unBuildAssocieAUnAutreShaEstRefuse() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        var erreur = assertThrows(IllegalArgumentException.class, () ->
            service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V1, 2, true)));
        assertTrue(erreur.getMessage().contains("non au commit soumis"));
        assertEquals(Statut.VERIFYING, service.lister().get(0).statut());
    }

    @Test
    void repeterLeMemeResultatNeChangeRien() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        var premier = service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        var second = service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        assertEquals(premier, second);
    }

    @Test
    void unResultatContradictoireApresVerificationEstRefuse() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        assertThrows(IllegalStateException.class, () ->
            service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 3, false)));
    }

    @Test
    void laMemeRevisionNePeutPasEtreSoumiseDeuxFois() {
        service.soumettre(PROJET, "V1", SHA_V1);
        assertThrows(IllegalStateException.class, () -> service.soumettre(PROJET, "V1-bis", SHA_V1));
    }

    @Test
    void leDeploiementExigeUneSoumissionVerifiee() {
        var v1 = service.soumettre(PROJET, "V1", SHA_V1);
        service.enregistrerBuild(v1.id(), new ResultatBuild(SHA_V1, 1, false));
        assertThrows(IllegalStateException.class, () -> service.autoriserDeploiement(v1.id(), DIGEST_V2));
    }

    @Test
    void leParcoursNominalMeneV2AReadyAvecLeDigestApprouve() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        assertEquals(Statut.DEPLOYING, service.autoriserDeploiement(v2.id(), DIGEST_V2).statut());
        var ready = service.confirmerRecette(v2.id(), DIGEST_V2, true);
        assertEquals(Statut.READY, ready.statut());
        assertEquals(DIGEST_V2, ready.digest());
    }

    @Test
    void unDigestObserveDifferentDonneDeployFailed() {
        var v3 = service.soumettre(PROJET, "V3", SHA_V3);
        service.enregistrerBuild(v3.id(), new ResultatBuild(SHA_V3, 3, true));
        service.autoriserDeploiement(v3.id(), DIGEST_V3);
        assertEquals(Statut.DEPLOY_FAILED, service.confirmerRecette(v3.id(), DIGEST_AUTRE, true).statut());
    }

    @Test
    void leLabelEstRefuseHorsReady() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        assertThrows(IllegalStateException.class, () -> service.attribuerLabel(v2.id(), "Label"));
    }

    @Test
    void laDemoReproduitLeParcoursV1V2V3() {
        DemoParcours.executer(service);
        var liste = service.lister();
        assertEquals(Statut.TO_FIX, liste.get(0).statut());
        assertEquals(Statut.READY, liste.get(1).statut());
        assertEquals("Product Label Code 212", liste.get(1).label());
        assertEquals(SHA_V2, liste.get(1).sha());
        assertEquals(DIGEST_V2, liste.get(1).digest());
        assertEquals(Statut.DEPLOY_FAILED, liste.get(2).statut());
        assertNull(liste.get(2).label());
    }
}
