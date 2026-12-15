package ma.uca.code212.soumissions;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StatutTest {

    @Test
    void lesEtatsFinauxNOntPasDeSuivant() {
        assertTrue(Statut.TO_FIX.suivantsAutorises().isEmpty());
        assertTrue(Statut.READY.suivantsAutorises().isEmpty());
        assertTrue(Statut.DEPLOY_FAILED.suivantsAutorises().isEmpty());
    }

    @Test
    void onNeSautePasLaVerification() {
        assertFalse(Statut.VERIFYING.peutPasserA(Statut.DEPLOYING));
        assertFalse(Statut.VERIFYING.peutPasserA(Statut.READY));
        assertTrue(Statut.VERIFIED.peutPasserA(Statut.DEPLOYING));
    }

    @Test
    void unLabelSurUneSoumissionNonReadyEstImpossible() {
        assertThrows(IllegalStateException.class, () -> new Soumission(1, "p", "V1",
            "abcdef1", Statut.VERIFIED, 1L, null, "Label"));
    }

    @Test
    void unShaMalFormeEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> Soumission.nouvelle(1, "p", "V1", "pas-un-sha"));
    }
}
