-- Chantier 01 (demo) : index sur le statut pour la liste des versions a traiter.
-- ERREUR VOLONTAIRE : la colonne s'appelle "statut", pas "etat".
CREATE INDEX idx_soumission_statut ON soumission (etat);
