package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.dto.utilisateur.UtilisateurUpdateRequest;
import ma.dental_ops.service.api.UtilisateurFormValidator;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class UtilisateurFormValidatorImpl implements UtilisateurFormValidator {

    public static final int MOT_DE_PASSE_MIN = 8;
    public static final int MOT_DE_PASSE_MAX_OCTETS = 72;

    private static final Pattern LOGIN = Pattern.compile("[A-Za-z0-9._-]{3,50}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}");
    private static final Pattern TELEPHONE = Pattern.compile("\\+?[0-9][0-9 ()-]{6,19}");

    @Override
    public Map<String, String> validerCreation(UtilisateurCreateRequest r) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null) {
            erreurs.put(CHAMP_COMPTE, "Les informations du compte sont obligatoires.");
            return erreurs;
        }
        validerIdentite(r.nom(), r.prenom(), erreurs);

        if (vide(r.login())) {
            erreurs.put(CHAMP_LOGIN, "Le login est obligatoire.");
        } else if (!LOGIN.matcher(r.login().trim()).matches()) {
            erreurs.put(CHAMP_LOGIN, "Le login doit contenir 3 à 50 lettres, chiffres, points, tirets ou _.");
        }

        validerContact(r.email(), r.telephone(), erreurs);
        validerRole(r.role(), erreurs);
        erreurs.putAll(validerMotDePasse(r.motDePasse(), r.confirmationMotDePasse()));

        if (r.numeroOrdre() != null && r.numeroOrdre().trim().length() > 50) {
            erreurs.put("numeroOrdre", "Le numéro d'ordre ne doit pas dépasser 50 caractères.");
        }
        return erreurs;
    }

    @Override
    public Map<String, String> validerModification(UtilisateurUpdateRequest r) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null || r.id() == null) {
            erreurs.put(CHAMP_COMPTE, "Aucun compte sélectionné.");
            return erreurs;
        }
        validerIdentite(r.nom(), r.prenom(), erreurs);
        validerContact(r.email(), r.telephone(), erreurs);
        validerRole(r.role(), erreurs);
        return erreurs;
    }

    @Override
    public Map<String, String> validerMotDePasse(String motDePasse, String confirmation) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (motDePasse == null || motDePasse.isEmpty()) {
            erreurs.put(CHAMP_MOT_DE_PASSE, "Le mot de passe est obligatoire.");
        } else if (motDePasse.length() < MOT_DE_PASSE_MIN
                || !motDePasse.chars().anyMatch(Character::isLetter)
                || !motDePasse.chars().anyMatch(Character::isDigit)) {
            erreurs.put(CHAMP_MOT_DE_PASSE,
                    "Au moins 8 caractères, dont une lettre et un chiffre.");
        } else if (motDePasse.getBytes(StandardCharsets.UTF_8).length > MOT_DE_PASSE_MAX_OCTETS) {
            erreurs.put(CHAMP_MOT_DE_PASSE, "Le mot de passe ne doit pas dépasser 72 caractères.");
        }
        if (motDePasse != null && !motDePasse.isEmpty() && !motDePasse.equals(confirmation)) {
            erreurs.put(CHAMP_CONFIRMATION, "La confirmation ne correspond pas au mot de passe.");
        }
        return erreurs;
    }

    @Override
    public Map<String, String> validerCabinet(CabinetDto p) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (p == null || vide(p.nom())) {
            erreurs.put(CHAMP_NOM, "Le nom du cabinet est obligatoire.");
            return erreurs;
        }
        if (p.nom().trim().length() > 150) {
            erreurs.put(CHAMP_NOM, "Le nom ne doit pas dépasser 150 caractères.");
        }
        if (p.adresse() != null && p.adresse().trim().length() > 255) {
            erreurs.put(CHAMP_ADRESSE, "L'adresse ne doit pas dépasser 255 caractères.");
        }
        if (!vide(p.telephone()) && !TELEPHONE.matcher(p.telephone().trim()).matches()) {
            erreurs.put(CHAMP_TELEPHONE, "Numéro de téléphone invalide.");
        }
        if (!vide(p.email()) && !EMAIL.matcher(p.email().trim()).matches()) {
            erreurs.put(CHAMP_EMAIL, "Adresse e-mail invalide.");
        }
        if (p.logoChemin() != null && p.logoChemin().trim().length() > 255) {
            erreurs.put(CHAMP_LOGO, "Le chemin du logo est trop long.");
        }
        return erreurs;
    }

    private static void validerIdentite(String nom, String prenom, Map<String, String> erreurs) {
        if (vide(nom)) {
            erreurs.put(CHAMP_NOM, "Le nom est obligatoire.");
        } else if (nom.trim().length() > 100) {
            erreurs.put(CHAMP_NOM, "Le nom ne doit pas dépasser 100 caractères.");
        }
        if (vide(prenom)) {
            erreurs.put(CHAMP_PRENOM, "Le prénom est obligatoire.");
        } else if (prenom.trim().length() > 100) {
            erreurs.put(CHAMP_PRENOM, "Le prénom ne doit pas dépasser 100 caractères.");
        }
    }

    private static void validerContact(String email, String telephone, Map<String, String> erreurs) {
        if (vide(email)) {
            erreurs.put(CHAMP_EMAIL, "L'adresse e-mail est obligatoire.");
        } else if (email.trim().length() > 150 || !EMAIL.matcher(email.trim()).matches()) {
            erreurs.put(CHAMP_EMAIL, "Adresse e-mail invalide.");
        }
        if (!vide(telephone) && !TELEPHONE.matcher(telephone.trim()).matches()) {
            erreurs.put(CHAMP_TELEPHONE, "Numéro de téléphone invalide.");
        }
    }

    private static void validerRole(StatutUtilisateur role, Map<String, String> erreurs) {
        if (role == null) {
            erreurs.put(CHAMP_ROLE, "Le rôle est obligatoire.");
        } else if (!estRoleAttribuable(role)) {
            erreurs.put(CHAMP_ROLE, "Ce rôle ne peut pas être attribué.");
        }
    }

    /** Trois rôles existent : administrateur, médecin et secrétaire. */
    public static boolean estRoleAttribuable(StatutUtilisateur role) {
        return role == StatutUtilisateur.MEDECIN
                || role == StatutUtilisateur.SECRETAIRE
                || role == StatutUtilisateur.ADMINISTRATEUR;
    }

    private static boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
