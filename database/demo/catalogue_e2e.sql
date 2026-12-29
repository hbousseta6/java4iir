-- Donnees fictives reservees au conteneur de demonstration.
USE dental_ops_db;
SET NAMES utf8mb4;

INSERT INTO acte (libelle, description, prix, duree_minutes, actif)
SELECT 'DEMO - Soin conservateur', 'Acte fictif pour la presentation E2E', 400.00, 30, TRUE
WHERE NOT EXISTS (SELECT 1 FROM acte WHERE libelle = 'DEMO - Soin conservateur');

INSERT INTO acte (libelle, description, prix, duree_minutes, actif)
SELECT 'DEMO - Extraction', 'Acte fictif pour la presentation E2E', 450.00, 30, TRUE
WHERE NOT EXISTS (SELECT 1 FROM acte WHERE libelle = 'DEMO - Extraction');
