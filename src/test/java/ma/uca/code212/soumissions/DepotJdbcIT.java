package ma.uca.code212.soumissions;

import static ma.uca.code212.soumissions.DemoParcours.*;
import static org.junit.jupiter.api.Assertions.*;

import java.sql.DriverManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Chantier 01 : persistance testée sur un PostgreSQL éphémère lancé par Testcontainers. */
@Testcontainers
class DepotJdbcIT {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private DepotJdbc depot;
    private ServiceSoumissions service;

    @BeforeAll
    static void migrer() {
        int executees = Migrations.appliquer(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
            POSTGRES.getPassword());
        System.out.println("Migrations Flyway appliquées : " + executees);
    }

    @BeforeEach
    void viderLaTable() throws Exception {
        try (var c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
            POSTGRES.getPassword()); var s = c.createStatement()) {
            s.execute("TRUNCATE soumission RESTART IDENTITY");
        }
        depot = new DepotJdbc(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        service = new ServiceSoumissions(depot);
    }

    @Test
    void v1EtV2SontConserveesSeparement() {
        var v1 = service.soumettre(PROJET, "V1", SHA_V1);
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v1.id(), new ResultatBuild(SHA_V1, 1, false));
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));

        assertEquals(2, depot.lister().size());
        assertEquals(Statut.TO_FIX, depot.trouver(v1.id()).orElseThrow().statut());
        assertEquals(Statut.VERIFIED, depot.trouver(v2.id()).orElseThrow().statut());
        assertEquals(SHA_V2, depot.trouver(v2.id()).orElseThrow().sha());
    }

    @Test
    void lUniciteProjetRevisionEstImposeeParLaBase() {
        service.soumettre(PROJET, "V1", SHA_V1);
        assertThrows(IllegalStateException.class, () -> service.soumettre(PROJET, "V1-bis", SHA_V1));
        assertDoesNotThrow(() -> service.soumettre("autre-projet", "V1", SHA_V1));
    }

    @Test
    void unBuildAssocieAUnAutreShaEstRejeteEtNeModifieRien() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        assertThrows(IllegalArgumentException.class, () ->
            service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V1, 7, true)));
        var relue = depot.trouver(v2.id()).orElseThrow();
        assertEquals(Statut.VERIFYING, relue.statut());
        assertNull(relue.buildNumber());
    }

    @Test
    void repeterLeMemeResultatDonneLeMemeEtatPersiste() {
        var v2 = service.soumettre(PROJET, "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        var avant = depot.trouver(v2.id()).orElseThrow();
        service.enregistrerBuild(v2.id(), new ResultatBuild(SHA_V2, 2, true));
        assertEquals(avant, depot.trouver(v2.id()).orElseThrow());
    }

    @Test
    void leParcoursCompletPersisteDigestEtLabel() {
        DemoParcours.executer(service);
        var liste = depot.lister();
        assertEquals(Statut.TO_FIX, liste.get(0).statut());
        assertEquals(Statut.READY, liste.get(1).statut());
        assertEquals(DIGEST_V2, liste.get(1).digest());
        assertEquals("Product Label Code 212", liste.get(1).label());
        assertEquals(Statut.DEPLOY_FAILED, liste.get(2).statut());
    }
}
