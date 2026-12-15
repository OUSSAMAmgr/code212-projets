package ma.uca.code212.soumissions;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dépôt PostgreSQL des soumissions (chantier 01). Les migrations doivent être appliquées avant. */
public final class DepotJdbc implements DepotSoumissions {
    private static final String VIOLATION_UNICITE = "23505";
    private static final String COLONNES =
        "id, projet, version, revision, statut, build_number, digest, label";

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public DepotJdbc(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
    }

    @Override
    public Soumission creer(String projet, String version, String sha) {
        Soumission.nouvelle(1, projet, version, sha); // validation des champs avant l'insertion
        String sql = "INSERT INTO soumission (projet, version, revision, statut) VALUES (?, ?, ?, ?) "
            + "RETURNING " + COLONNES;
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql)) {
            requete.setString(1, projet);
            requete.setString(2, version);
            requete.setString(3, sha);
            requete.setString(4, Statut.VERIFYING.name());
            try (var resultat = requete.executeQuery()) {
                resultat.next();
                return lire(resultat);
            }
        } catch (SQLException e) {
            if (VIOLATION_UNICITE.equals(e.getSQLState())) {
                throw new IllegalStateException("Révision déjà soumise pour ce projet : " + sha, e);
            }
            throw new IllegalStateException("Échec de l'insertion", e);
        }
    }

    @Override
    public Optional<Soumission> trouver(long id) {
        String sql = "SELECT " + COLONNES + " FROM soumission WHERE id = ?";
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, id);
            try (var resultat = requete.executeQuery()) {
                return resultat.next() ? Optional.of(lire(resultat)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Échec de la lecture", e);
        }
    }

    @Override
    public Soumission enregistrer(Soumission s) {
        String sql = "UPDATE soumission SET statut = ?, build_number = ?, digest = ?, label = ?, "
            + "maj_le = now() WHERE id = ?";
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql)) {
            requete.setString(1, s.statut().name());
            definirLong(requete, 2, s.buildNumber());
            requete.setString(3, s.digest());
            requete.setString(4, s.label());
            requete.setLong(5, s.id());
            if (requete.executeUpdate() != 1) {
                throw new IllegalArgumentException("Soumission inconnue : " + s.id());
            }
            return s;
        } catch (SQLException e) {
            throw new IllegalStateException("Échec de la mise à jour", e);
        }
    }

    @Override
    public List<Soumission> lister() {
        String sql = "SELECT " + COLONNES + " FROM soumission ORDER BY id";
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql);
             var resultat = requete.executeQuery()) {
            var liste = new ArrayList<Soumission>();
            while (resultat.next()) {
                liste.add(lire(resultat));
            }
            return List.copyOf(liste);
        } catch (SQLException e) {
            throw new IllegalStateException("Échec de la lecture", e);
        }
    }

    private Connection connecter() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    private static void definirLong(PreparedStatement requete, int index, Long valeur)
        throws SQLException {
        if (valeur == null) {
            requete.setNull(index, Types.BIGINT);
        } else {
            requete.setLong(index, valeur);
        }
    }

    private static Soumission lire(ResultSet r) throws SQLException {
        long build = r.getLong("build_number");
        Long buildNumber = r.wasNull() ? null : build;
        return new Soumission(r.getLong("id"), r.getString("projet"), r.getString("version"),
            r.getString("revision"), Statut.valueOf(r.getString("statut")), buildNumber,
            r.getString("digest"), r.getString("label"));
    }
}
