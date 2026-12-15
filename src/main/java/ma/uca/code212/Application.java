package ma.uca.code212;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import ma.uca.code212.soumissions.DemoParcours;
import ma.uca.code212.soumissions.DepotMemoire;
import ma.uca.code212.soumissions.ServiceSoumissions;
import ma.uca.code212.soumissions.Soumission;

public final class Application {
    private Application() {}

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        var service = new ServiceReservations();
        var debut = LocalDateTime.of(2026, 12, 15, 9, 0);
        service.reserver("CAM-01", "Equipe demo", debut, debut.plusHours(1));

        var soumissions = new ServiceSoumissions(new DepotMemoire());
        DemoParcours.executer(soumissions);

        String hote = System.getenv().getOrDefault("HOST", "127.0.0.1");
        var serveur = HttpServer.create(new InetSocketAddress(hote, port), 0);
        serveur.createContext("/health", exchange -> repondre(exchange, "/health", "ok\n"));
        serveur.createContext("/soumissions", exchange -> {
            var liste = soumissions.lister().stream()
                .map(Soumission::toString)
                .collect(Collectors.joining("\n", "", "\n"));
            repondre(exchange, "/soumissions", liste);
        });
        serveur.createContext("/materiels", exchange -> {
            var catalogue = service.catalogue().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .map(entree -> entree.getKey() + " " + entree.getValue())
                .collect(Collectors.joining("\n", "", "\n"));
            repondre(exchange, "/materiels", catalogue);
        });
        serveur.createContext("/reservations", exchange -> {
            var liste = service.lister().stream()
                .map(Reservation::toString)
                .collect(Collectors.joining("\n", "", "\n"));
            repondre(exchange, "/reservations", liste);
        });
        serveur.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8));
        serveur.start();
        System.out.println("Code 212 : http://" + hote + ":" + serveur.getAddress().getPort());
    }

    private static void repondre(HttpExchange exchange, String route, String contenu)
        throws IOException {
        try (exchange) {
            ralentirSiDemande(route);
            int statut = 200;
            if (!route.equals(exchange.getRequestURI().getPath())) {
                statut = 404;
                contenu = "Route inconnue\n";
            } else if (!"GET".equals(exchange.getRequestMethod())) {
                statut = 405;
                exchange.getResponseHeaders().set("Allow", "GET");
                contenu = "Méthode non autorisée\n";
            }
            byte[] donnees = contenu.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(statut, donnees.length);
            exchange.getResponseBody().write(donnees);
        }
    }

    /**
     * Chantier 05 : variante de démonstration « dégradée ». DELAI_MS ralentit les routes métier,
     * /health reste rapide pour que la sonde de santé ne masque pas la dégradation.
     */
    private static void ralentirSiDemande(String route) {
        long delai = DELAI_MS;
        if (delai > 0 && !"/health".equals(route)) {
            try {
                Thread.sleep(delai);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static final long DELAI_MS = lireDelai();

    private static long lireDelai() {
        try {
            return Long.parseLong(System.getenv().getOrDefault("DELAI_MS", "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
