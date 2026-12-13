-- V10 : compléments des modules de Houda (US-09, US-10, US-11).
-- A exécuter une fois sur une base déjà créée avec V9. Les nouvelles installations
-- reçoivent ces colonnes directement par src/main/resources/sql/schema.sql.
USE dental_ops_db;

-- US-09 : intervention = copie du libellé, dent FDI ou zone ; le même acte peut être
-- posé sur plusieurs dents dans une consultation.
ALTER TABLE consultation_acte
    ADD COLUMN libelle_acte_snapshot VARCHAR(150) NULL AFTER acte_id,
    ADD COLUMN dent_fdi TINYINT NULL,
    ADD COLUMN zone VARCHAR(50) NULL,
    ADD CONSTRAINT chk_ca_dent_fdi CHECK (dent_fdi IS NULL OR dent_fdi BETWEEN 11 AND 85),
    ADD CONSTRAINT chk_ca_dent_ou_zone CHECK (dent_fdi IS NULL OR zone IS NULL);
-- Créer d'abord un index simple pour garder la clé étrangère sur consultation_id.
ALTER TABLE consultation_acte ADD INDEX idx_ca_consultation (consultation_id);
ALTER TABLE consultation_acte DROP INDEX uk_consultation_acte;
UPDATE consultation_acte ca JOIN acte a ON a.id_acte = ca.acte_id
SET ca.libelle_acte_snapshot = a.libelle
WHERE ca.libelle_acte_snapshot IS NULL;

-- US-10 : un médicament inactif n'est plus prescriptible ; nom figé sur la ligne ;
-- date d'émission de l'ordonnance.
ALTER TABLE medicament ADD COLUMN actif BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE ordonnance ADD COLUMN date_emission DATE NULL;
ALTER TABLE ordonnance_medicament ADD COLUMN nom_medicament_snapshot VARCHAR(255) NULL;
UPDATE ordonnance_medicament om JOIN medicament m ON m.id_medicament = om.medicament_id
SET om.nom_medicament_snapshot = m.nom
WHERE om.nom_medicament_snapshot IS NULL;

-- US-11 : cycle de vie du certificat (BROUILLON -> EMIS) et date d'émission.
ALTER TABLE certificat_medical
    ADD COLUMN statut ENUM('BROUILLON', 'EMIS') NOT NULL DEFAULT 'BROUILLON',
    ADD COLUMN date_emission DATE NULL;

DELIMITER $$
CREATE TRIGGER certificat_emis_update BEFORE UPDATE ON certificat_medical FOR EACH ROW
BEGIN
    IF OLD.statut = 'EMIS' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Certificat emis : modification impossible';
    END IF;
END$$
CREATE TRIGGER certificat_emis_delete BEFORE DELETE ON certificat_medical FOR EACH ROW
BEGIN
    IF OLD.statut = 'EMIS' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Certificat emis : suppression impossible';
    END IF;
END$$
DELIMITER ;
