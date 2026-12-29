SET NAMES utf8mb4;
USE dental_ops_db;

SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 1. UTILISATEURS
-- =====================================================

INSERT INTO utilisateur
(nom_utilisateur, prenom_utilisateur, email, login, mot_de_passe, statut_utilisateur)
VALUES
    ('Rachki', 'Hiba', 'medecin@dentalsoft.ma', 'medecin',
     '$2a$10$O.SZCv1ipRCq.4B9wSemc.ZE9IF6YnLGBCdkT/JFq1DTkxLGvHiiC',
     'MEDECIN'),

    ('Hajari', 'Ihssan', 'secretaire@dentalsoft.ma', 'secretaire',
     '$2a$10$hBdXYedWyswpvbSwN.hYCu1trjSZPoXCLfqZjfflbvzvHNVjXdIry',
     'SECRETAIRE');

INSERT INTO utilisateur (nom_utilisateur, prenom_utilisateur, email, login, mot_de_passe, statut_utilisateur, actif)
VALUES ('Test', 'Inactif', 'inactif@dentalsoft.ma', 'inactif', '$2a$10$wBaVoy3rLTPAc.2H039ib.mXhccfgjfJI45AIVgbkXIE2OLdbrmHi', 'SECRETAIRE', FALSE);

-- Administrateur : tous les droits, seul à gérer les comptes et les paramètres du cabinet
INSERT INTO utilisateur (nom_utilisateur, prenom_utilisateur, email, login, mot_de_passe, statut_utilisateur)
VALUES ('Dental Soft', 'Admin', 'admin@dentalsoft.ma', 'admin', '$2a$10$9mqjioe.4VSOLeDIoKw3s.8QAVmBYNe6HfsJS.uyLUB2Qsq5uuV.6', 'ADMINISTRATEUR');

-- =====================================================
-- 2. SECRETAIRE
-- =====================================================

INSERT INTO secretaire (utilisateur_id, telephone)
SELECT id_utilisateur, '0600000001'
FROM utilisateur
WHERE email = 'secretaire@dentalsoft.ma';

-- =====================================================
-- 3. MEDECIN
-- =====================================================

INSERT INTO medecin (utilisateur_id, specialite, numero_ordre)
SELECT id_utilisateur, 'Chirurgie dentaire', 'ORDRE-DENT-001'
FROM utilisateur
WHERE email = 'medecin@dentalsoft.ma';

-- =====================================================
-- 4. PATIENTS
-- =====================================================

INSERT INTO patient
(nom, prenom, telephone, email, archive)
VALUES
    ('Alami', 'Youssef', '0612345678', 'youssef.alami@gmail.com', FALSE),
    ('Bennani', 'Sara', '0623456789', 'sara.bennani@gmail.com', FALSE),
    ('Idrissi', 'Omar', '0634567890', 'omar.idrissi@gmail.com', FALSE),
    ('Tazi', 'Salma', '0645678901', 'salma.tazi@gmail.com', FALSE),
    ('Amrani', 'Mehdi', '0656789012', 'mehdi.amrani@gmail.com', FALSE);

-- =====================================================
-- 5. DOSSIERS MEDICAUX
-- =====================================================

INSERT INTO dossier_medical (patient_id, medecin_id, date_creation)
SELECT p.id_patient, u.id_utilisateur, CURRENT_DATE
FROM patient p
         CROSS JOIN utilisateur u
WHERE u.email = 'medecin@dentalsoft.ma';

-- =====================================================
-- 6. RENDEZ-VOUS
-- =====================================================

INSERT INTO rendez_vous
(patient_id, date_rendez_vous, heure_rendez_vous, statut)
VALUES
    (1, '2026-11-12', '09:00:00', 'CONFIRME'),
    (2, '2026-11-12', '10:00:00', 'PLANIFIE'),
    (3, '2026-11-13', '11:00:00', 'PLANIFIE'),
    (4, '2026-11-14', '14:00:00', 'CONFIRME'),
    (5, '2026-11-15', '15:00:00', 'PLANIFIE');

-- =====================================================
-- 7. CONSULTATIONS
-- =====================================================

INSERT INTO consultation
(rendez_vous_id, date_consultation, observations)
VALUES
    (1, '2026-11-12', 'Contrôle dentaire général'),
    (2, '2026-11-12', 'Douleur dentaire'),
    (3, '2026-11-13', 'Consultation de routine');

-- =====================================================
-- 8. CHARGES
-- =====================================================

INSERT INTO charge
(titre, montant, date_charge, description, auteur_id)
VALUES
    ('Achat matériel', 1200.00, CURRENT_DATE, 'Achat de matériel dentaire', 1),
    ('Électricité', 450.00, CURRENT_DATE, 'Facture électricité du cabinet', 1),
    ('Produits médicaux', 800.00, CURRENT_DATE, 'Produits de soin', 1);

-- =====================================================
-- 9. ACTES
-- =====================================================

INSERT INTO acte
(libelle, description, prix, duree_minutes)
VALUES
    ('Détartrage', 'Nettoyage et détartrage dentaire', 300.00, 30),
    ('Extraction', 'Extraction dentaire simple', 500.00, 45),
    ('Consultation', 'Examen dentaire général', 150.00, 20),
    ('Soin carie', 'Traitement d une carie', 400.00, 40),
    ('Blanchiment', 'Blanchiment des dents', 1200.00, 60);

-- =====================================================
-- 10. CONSULTATION_ACTE
-- =====================================================

INSERT INTO consultation_acte
(consultation_id, acte_id, prix_applique, dent_fdi, zone)
VALUES
(1, 1, 300.00, NULL, 'Bouche entière'),
(1, 3, 150.00, NULL, NULL),
(2, 4, 400.00, 36, NULL),
(3, 3, 150.00, NULL, NULL);
-- Copie du libellé de l'acte au moment de l'intervention (US-09)
UPDATE consultation_acte ca JOIN acte a ON a.id_acte = ca.acte_id
SET ca.libelle_acte_snapshot = a.libelle;
-- =====================================================
-- 11. MEDICAMENTS
-- =====================================================

INSERT INTO medicament
(nom, description, dosage, forme, stock)
VALUES
    ('Paracétamol', 'Antalgique', '1000 mg', 'Comprimé', 100),
    ('Amoxicilline', 'Antibiotique', '500 mg', 'Gélule', 80),
    ('Ibuprofène', 'Anti-inflammatoire', '400 mg', 'Comprimé', 60),
    ('Chlorhexidine', 'Bain de bouche antiseptique', '0.12%', 'Solution', 40);

-- =====================================================
-- 12. ORDONNANCES
-- =====================================================

INSERT INTO ordonnance (consultation_id, date_ordonnance)
VALUES
    (1, CURRENT_DATE),
    (2, CURRENT_DATE);

-- =====================================================
-- 13. ORDONNANCE_MEDICAMENT
-- =====================================================

INSERT INTO ordonnance_medicament
(ordonnance_id, medicament_id, quantite, posologie)
VALUES
    (1, 1, 10, '1 comprimé si douleur'),
    (2, 2, 14, '1 gélule matin et soir');
-- Copie du nom du médicament au moment de la prescription (US-10)
UPDATE ordonnance_medicament om JOIN medicament m ON m.id_medicament = om.medicament_id
SET om.nom_medicament_snapshot = CONCAT(m.nom, COALESCE(CONCAT(' ', m.dosage), ''));

-- =====================================================
-- 14. FACTURES
-- =====================================================

INSERT INTO facture
(patient_id, consultation_id, patient_nom, numero, date_facture, montant_total, statut)
VALUES
    (1, 1, 'Alami Youssef', CONCAT('FAC-', YEAR(CURRENT_DATE), '-00001'), CURRENT_DATE, 450.00, 'EN_ATTENTE'),
    (2, 2, 'Bennani Sara', CONCAT('FAC-', YEAR(CURRENT_DATE), '-00002'), CURRENT_DATE, 400.00, 'EN_ATTENTE');

INSERT INTO facture_sequence (annee, dernier_numero) VALUES (YEAR(CURRENT_DATE), 2);

-- =====================================================
-- 15. DETAIL_FACTURE
-- =====================================================

INSERT INTO detail_facture
(facture_id, designation, quantite, prix_unitaire)
VALUES
    (1, 'Détartrage', 1, 300.00),
    (1, 'Consultation', 1, 150.00),
    (2, 'Soin carie', 1, 400.00);

UPDATE consultation SET statut = 'VALIDEE' WHERE id_consultation IN (1, 2);
UPDATE facture SET statut = 'VALIDEE', date_validation = CURRENT_TIMESTAMP WHERE id_facture IN (1, 2);

-- =====================================================
-- 16. PAIEMENTS
-- =====================================================

INSERT INTO paiement
(facture_id, montant, date_paiement, mode_paiement, statut)
VALUES
    (1, 450.00, CURRENT_DATE, 'ESPECES', 'PAYE'),
    (2, 200.00, CURRENT_DATE, 'CARTE', 'PAYE');

UPDATE facture SET statut = 'PAYEE' WHERE id_facture = 1;

-- =====================================================
-- 17. ALLERGIES
-- =====================================================

INSERT INTO allergie (nom, description)
VALUES
    ('Pénicilline', 'Allergie aux antibiotiques de type pénicilline'),
    ('Latex', 'Allergie au latex'),
    ('Anesthésiques', 'Réaction aux anesthésiques locaux');

-- =====================================================
-- 18. PATIENT_ALLERGIE
-- =====================================================

INSERT INTO patient_allergie (patient_id, allergie_id)
VALUES
    (1, 1),
    (3, 2),
    (5, 3);

-- =====================================================
-- 19. NOTIFICATIONS
-- =====================================================

INSERT INTO notification
(utilisateur_id, titre, message, date_creation, lu)
VALUES
    (1, 'Bienvenue', 'Bienvenue sur Dental Soft', CURRENT_TIMESTAMP, FALSE),
    (2, 'Nouveau rendez-vous', 'Un nouveau rendez-vous a été enregistré', CURRENT_TIMESTAMP, FALSE),
    (1, 'Nouvelle consultation', 'Une consultation est planifiée', CURRENT_TIMESTAMP, FALSE);

-- =====================================================
-- 20. HISTORIQUE_ACTION
-- =====================================================

INSERT INTO historique_action
(utilisateur_id, action, description, date_action)
VALUES
    (1, 'CREATION', 'Création du compte médecin', CURRENT_TIMESTAMP),
    (2, 'CREATION', 'Création du compte secrétaire', CURRENT_TIMESTAMP);

-- =====================================================
-- 21. CABINET (parametres par defaut, modifiables par le medecin)
-- =====================================================

INSERT INTO cabinet (id_cabinet, nom, adresse, telephone, email)
VALUES (1, 'Cabinet dentaire Dental Soft', 'Rabat', '0537000000', 'contact@dentalsoft.ma');

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- VERIFICATION
-- =====================================================

SHOW TABLES;

SELECT login, statut_utilisateur, actif FROM utilisateur;
SELECT * FROM patient;
SELECT * FROM dossier_medical;
SELECT * FROM acte;
SELECT * FROM medicament;
SELECT * FROM rendez_vous;
SELECT * FROM facture;
