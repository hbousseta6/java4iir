SET NAMES utf8mb4;
-- =====================================================
-- DENTALSOFT - SCHEMA.SQL
-- T04 : Création des 20 tables
-- Moteur : InnoDB
-- Encodage : utf8mb4
-- =====================================================

CREATE DATABASE IF NOT EXISTS dental_ops_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE dental_ops_db;



-- =====================================================
-- 1. UTILISATEUR
-- =====================================================

CREATE TABLE IF NOT EXISTS utilisateur (
                                           id_utilisateur BIGINT AUTO_INCREMENT PRIMARY KEY,
                                           nom_utilisateur VARCHAR(100) NOT NULL,
    prenom_utilisateur VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    login VARCHAR(150) NOT NULL UNIQUE,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    telephone VARCHAR(20),
    mot_de_passe VARCHAR(255) NOT NULL,
    statut_utilisateur ENUM(
                               'SECRETAIRE',
                               'MEDECIN',
                               'ADMINISTRATEUR'
                           ) NOT NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 2. PATIENT
-- =====================================================

CREATE TABLE IF NOT EXISTS patient (
                                       id_patient BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    telephone VARCHAR(20),
    email VARCHAR(150),
    archive BOOLEAN DEFAULT FALSE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 3. MEDECIN
-- =====================================================

CREATE TABLE IF NOT EXISTS medecin (
                                       id_medecin BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       utilisateur_id BIGINT NOT NULL UNIQUE,
                                       specialite VARCHAR(100),
    numero_ordre VARCHAR(50) UNIQUE,
    CONSTRAINT fk_medecin_utilisateur
    FOREIGN KEY (utilisateur_id)
    REFERENCES utilisateur(id_utilisateur)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 4. SECRETAIRE
-- =====================================================

CREATE TABLE IF NOT EXISTS secretaire (
                                          id_secretaire BIGINT AUTO_INCREMENT PRIMARY KEY,
                                          utilisateur_id BIGINT NOT NULL UNIQUE,
                                          telephone VARCHAR(20),
    CONSTRAINT fk_secretaire_utilisateur
    FOREIGN KEY (utilisateur_id)
    REFERENCES utilisateur(id_utilisateur)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 5. DOSSIER MEDICAL
-- =====================================================

CREATE TABLE IF NOT EXISTS dossier_medical (
                                               id_dossier BIGINT AUTO_INCREMENT PRIMARY KEY,
                                               patient_id BIGINT NOT NULL UNIQUE,
                                               medecin_id BIGINT NOT NULL,
                                               date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                               CONSTRAINT fk_dossier_patient
                                               FOREIGN KEY (patient_id)
    REFERENCES patient(id_patient),
    CONSTRAINT fk_dossier_medecin
    FOREIGN KEY (medecin_id)
    REFERENCES utilisateur(id_utilisateur)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 6. RENDEZ-VOUS
-- =====================================================

CREATE TABLE IF NOT EXISTS rendez_vous (
                                           id_rendez_vous BIGINT AUTO_INCREMENT PRIMARY KEY,
                                           patient_id BIGINT NOT NULL,
                                           date_rendez_vous DATE NOT NULL,
                                           heure_rendez_vous TIME NOT NULL,
                                           statut ENUM(
                                           'PLANIFIE',
                                           'CONFIRME',
                                           'ANNULE',
                                           'TERMINE',
                                           'ARRIVE',
                                           'EN_COURS',
                                           'ABSENT'
) NOT NULL DEFAULT 'PLANIFIE',
    heure_arrivee TIMESTAMP NULL,
    INDEX idx_rdv_date (date_rendez_vous),
    INDEX idx_rdv_file_attente (date_rendez_vous, statut, heure_arrivee, id_rendez_vous),
    CONSTRAINT fk_rdv_patient
    FOREIGN KEY (patient_id)
    REFERENCES patient(id_patient)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 7. CONSULTATION
-- =====================================================

CREATE TABLE IF NOT EXISTS consultation (
                                            id_consultation BIGINT AUTO_INCREMENT PRIMARY KEY,
                                            rendez_vous_id BIGINT NOT NULL UNIQUE,
                                            date_consultation DATE NOT NULL,
                                            observations TEXT,
                                            statut ENUM('EN_COURS', 'VALIDEE') NOT NULL DEFAULT 'EN_COURS',
                                            CONSTRAINT fk_consultation_rdv
                                            FOREIGN KEY (rendez_vous_id)
    REFERENCES rendez_vous(id_rendez_vous),
    INDEX idx_consultation_date (date_consultation)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 8. CHARGE
-- =====================================================

CREATE TABLE IF NOT EXISTS charge (
                                      id_charge BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      titre VARCHAR(150) NOT NULL,
    montant DECIMAL(10,2) NOT NULL,
    date_charge DATE NOT NULL,
    description TEXT,
    auteur_id BIGINT NOT NULL,
    CONSTRAINT fk_charge_utilisateur
    FOREIGN KEY (auteur_id)
    REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_montant_positif CHECK (montant > 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 9. ACTE
-- =====================================================

CREATE TABLE IF NOT EXISTS acte (
                                    id_acte BIGINT AUTO_INCREMENT PRIMARY KEY,
                                    libelle VARCHAR(150) NOT NULL UNIQUE,
    description TEXT,
    prix DECIMAL(10,2) NOT NULL,
    duree_minutes INT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_acte_prix CHECK (prix >= 0),
    CONSTRAINT chk_acte_duree CHECK (duree_minutes IS NULL OR duree_minutes > 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 10. CONSULTATION_ACTE
-- =====================================================

CREATE TABLE IF NOT EXISTS consultation_acte (
                                                 id_consultation_acte BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                 consultation_id BIGINT NOT NULL,
                                                 acte_id BIGINT NOT NULL,
                                                 libelle_acte_snapshot VARCHAR(150),
                                                 quantite INT NOT NULL DEFAULT 1,
                                                 prix_applique DECIMAL(10,2) NOT NULL,
                                                 dent_fdi TINYINT NULL,
                                                 zone VARCHAR(50) NULL,
    CONSTRAINT fk_ca_consultation
    FOREIGN KEY (consultation_id)
    REFERENCES consultation(id_consultation),
    CONSTRAINT fk_ca_acte
    FOREIGN KEY (acte_id)
    REFERENCES acte(id_acte),
    CONSTRAINT chk_ca_quantite CHECK (quantite > 0),
    CONSTRAINT chk_ca_prix CHECK (prix_applique >= 0),
    CONSTRAINT chk_ca_dent_fdi CHECK (dent_fdi IS NULL OR dent_fdi BETWEEN 11 AND 85),
    CONSTRAINT chk_ca_dent_ou_zone CHECK (dent_fdi IS NULL OR zone IS NULL),
    INDEX idx_ca_consultation (consultation_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 11. MEDICAMENT
-- =====================================================

CREATE TABLE IF NOT EXISTS medicament (
                                          id_medicament BIGINT AUTO_INCREMENT PRIMARY KEY,
                                          nom VARCHAR(150) NOT NULL,
    description TEXT,
    dosage VARCHAR(100),
    forme VARCHAR(100),
    stock INT NOT NULL DEFAULT 0,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_medicament_stock CHECK (stock >= 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 12. ORDONNANCE
-- =====================================================

CREATE TABLE IF NOT EXISTS ordonnance (
                                          id_ordonnance BIGINT AUTO_INCREMENT PRIMARY KEY,
                                          consultation_id BIGINT NOT NULL,
                                          date_ordonnance DATE NOT NULL,
                                          instructions TEXT,
                                          statut ENUM('BROUILLON', 'EMISE') NOT NULL DEFAULT 'BROUILLON',
                                          date_emission DATE NULL,
                                          CONSTRAINT fk_ordonnance_consultation
                                          FOREIGN KEY (consultation_id)
    REFERENCES consultation(id_consultation)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 13. ORDONNANCE_MEDICAMENT
-- =====================================================

CREATE TABLE IF NOT EXISTS ordonnance_medicament (
                                                     id_ordonnance_medicament BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                     ordonnance_id BIGINT NOT NULL,
                                                     medicament_id BIGINT NOT NULL,
                                                     posologie VARCHAR(255) NOT NULL,
    duree VARCHAR(100),
    quantite INT NOT NULL,
    nom_medicament_snapshot VARCHAR(255),
    CONSTRAINT fk_om_ordonnance
    FOREIGN KEY (ordonnance_id)
    REFERENCES ordonnance(id_ordonnance),
    CONSTRAINT fk_om_medicament
    FOREIGN KEY (medicament_id)
    REFERENCES medicament(id_medicament),
    CONSTRAINT chk_om_quantite CHECK (quantite > 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 14. FACTURE
-- =====================================================

CREATE TABLE IF NOT EXISTS facture (
                                       id_facture BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       patient_id BIGINT NOT NULL,
                                       consultation_id BIGINT,
                                       date_facture DATE NOT NULL,
                                       montant_total DECIMAL(10,2) NOT NULL,
                                       numero VARCHAR(14) NOT NULL UNIQUE,
                                       patient_nom VARCHAR(255) NOT NULL,
                                       motif_annulation VARCHAR(500),
                                       date_validation DATETIME,
    statut ENUM('EN_ATTENTE','VALIDEE','PAYEE','ANNULEE')
    NOT NULL DEFAULT 'EN_ATTENTE',
    UNIQUE KEY uk_facture_consultation (consultation_id),
    CONSTRAINT fk_facture_patient
    FOREIGN KEY (patient_id)
    REFERENCES patient(id_patient),
    CONSTRAINT fk_facture_consultation
    FOREIGN KEY (consultation_id)
    REFERENCES consultation(id_consultation),
    CONSTRAINT chk_facture_montant CHECK (montant_total >= 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 15. DETAIL_FACTURE
-- =====================================================

CREATE TABLE IF NOT EXISTS detail_facture (
                                              id_detail BIGINT AUTO_INCREMENT PRIMARY KEY,
                                              facture_id BIGINT NOT NULL,
                                              designation VARCHAR(200) NOT NULL,
                                              intervention_id BIGINT NULL,
    quantite INT NOT NULL DEFAULT 1,
    prix_unitaire DECIMAL(10,2) NOT NULL,
    UNIQUE KEY uk_facture_intervention (facture_id, intervention_id),
    CONSTRAINT fk_detail_facture
    FOREIGN KEY (facture_id)
    REFERENCES facture(id_facture),
    CONSTRAINT chk_detail_quantite CHECK (quantite > 0),
    CONSTRAINT chk_detail_prix CHECK (prix_unitaire >= 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 16. PAIEMENT
-- =====================================================

CREATE TABLE IF NOT EXISTS paiement (
                                        id_paiement BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        facture_id BIGINT,
                                        montant DECIMAL(10,2) NOT NULL,
    date_paiement DATE NOT NULL,
    mode_paiement ENUM('ESPECES','CARTE','VIREMENT') NOT NULL,
    statut ENUM('PAYE','ANNULE') NOT NULL DEFAULT 'PAYE',
    INDEX idx_paiement_date (date_paiement),
    CONSTRAINT fk_paiement_facture
    FOREIGN KEY (facture_id)
    REFERENCES facture(id_facture),
    CONSTRAINT chk_paiement_montant CHECK (montant > 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 17. ALLERGIE
-- =====================================================

CREATE TABLE IF NOT EXISTS allergie (
                                        id_allergie BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        nom VARCHAR(150) NOT NULL UNIQUE,
    description TEXT
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 18. PATIENT_ALLERGIE
-- =====================================================

CREATE TABLE IF NOT EXISTS patient_allergie (
                                                id_patient_allergie BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                patient_id BIGINT NOT NULL,
                                                allergie_id BIGINT NOT NULL,
                                                severite ENUM('FAIBLE','MODEREE','ELEVEE') DEFAULT 'MODEREE',
    observations TEXT,
    CONSTRAINT fk_pa_patient
    FOREIGN KEY (patient_id)
    REFERENCES patient(id_patient),
    CONSTRAINT fk_pa_allergie
    FOREIGN KEY (allergie_id)
    REFERENCES allergie(id_allergie),
    UNIQUE KEY uk_patient_allergie (patient_id, allergie_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 19. NOTIFICATION
-- =====================================================

CREATE TABLE IF NOT EXISTS notification (
                                            id_notification BIGINT AUTO_INCREMENT PRIMARY KEY,
                                            utilisateur_id BIGINT NOT NULL,
                                            titre VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    lu BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_notification_utilisateur
    FOREIGN KEY (utilisateur_id)
    REFERENCES utilisateur(id_utilisateur)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 20. HISTORIQUE_ACTION
-- =====================================================

CREATE TABLE IF NOT EXISTS historique_action (
                                                 id_historique BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                 utilisateur_id BIGINT,
                                                 action VARCHAR(150) NOT NULL,
    description TEXT,
    date_action TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_historique_utilisateur
    FOREIGN KEY (utilisateur_id)
    REFERENCES utilisateur(id_utilisateur)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- FIN DU SCHEMA : 20 TABLES
-- =====================================================

-- =====================================================
-- 21. CABINET (US-18, CA-07 : parametres du cabinet, une seule ligne)
-- =====================================================

CREATE TABLE IF NOT EXISTS cabinet (
    id_cabinet TINYINT PRIMARY KEY DEFAULT 1,
    nom VARCHAR(150) NOT NULL,
    adresse VARCHAR(255),
    telephone VARCHAR(20),
    email VARCHAR(150),
    logo_chemin VARCHAR(255),
    CONSTRAINT chk_cabinet_unique CHECK (id_cabinet = 1)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Modules intégrés de Houda : antécédents et certificats médicaux.
CREATE TABLE IF NOT EXISTS antecedent_medical (
    id_antecedent BIGINT AUTO_INCREMENT PRIMARY KEY,
    dossier_id BIGINT NOT NULL,
    type_antecedent VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    date_debut DATE,
    observations TEXT,
    date_enregistrement TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_antecedent_dossier FOREIGN KEY (dossier_id)
        REFERENCES dossier_medical(id_dossier) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS certificat_medical (
    id_certificat BIGINT AUTO_INCREMENT PRIMARY KEY,
    consultation_id BIGINT NOT NULL,
    date_certificat DATE NOT NULL,
    motif TEXT NOT NULL,
    duree_repos INT,
    observations TEXT,
    date_debut DATE,
    date_fin DATE,
    statut ENUM('BROUILLON', 'EMIS') NOT NULL DEFAULT 'BROUILLON',
    date_emission DATE NULL,
    CONSTRAINT fk_certificat_consultation FOREIGN KEY (consultation_id)
        REFERENCES consultation(id_consultation),
    CONSTRAINT chk_certificat_repos CHECK (duree_repos IS NULL OR duree_repos >= 0),
    CONSTRAINT chk_certificat_periode CHECK (date_debut IS NULL OR date_fin IS NULL OR date_fin >= date_debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS facture_sequence (
    annee INT PRIMARY KEY,
    dernier_numero INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_sequence_facture CHECK (dernier_numero BETWEEN 0 AND 99999)
) ENGINE=InnoDB;

-- PV-07 : les contrôles applicatifs sont dans FacturationService.
-- Les verrous sur la facture sérialisent aussi annulation et encaissement.
DELIMITER $$
CREATE TRIGGER facture_figee BEFORE UPDATE ON facture FOR EACH ROW
BEGIN
    IF OLD.statut IN ('VALIDEE','PAYEE','ANNULEE') AND (
        NOT (NEW.numero <=> OLD.numero) OR NOT (NEW.patient_id <=> OLD.patient_id)
        OR NOT (NEW.patient_nom <=> OLD.patient_nom) OR NOT (NEW.consultation_id <=> OLD.consultation_id)
        OR NOT (NEW.date_facture <=> OLD.date_facture) OR NOT (NEW.montant_total <=> OLD.montant_total)
        OR NOT (NEW.date_validation <=> OLD.date_validation)) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Les montants et informations de la facture sont figes';
    END IF;
    IF OLD.statut = 'ANNULEE' OR (OLD.statut = 'PAYEE' AND NEW.statut <> 'PAYEE')
       OR (OLD.statut = 'VALIDEE' AND NEW.statut = 'EN_ATTENTE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Transition de statut de facture interdite';
    END IF;
    IF NEW.statut = 'ANNULEE' AND EXISTS (
        SELECT 1 FROM paiement WHERE facture_id = OLD.id_facture AND statut = 'PAYE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Annulation impossible avec paiement';
    END IF;
END$$
CREATE TRIGGER facture_ligne_insert BEFORE INSERT ON detail_facture FOR EACH ROW
BEGIN
    DECLARE etat VARCHAR(20);
    SELECT statut INTO etat FROM facture WHERE id_facture = NEW.facture_id FOR UPDATE;
    IF etat <> 'EN_ATTENTE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Les lignes de cette facture sont figees';
    END IF;
END$$
CREATE TRIGGER facture_ligne_update BEFORE UPDATE ON detail_facture FOR EACH ROW
BEGIN
    DECLARE etat VARCHAR(20);
    SELECT statut INTO etat FROM facture WHERE id_facture = OLD.facture_id FOR UPDATE;
    IF etat <> 'EN_ATTENTE' OR NEW.facture_id <> OLD.facture_id THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Les lignes de cette facture sont figees';
    END IF;
END$$
CREATE TRIGGER facture_ligne_delete BEFORE DELETE ON detail_facture FOR EACH ROW
BEGIN
    DECLARE etat VARCHAR(20);
    SELECT statut INTO etat FROM facture WHERE id_facture = OLD.facture_id FOR UPDATE;
    IF etat <> 'EN_ATTENTE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Les lignes de cette facture sont figees';
    END IF;
END$$
CREATE TRIGGER facture_paiement_insert BEFORE INSERT ON paiement FOR EACH ROW
BEGIN
    DECLARE etat VARCHAR(20);
    IF NEW.facture_id IS NOT NULL THEN
        SELECT statut INTO etat FROM facture WHERE id_facture = NEW.facture_id FOR UPDATE;
        IF etat = 'ANNULEE' AND NEW.statut = 'PAYE' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Paiement refuse sur facture annulee';
        END IF;
    END IF;
END$$
CREATE TRIGGER facture_paiement_update BEFORE UPDATE ON paiement FOR EACH ROW
BEGIN
    DECLARE etat VARCHAR(20);
    IF NEW.facture_id IS NOT NULL THEN
        SELECT statut INTO etat FROM facture WHERE id_facture = NEW.facture_id FOR UPDATE;
        IF etat = 'ANNULEE' AND NEW.statut = 'PAYE' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Paiement refuse sur facture annulee';
        END IF;
    END IF;
END$$
DELIMITER ;

-- US-04 / CA-16 : indisponibilités du médecin (début inclus, fin exclue).
CREATE TABLE IF NOT EXISTS indisponibilite (
    id_indisponibilite BIGINT AUTO_INCREMENT PRIMARY KEY,
    medecin_id BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(255),
    CONSTRAINT fk_indisponibilite_medecin FOREIGN KEY (medecin_id) REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_indisponibilite_periode CHECK (fin > debut),
    INDEX idx_indisponibilite_periode (debut, fin)
);

-- =====================================================
-- Règles actes, ordonnances et certificats (SCRUM-150)
-- =====================================================
DELIMITER $$
CREATE TRIGGER consultation_acte_actif BEFORE INSERT ON consultation_acte FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM acte WHERE id_acte = NEW.acte_id AND actif = FALSE) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Acte inactif : il ne peut plus etre utilise';
    END IF;
END$$
CREATE TRIGGER ordonnance_emise_update BEFORE UPDATE ON ordonnance FOR EACH ROW
BEGIN
    IF OLD.statut = 'EMISE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ordonnance emise : modification impossible';
    END IF;
END$$
CREATE TRIGGER ordonnance_emise_delete BEFORE DELETE ON ordonnance FOR EACH ROW
BEGIN
    IF OLD.statut = 'EMISE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ordonnance emise : suppression impossible';
    END IF;
END$$
CREATE TRIGGER ordonnance_ligne_insert BEFORE INSERT ON ordonnance_medicament FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM ordonnance WHERE id_ordonnance = NEW.ordonnance_id AND statut = 'EMISE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ordonnance emise : modification impossible';
    END IF;
END$$
CREATE TRIGGER ordonnance_ligne_update BEFORE UPDATE ON ordonnance_medicament FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM ordonnance WHERE id_ordonnance IN (OLD.ordonnance_id, NEW.ordonnance_id) AND statut = 'EMISE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ordonnance emise : modification impossible';
    END IF;
END$$
CREATE TRIGGER ordonnance_ligne_delete BEFORE DELETE ON ordonnance_medicament FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM ordonnance WHERE id_ordonnance = OLD.ordonnance_id AND statut = 'EMISE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ordonnance emise : modification impossible';
    END IF;
END$$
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
