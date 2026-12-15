-- Chantier 01 : index sur le statut pour la liste des versions a traiter.
-- Corrige la demo rouge : la colonne s'appelle "statut".
CREATE INDEX idx_soumission_statut ON soumission (statut);
