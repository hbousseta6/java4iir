-- V13, MySQL 8.4. Run once, after V12, with the application stopped.
-- Back up first: MySQL commits DDL. Existing records belong to the original cabinet.
ALTER TABLE cabinet DROP CHECK chk_cabinet_unique;
ALTER TABLE cabinet MODIFY id_cabinet BIGINT AUTO_INCREMENT,
 ADD ville VARCHAR(100), ADD actif BOOLEAN NOT NULL DEFAULT TRUE,
 ADD revision BIGINT NOT NULL DEFAULT 0, ADD cree_le TIMESTAMP NULL;
INSERT INTO cabinet(id_cabinet,nom)
 SELECT 1,'Cabinet existant à configurer' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM cabinet)
 AND (EXISTS (SELECT 1 FROM utilisateur WHERE statut_utilisateur <> 'ADMINISTRATEUR')
 OR EXISTS (SELECT 1 FROM patient) OR EXISTS (SELECT 1 FROM acte));
CREATE TABLE journal_admin (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, date_action TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 auteur BIGINT NOT NULL, action VARCHAR(90) NOT NULL, cabinet_id BIGINT, compte_id BIGINT,
 INDEX (date_action)
);
-- MySQL views cannot refer directly to session variables.
CREATE FUNCTION contexte_cabinet() RETURNS BIGINT NO SQL RETURN @cabinet;
CREATE FUNCTION contexte_comptes() RETURNS BIGINT NO SQL RETURN @comptes;
ALTER TABLE utilisateur ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_utilisateur,cabinet_id);
UPDATE utilisateur SET cabinet_id=NULL WHERE statut_utilisateur='ADMINISTRATEUR';
ALTER TABLE utilisateur ADD revision BIGINT NOT NULL DEFAULT 0, ADD CHECK ((statut_utilisateur='ADMINISTRATEUR') = (cabinet_id IS NULL));
ALTER TABLE utilisateur MODIFY cabinet_id BIGINT NULL, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE patient ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_patient,cabinet_id);
ALTER TABLE patient MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE medecin ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_medecin,cabinet_id);
ALTER TABLE medecin MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE secretaire ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_secretaire,cabinet_id);
ALTER TABLE secretaire MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE dossier_medical ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_dossier,cabinet_id);
ALTER TABLE dossier_medical MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE rendez_vous ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_rendez_vous,cabinet_id);
ALTER TABLE rendez_vous MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE consultation ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_consultation,cabinet_id);
ALTER TABLE consultation MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE charge ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_charge,cabinet_id);
ALTER TABLE charge MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE acte ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_acte,cabinet_id);
ALTER TABLE acte MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE consultation_acte ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_consultation_acte,cabinet_id);
ALTER TABLE consultation_acte MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE medicament ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_medicament,cabinet_id);
ALTER TABLE medicament MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE ordonnance ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_ordonnance,cabinet_id);
ALTER TABLE ordonnance MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE ordonnance_medicament ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_ordonnance_medicament,cabinet_id);
ALTER TABLE ordonnance_medicament MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE facture ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_facture,cabinet_id);
ALTER TABLE facture MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE detail_facture ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_detail,cabinet_id);
ALTER TABLE detail_facture MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE paiement ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_paiement,cabinet_id);
ALTER TABLE paiement MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE allergie ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_allergie,cabinet_id);
ALTER TABLE allergie MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE patient_allergie ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_patient_allergie,cabinet_id);
ALTER TABLE patient_allergie MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE notification ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_notification,cabinet_id);
ALTER TABLE notification MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE historique_action ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_historique,cabinet_id);
ALTER TABLE historique_action MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE antecedent_medical ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_antecedent,cabinet_id);
ALTER TABLE antecedent_medical MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE certificat_medical ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_certificat,cabinet_id);
ALTER TABLE certificat_medical MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE facture_sequence ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (annee,cabinet_id);
ALTER TABLE facture_sequence MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE indisponibilite ADD cabinet_id BIGINT DEFAULT 1, ADD UNIQUE (id_indisponibilite,cabinet_id);
ALTER TABLE indisponibilite MODIFY cabinet_id BIGINT NOT NULL DEFAULT 0, ADD FOREIGN KEY (cabinet_id) REFERENCES cabinet(id_cabinet);
ALTER TABLE acte DROP INDEX libelle, ADD UNIQUE (cabinet_id,libelle);
ALTER TABLE allergie DROP INDEX nom, ADD UNIQUE (cabinet_id,nom);
-- V6 called the unique invoice index uk_facture_numero, the consolidated schema calls it numero.
SET @ddl_v13 = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE()
 AND table_name='facture' AND index_name='uk_facture_numero'),
 'ALTER TABLE facture DROP INDEX uk_facture_numero, ADD UNIQUE (cabinet_id,numero)',
 'ALTER TABLE facture DROP INDEX numero, ADD UNIQUE (cabinet_id,numero)');
PREPARE v13 FROM @ddl_v13;
EXECUTE v13;
DEALLOCATE PREPARE v13;
ALTER TABLE medecin DROP INDEX numero_ordre, ADD UNIQUE (cabinet_id,numero_ordre);
ALTER TABLE facture_sequence DROP PRIMARY KEY, ADD PRIMARY KEY (cabinet_id,annee);
ALTER TABLE medecin ADD FOREIGN KEY (utilisateur_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
ALTER TABLE secretaire ADD FOREIGN KEY (utilisateur_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
ALTER TABLE dossier_medical ADD FOREIGN KEY (patient_id,cabinet_id) REFERENCES patient(id_patient,cabinet_id);
ALTER TABLE dossier_medical ADD FOREIGN KEY (medecin_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
ALTER TABLE rendez_vous ADD FOREIGN KEY (patient_id,cabinet_id) REFERENCES patient(id_patient,cabinet_id);
ALTER TABLE consultation ADD FOREIGN KEY (rendez_vous_id,cabinet_id) REFERENCES rendez_vous(id_rendez_vous,cabinet_id);
-- Preserve historical charges entered by former global administrators.
-- New or reassigned authors must belong to the active cabinet.
DELIMITER $$
CREATE TRIGGER charge_auteur_insert BEFORE INSERT ON charge FOR EACH ROW
BEGIN
 IF NOT EXISTS(SELECT 1 FROM base_utilisateur WHERE id_utilisateur=NEW.auteur_id AND cabinet_id=contexte_cabinet()) THEN
 SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auteur hors cabinet';
 END IF;
END$$
CREATE TRIGGER charge_auteur_update BEFORE UPDATE ON charge FOR EACH ROW
BEGIN
 IF NOT (NEW.auteur_id <=> OLD.auteur_id) AND NOT EXISTS(SELECT 1 FROM base_utilisateur WHERE id_utilisateur=NEW.auteur_id AND cabinet_id=contexte_cabinet()) THEN
 SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auteur hors cabinet';
 END IF;
END$$
DELIMITER ;
ALTER TABLE consultation_acte ADD FOREIGN KEY (consultation_id,cabinet_id) REFERENCES consultation(id_consultation,cabinet_id);
ALTER TABLE consultation_acte ADD FOREIGN KEY (acte_id,cabinet_id) REFERENCES acte(id_acte,cabinet_id);
ALTER TABLE ordonnance ADD FOREIGN KEY (consultation_id,cabinet_id) REFERENCES consultation(id_consultation,cabinet_id);
ALTER TABLE ordonnance_medicament ADD FOREIGN KEY (ordonnance_id,cabinet_id) REFERENCES ordonnance(id_ordonnance,cabinet_id);
ALTER TABLE ordonnance_medicament ADD FOREIGN KEY (medicament_id,cabinet_id) REFERENCES medicament(id_medicament,cabinet_id);
ALTER TABLE facture ADD FOREIGN KEY (patient_id,cabinet_id) REFERENCES patient(id_patient,cabinet_id);
ALTER TABLE facture ADD FOREIGN KEY (consultation_id,cabinet_id) REFERENCES consultation(id_consultation,cabinet_id);
ALTER TABLE detail_facture ADD FOREIGN KEY (facture_id,cabinet_id) REFERENCES facture(id_facture,cabinet_id);
ALTER TABLE paiement ADD FOREIGN KEY (facture_id,cabinet_id) REFERENCES facture(id_facture,cabinet_id);
ALTER TABLE patient_allergie ADD FOREIGN KEY (patient_id,cabinet_id) REFERENCES patient(id_patient,cabinet_id);
ALTER TABLE patient_allergie ADD FOREIGN KEY (allergie_id,cabinet_id) REFERENCES allergie(id_allergie,cabinet_id);
ALTER TABLE notification ADD FOREIGN KEY (utilisateur_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
ALTER TABLE historique_action ADD FOREIGN KEY (utilisateur_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
ALTER TABLE antecedent_medical ADD FOREIGN KEY (dossier_id,cabinet_id) REFERENCES dossier_medical(id_dossier,cabinet_id) ON DELETE CASCADE;
ALTER TABLE certificat_medical ADD FOREIGN KEY (consultation_id,cabinet_id) REFERENCES consultation(id_consultation,cabinet_id);
ALTER TABLE indisponibilite ADD FOREIGN KEY (medecin_id,cabinet_id) REFERENCES utilisateur(id_utilisateur,cabinet_id);
RENAME TABLE utilisateur TO base_utilisateur;
CREATE TRIGGER affecter_utilisateur BEFORE INSERT ON base_utilisateur FOR EACH ROW
 SET NEW.cabinet_id = NULLIF(contexte_comptes(),0);
CREATE ALGORITHM=MERGE VIEW utilisateur AS SELECT * FROM base_utilisateur WHERE cabinet_id = contexte_comptes() OR (cabinet_id IS NULL AND contexte_comptes() = 0) WITH CHECK OPTION;
RENAME TABLE patient TO base_patient;
CREATE TRIGGER affecter_patient BEFORE INSERT ON base_patient FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW patient AS SELECT * FROM base_patient WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE medecin TO base_medecin;
CREATE TRIGGER affecter_medecin BEFORE INSERT ON base_medecin FOR EACH ROW
 SET NEW.cabinet_id = contexte_comptes();
CREATE ALGORITHM=MERGE VIEW medecin AS SELECT * FROM base_medecin WHERE cabinet_id = contexte_comptes() WITH CHECK OPTION;
RENAME TABLE secretaire TO base_secretaire;
CREATE TRIGGER affecter_secretaire BEFORE INSERT ON base_secretaire FOR EACH ROW
 SET NEW.cabinet_id = contexte_comptes();
CREATE ALGORITHM=MERGE VIEW secretaire AS SELECT * FROM base_secretaire WHERE cabinet_id = contexte_comptes() WITH CHECK OPTION;
RENAME TABLE dossier_medical TO base_dossier_medical;
CREATE TRIGGER affecter_dossier_medical BEFORE INSERT ON base_dossier_medical FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW dossier_medical AS SELECT * FROM base_dossier_medical WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE rendez_vous TO base_rendez_vous;
CREATE TRIGGER affecter_rendez_vous BEFORE INSERT ON base_rendez_vous FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW rendez_vous AS SELECT * FROM base_rendez_vous WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE consultation TO base_consultation;
CREATE TRIGGER affecter_consultation BEFORE INSERT ON base_consultation FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW consultation AS SELECT * FROM base_consultation WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE charge TO base_charge;
CREATE TRIGGER affecter_charge BEFORE INSERT ON base_charge FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW charge AS SELECT * FROM base_charge WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE acte TO base_acte;
CREATE TRIGGER affecter_acte BEFORE INSERT ON base_acte FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW acte AS SELECT * FROM base_acte WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE consultation_acte TO base_consultation_acte;
CREATE TRIGGER affecter_consultation_acte BEFORE INSERT ON base_consultation_acte FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW consultation_acte AS SELECT * FROM base_consultation_acte WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE medicament TO base_medicament;
CREATE TRIGGER affecter_medicament BEFORE INSERT ON base_medicament FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW medicament AS SELECT * FROM base_medicament WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE ordonnance TO base_ordonnance;
CREATE TRIGGER affecter_ordonnance BEFORE INSERT ON base_ordonnance FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW ordonnance AS SELECT * FROM base_ordonnance WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE ordonnance_medicament TO base_ordonnance_medicament;
CREATE TRIGGER affecter_ordonnance_medicament BEFORE INSERT ON base_ordonnance_medicament FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW ordonnance_medicament AS SELECT * FROM base_ordonnance_medicament WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE facture TO base_facture;
CREATE TRIGGER affecter_facture BEFORE INSERT ON base_facture FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW facture AS SELECT * FROM base_facture WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE detail_facture TO base_detail_facture;
CREATE TRIGGER affecter_detail_facture BEFORE INSERT ON base_detail_facture FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW detail_facture AS SELECT * FROM base_detail_facture WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE paiement TO base_paiement;
CREATE TRIGGER affecter_paiement BEFORE INSERT ON base_paiement FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW paiement AS SELECT * FROM base_paiement WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE allergie TO base_allergie;
CREATE TRIGGER affecter_allergie BEFORE INSERT ON base_allergie FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW allergie AS SELECT * FROM base_allergie WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE patient_allergie TO base_patient_allergie;
CREATE TRIGGER affecter_patient_allergie BEFORE INSERT ON base_patient_allergie FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW patient_allergie AS SELECT * FROM base_patient_allergie WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE notification TO base_notification;
CREATE TRIGGER affecter_notification BEFORE INSERT ON base_notification FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW notification AS SELECT * FROM base_notification WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE historique_action TO base_historique_action;
CREATE TRIGGER affecter_historique_action BEFORE INSERT ON base_historique_action FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW historique_action AS SELECT * FROM base_historique_action WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE antecedent_medical TO base_antecedent_medical;
CREATE TRIGGER affecter_antecedent_medical BEFORE INSERT ON base_antecedent_medical FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW antecedent_medical AS SELECT * FROM base_antecedent_medical WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE certificat_medical TO base_certificat_medical;
CREATE TRIGGER affecter_certificat_medical BEFORE INSERT ON base_certificat_medical FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW certificat_medical AS SELECT * FROM base_certificat_medical WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE facture_sequence TO base_facture_sequence;
CREATE TRIGGER affecter_facture_sequence BEFORE INSERT ON base_facture_sequence FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW facture_sequence AS SELECT * FROM base_facture_sequence WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;
RENAME TABLE indisponibilite TO base_indisponibilite;
CREATE TRIGGER affecter_indisponibilite BEFORE INSERT ON base_indisponibilite FOR EACH ROW
 SET NEW.cabinet_id = contexte_cabinet();
CREATE ALGORITHM=MERGE VIEW indisponibilite AS SELECT * FROM base_indisponibilite WHERE cabinet_id = contexte_cabinet() WITH CHECK OPTION;

CREATE TRIGGER revision_compte BEFORE UPDATE ON base_utilisateur FOR EACH ROW
 SET NEW.revision = OLD.revision + IF(NEW.actif<>OLD.actif OR NEW.statut_utilisateur<>OLD.statut_utilisateur
 OR NOT(NEW.cabinet_id <=> OLD.cabinet_id) OR NEW.mot_de_passe<>OLD.mot_de_passe,1,0);
CREATE TRIGGER revision_cabinet BEFORE UPDATE ON cabinet FOR EACH ROW
 SET NEW.revision = OLD.revision + (NEW.actif<>OLD.actif);
CREATE TRIGGER journal_creation_cabinet AFTER INSERT ON cabinet FOR EACH ROW
 INSERT INTO journal_admin(auteur,action,cabinet_id) VALUES(@acteur,'Création du cabinet',NEW.id_cabinet);
CREATE TRIGGER journal_cabinet AFTER UPDATE ON cabinet FOR EACH ROW
 INSERT INTO journal_admin(auteur,action,cabinet_id) VALUES(@acteur,
 IF(NEW.actif=OLD.actif,'Modification du cabinet',IF(NEW.actif,'Activation du cabinet','Désactivation du cabinet')),NEW.id_cabinet);
CREATE TRIGGER journal_creation_compte AFTER INSERT ON base_utilisateur FOR EACH ROW
 INSERT INTO journal_admin(auteur,action,cabinet_id,compte_id) VALUES(@acteur,'Création du compte',NEW.cabinet_id,NEW.id_utilisateur);
DELIMITER $$
CREATE TRIGGER journal_compte AFTER UPDATE ON base_utilisateur FOR EACH ROW
BEGIN
 IF @administration=1 THEN
 INSERT INTO journal_admin(auteur,action,cabinet_id,compte_id)
 VALUES(@acteur,CASE WHEN NEW.actif<>OLD.actif THEN IF(NEW.actif,'Activation du compte','Désactivation du compte')
 WHEN NEW.statut_utilisateur<>OLD.statut_utilisateur THEN 'Changement de rôle'
 WHEN NEW.mot_de_passe<>OLD.mot_de_passe THEN 'Modification du mot de passe'
 ELSE 'Modification du compte' END,NEW.cabinet_id,NEW.id_utilisateur);
 END IF;
END$$
DELIMITER ;
