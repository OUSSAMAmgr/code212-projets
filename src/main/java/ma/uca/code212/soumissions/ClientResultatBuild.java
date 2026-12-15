package ma.uca.code212.soumissions;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Adaptateur consommateur (chantier 02) : lit le résultat de build publié pour une révision.
 * Contrat : GET /builds/{sha} -> {"commit": "...", "buildNumber": 42, "passed": true}.
 */
public final class ClientResultatBuild {
    private static final Pattern COMMIT = Pattern.compile("\"commit\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern BUILD = Pattern.compile("\"buildNumber\"\\s*:\\s*(\\d+)");
    private static final Pattern PASSED = Pattern.compile("\"passed\"\\s*:\\s*(true|false)");

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5)).build();

    public ClientResultatBuild(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public ResultatBuild recuperer(String sha) {
        var requete = HttpRequest.newBuilder(URI.create(baseUrl + "/builds/" + sha))
            .header("Accept", "application/json").GET().build();
        try {
            var reponse = http.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() != 200) {
                throw new IllegalStateException("Résultat de build indisponible : HTTP "
                    + reponse.statusCode());
            }
            return lire(reponse.body());
        } catch (IOException e) {
            throw new IllegalStateException("Fournisseur de résultats injoignable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Requête interrompue", e);
        }
    }

    static ResultatBuild lire(String json) {
        return new ResultatBuild(champ(COMMIT, json, "commit"),
            Long.parseLong(champ(BUILD, json, "buildNumber")),
            Boolean.parseBoolean(champ(PASSED, json, "passed")));
    }

    private static String champ(Pattern motif, String json, String nom) {
        var m = motif.matcher(json);
        if (!m.find()) {
            throw new IllegalStateException("Champ " + nom + " absent du résultat de build");
        }
        return m.group(1);
    }
}
