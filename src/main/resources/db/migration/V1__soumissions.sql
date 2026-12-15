-- Chantier 01 : une ligne par version soumise, unique par projet et révision Git.
CREATE TABLE soumission (
    id           BIGSERIAL    PRIMARY KEY,
    projet       VARCHAR(100) NOT NULL,
    version      VARCHAR(50)  NOT NULL,
    revision     VARCHAR(40)  NOT NULL,
    statut       VARCHAR(20)  NOT NULL,
    build_number BIGINT,
    digest       VARCHAR(71),
    label        VARCHAR(200),
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    maj_le       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_soumission_projet_revision UNIQUE (projet, revision),
    CONSTRAINT ck_soumission_statut CHECK (statut IN
        ('VERIFYING', 'TO_FIX', 'VERIFIED', 'DEPLOYING', 'READY', 'DEPLOY_FAILED')),
    CONSTRAINT ck_soumission_label_ready CHECK (label IS NULL OR statut = 'READY')
);
