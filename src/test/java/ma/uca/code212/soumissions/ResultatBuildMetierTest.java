package ma.uca.code212.soumissions;

import static ma.uca.code212.soumissions.DemoParcours.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Chantier 02, à côté du contrat : le contrat garantit la forme de la réponse, ce test garantit la
 * règle métier. Un résultat lu chez le fournisseur pour un autre SHA ne peut pas valider la soumission.
 */
class ResultatBuildMetierTest {
    private FournisseurResultatBuild fournisseur;
    private ClientResultatBuild client;
    private ServiceSoumissions service;

    @BeforeEach
    void demarrer() throws Exception {
        fournisseur = new FournisseurResultatBuild(0);
        client = new ClientResultatBuild("http://127.0.0.1:" + fournisseur.port());
        service = new ServiceSoumissions(new DepotMemoire());
    }

    @AfterEach
    void arreter() {
        fournisseur.close();
    }

    @Test
    void unResultatPubliePourUnAutreShaEstRefuse() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        fournisseur.publier(new ResultatBuild(SHA_V1, 41, true));

        var resultatAutreSha = client.recuperer(SHA_V1);
        assertThrows(IllegalArgumentException.class,
            () -> service.enregistrerBuild(v2.id(), resultatAutreSha));
        assertEquals(Statut.VERIFYING, service.lister().get(0).statut());
    }

    @Test
    void leResultatDuBonShaVerifieLaSoumission() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        fournisseur.publier(new ResultatBuild(SHA_V2, 42, true));

        var apres = service.enregistrerBuild(v2.id(), client.recuperer(SHA_V2));
        assertEquals(Statut.VERIFIED, apres.statut());
        assertEquals(42L, apres.buildNumber());
    }

    @Test
    void uneReponseSansCommitEstInexploitable() {
        assertThrows(IllegalStateException.class,
            () -> ClientResultatBuild.lire("{\"buildNumber\":42,\"passed\":true}"));
    }
}
