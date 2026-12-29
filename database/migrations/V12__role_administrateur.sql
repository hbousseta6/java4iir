USE dental_ops_db;

-- =====================================================
-- V12 : role ADMINISTRATEUR (US-18)
-- A executer une fois sur une base deja creee. Une installation neuve recoit
-- le role et le compte par src/main/resources/sql/schema.sql et seed.sql.
-- =====================================================

ALTER TABLE utilisateur
    MODIFY statut_utilisateur ENUM('SECRETAIRE', 'MEDECIN', 'ADMINISTRATEUR') NOT NULL;

-- Premier compte : login admin, mot de passe Admin123! (a changer apres la premiere connexion).
-- Rien n'est ajoute si un administrateur ou ce login existe deja.
INSERT INTO utilisateur (nom_utilisateur, prenom_utilisateur, email, login, mot_de_passe, statut_utilisateur, actif)
SELECT 'Dental Soft', 'Admin', 'admin@dentalsoft.ma', 'admin',
       '$2a$10$9mqjioe.4VSOLeDIoKw3s.8QAVmBYNe6HfsJS.uyLUB2Qsq5uuV.6', 'ADMINISTRATEUR', TRUE
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM utilisateur
    WHERE statut_utilisateur = 'ADMINISTRATEUR' OR login = 'admin' OR email = 'admin@dentalsoft.ma'
);
