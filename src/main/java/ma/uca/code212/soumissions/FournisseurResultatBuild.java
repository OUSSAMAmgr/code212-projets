package ma.uca.code212.soumissions;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Petit fournisseur HTTP du résultat de build (chantier 02). La voie de production reste simulée :
 * les résultats sont publiés en mémoire, comme le ferait Jenkins à la fin d'un build.
 */
public final class FournisseurResultatBuild implements AutoCloseable {
    private final Map<String, ResultatBuild> resultats = new ConcurrentHashMap<>();
    private final HttpServer serveur;

    public FournisseurResultatBuild(int port) throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        serveur.createContext("/builds/", this::repondre);
        serveur.start();
    }

    public int port() {
        return serveur.getAddress().getPort();
    }

    public void publier(ResultatBuild resultat) {
        resultats.put(resultat.commit(), resultat);
    }

    public void vider() {
        resultats.clear();
    }

    static String versJson(ResultatBuild r) {
        // C02 demo rouge : le fournisseur ne publie plus le champ commit.
        return "{\"buildNumber\":" + r.buildNumber() + ",\"passed\":" + r.passed() + "}";
    }

    private void repondre(HttpExchange echange) throws IOException {
        try (echange) {
            String sha = echange.getRequestURI().getPath().substring("/builds/".length());
            var resultat = resultats.get(sha);
            int statut = resultat == null ? 404 : 200;
            String corps = resultat == null ? "{\"erreur\":\"révision inconnue\"}" : versJson(resultat);
            byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            echange.sendResponseHeaders(statut, octets.length);
            echange.getResponseBody().write(octets);
        }
    }

    @Override
    public void close() {
        serveur.stop(0);
    }
}
