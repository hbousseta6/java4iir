USE dental_ops_db;

-- =====================================================
-- CABINET (US-18, CA-07 : parametres du cabinet, une seule ligne)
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

INSERT IGNORE INTO cabinet (id_cabinet, nom, adresse, telephone, email)
VALUES (1, 'Cabinet dentaire DentalSoft', 'Rabat', '0537000000', 'contact@dentalsoft.ma');
