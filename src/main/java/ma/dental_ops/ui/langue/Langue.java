package ma.dental_ops.ui.langue;

import java.util.Locale;

/** Langues proposées dans « Paramètres ». L'application est écrite en français. */
public enum Langue {

    FRANCAIS("Français", Locale.FRENCH, null),
    ANGLAIS("English", Locale.ENGLISH, "anglais.txt");

    private final String libelle;
    private final Locale locale;
    private final String fichier;

    Langue(String libelle, Locale locale, String fichier) {
        this.libelle = libelle;
        this.locale = locale;
        this.fichier = fichier;
    }

    /** Nom de la langue, écrit dans cette langue. */
    public String libelle() {
        return libelle;
    }

    /** Langue des boutons fournis par Java (Oui / Non, choix d'un fichier). */
    Locale locale() {
        return locale;
    }

    /** Fichier de traduction du dossier « langues » ; null pour le français. */
    String fichier() {
        return fichier;
    }

    /** Langue enregistrée sous ce nom ; FRANCAIS si le nom est absent ou inconnu. */
    public static Langue depuis(String nom) {
        for (Langue l : values()) {
            if (l.name().equals(nom)) {
                return l;
            }
        }
        return FRANCAIS;
    }
}
