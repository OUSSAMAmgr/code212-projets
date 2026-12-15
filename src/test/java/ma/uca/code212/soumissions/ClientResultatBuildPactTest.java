package ma.uca.code212.soumissions;

import static ma.uca.code212.soumissions.DemoParcours.SHA_V2;
import static org.junit.jupiter.api.Assertions.*;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Chantier 02, côté consommateur : génère target/pacts/code212-soumissions-jenkins-resultats.json. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "jenkins-resultats")
class ClientResultatBuildPactTest {

    @Pact(consumer = "code212-soumissions")
    V4Pact resultatDuBuild(PactDslWithProvider builder) {
        return builder
            .given("le build 42 du commit V2 a réussi")
            .uponReceiving("une demande du résultat de build de V2")
                .method("GET")
                .path("/builds/" + SHA_V2)
            .willRespondWith()
                .status(200)
                .body(new PactDslJsonBody()
                    .stringValue("commit", SHA_V2)
                    .integerType("buildNumber", 42)
                    .booleanType("passed", true))
            .toPact(V4Pact.class);
    }

    @Test
    void leClientLitCommitBuildNumberEtPassed(MockServer serveur) {
        var resultat = new ClientResultatBuild(serveur.getUrl()).recuperer(SHA_V2);
        assertEquals(SHA_V2, resultat.commit());
        assertEquals(42, resultat.buildNumber());
        assertTrue(resultat.passed());
    }
}
