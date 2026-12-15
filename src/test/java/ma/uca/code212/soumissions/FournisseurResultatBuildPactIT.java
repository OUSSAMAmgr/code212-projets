package ma.uca.code212.soumissions;

import static ma.uca.code212.soumissions.DemoParcours.SHA_V2;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

/** Chantier 02, côté fournisseur : rejoue le contrat généré par le consommateur. */
@Provider("jenkins-resultats")
@PactFolder("target/pacts")
class FournisseurResultatBuildPactIT {
    private static FournisseurResultatBuild fournisseur;

    @BeforeAll
    static void demarrer() throws Exception {
        fournisseur = new FournisseurResultatBuild(0);
    }

    @AfterAll
    static void arreter() {
        fournisseur.close();
    }

    @BeforeEach
    void cibler(PactVerificationContext contexte) {
        contexte.setTarget(new HttpTestTarget("127.0.0.1", fournisseur.port()));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifierLeContrat(PactVerificationContext contexte) {
        contexte.verifyInteraction();
    }

    @State("le build 42 du commit V2 a réussi")
    void build42Reussi() {
        fournisseur.vider();
        fournisseur.publier(new ResultatBuild(SHA_V2, 42, true));
    }
}
