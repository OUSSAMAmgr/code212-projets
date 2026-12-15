package ma.uca.code212.soumissions;

import org.flywaydb.core.Flyway;

/** Applique les migrations Flyway de src/main/resources/db/migration. */
public final class Migrations {
    private Migrations() {}

    public static int appliquer(String url, String utilisateur, String motDePasse) {
        return Flyway.configure()
            .dataSource(url, utilisateur, motDePasse)
            .locations("classpath:db/migration")
            .load()
            .migrate()
            .migrationsExecuted;
    }
}
