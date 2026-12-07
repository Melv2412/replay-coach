-- Schéma de la base de l'application (docs/CAHIER_DES_CHARGES.md §9.1)
-- Exécuté à chaque ouverture : toutes les créations sont idempotentes.

CREATE TABLE IF NOT EXISTS projet (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nom         TEXT    NOT NULL,
    sport       TEXT    NOT NULL DEFAULT '',
    description TEXT    NOT NULL DEFAULT '',
    cree_le     TEXT    NOT NULL,
    modifie_le  TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS section (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    projet_id    INTEGER NOT NULL REFERENCES projet(id) ON DELETE CASCADE,
    ordre        INTEGER NOT NULL,
    titre        TEXT    NOT NULL,
    contenu_html TEXT    NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS media (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    section_id INTEGER NOT NULL REFERENCES section(id) ON DELETE CASCADE,
    ordre      INTEGER NOT NULL,
    type       TEXT    NOT NULL CHECK (type IN ('IMAGE', 'VIDEO', 'AUDIO')),
    chemin     TEXT    NOT NULL,
    duree_ms   INTEGER
);

CREATE TABLE IF NOT EXISTS annotation (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    media_id  INTEGER NOT NULL REFERENCES media(id) ON DELETE CASCADE,
    type      TEXT    NOT NULL CHECK (type IN ('POINT', 'COURBE')),
    couleur   TEXT    NOT NULL,
    epaisseur REAL    NOT NULL CHECK (epaisseur > 0),
    debut_ms  INTEGER NOT NULL CHECK (debut_ms >= 0),
    fin_ms    INTEGER NOT NULL,
    CHECK (fin_ms >= debut_ms)
);

CREATE TABLE IF NOT EXISTS image_cle (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    annotation_id INTEGER NOT NULL REFERENCES annotation(id) ON DELETE CASCADE,
    temps_ms      INTEGER NOT NULL CHECK (temps_ms >= 0),
    points_json   TEXT    NOT NULL,
    UNIQUE (annotation_id, temps_ms)
);

CREATE TABLE IF NOT EXISTS marqueur (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    media_id INTEGER NOT NULL REFERENCES media(id) ON DELETE CASCADE,
    temps_ms INTEGER NOT NULL CHECK (temps_ms >= 0),
    libelle  TEXT    NOT NULL DEFAULT '',
    source   TEXT    NOT NULL CHECK (source IN ('MANUEL', 'BOUTON'))
);

-- Lien vers une session du service IoT (étape 11). Les mesures restent dans le service.
CREATE TABLE IF NOT EXISTS lien_capteur (
    media_id    INTEGER PRIMARY KEY REFERENCES media(id) ON DELETE CASCADE,
    session_id  INTEGER NOT NULL,
    decalage_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_section_projet    ON section(projet_id);
CREATE INDEX IF NOT EXISTS idx_media_section     ON media(section_id);
CREATE INDEX IF NOT EXISTS idx_annotation_media  ON annotation(media_id);
CREATE INDEX IF NOT EXISTS idx_image_cle_annot   ON image_cle(annotation_id);
CREATE INDEX IF NOT EXISTS idx_marqueur_media    ON marqueur(media_id);
