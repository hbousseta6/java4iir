package ma.dental_ops.ui.langue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduction des textes de l'application à partir d'un fichier du dossier « langues ».
 * Chaque ligne s'écrit {@code texte français = traduction}. Une ligne peut contenir :
 * <ul>
 *     <li>{@code {n}} : un nombre ;</li>
 *     <li>{@code {0}}, {@code {1}}… : un texte recopié (nom d'un patient, montant…) ;</li>
 *     <li>{@code {t0}}, {@code {t1}}… : un texte traduit à son tour (date, statut…).</li>
 * </ul>
 * Un texte absent du fichier est rendu tel quel : les données de la base ne changent pas.
 */
final class Dictionnaire {

    private static final Locale FR = Locale.FRENCH;
    private static final Locale EN = Locale.ENGLISH;
    private static final String SEPARATEUR = " = ";
    private static final int TAILLE_CACHE = 5000;

    private static final Pattern VARIABLE = Pattern.compile("\\{(n\\d?|t?\\d)}");
    private static final Pattern BALISE = Pattern.compile("<[^>]*>|&nbsp;|&#\\d+;");
    private static final Pattern FIN_DE_PHRASE = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern NOMBRE_DATE = Pattern.compile("\\d{1,4}([/:]\\d{2,4}){0,2}");
    private static final Pattern ANNEE = Pattern.compile(".*\\b\\d{4}\\b.*");
    private static final Map<String, String> NOMS_LONGS = nomsDeDate(TextStyle.FULL);
    private static final Map<String, String> NOMS_COURTS = nomsDeDate(TextStyle.SHORT);

    private final Map<String, String> textes = new HashMap<>();
    private final Map<String, String> majuscules = new HashMap<>();
    private final List<Modele> modeles = new ArrayList<>();
    /** Les tableaux redemandent les mêmes textes à chaque affichage. */
    private final Map<String, String> cache = Collections.synchronizedMap(
            new LinkedHashMap<>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> ancien) {
                    return size() > TAILLE_CACHE;
                }
            });

    Dictionnaire(List<String> lignes) {
        for (String ligne : lignes) {
            if (ligne.isBlank() || ligne.startsWith("#")) {
                continue;
            }
            int s = ligne.indexOf(SEPARATEUR);
            if (s <= 0) {
                throw new IllegalArgumentException("Ligne de traduction invalide : " + ligne);
            }
            String source = normaliser(ligne.substring(0, s).strip());
            String cible = ligne.substring(s + SEPARATEUR.length()).strip();
            if (VARIABLE.matcher(source).find()) {
                modeles.add(new Modele(source, cible));
            } else {
                textes.put(source, cible);
                majuscules.putIfAbsent(source.toUpperCase(FR), cible.toUpperCase(EN));
            }
        }
        // Le modèle le plus précis d'abord
        modeles.sort(Comparator.comparingInt(Modele::precision).reversed());
    }

    /** Lit {@code /langues/<fichier>} dans les ressources de l'application. */
    static Dictionnaire charger(String fichier) {
        try (InputStream flux = Dictionnaire.class.getResourceAsStream("/langues/" + fichier)) {
            if (flux == null) {
                throw new IllegalStateException("Fichier de langue introuvable : " + fichier);
            }
            BufferedReader lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8));
            return new Dictionnaire(lecteur.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Traduction du texte, ou le texte lui-même s'il n'est pas connu. */
    String traduire(String texte) {
        if (texte == null || texte.chars().noneMatch(Character::isLetter)) {
            return texte;
        }
        String connue = cache.get(texte);
        if (connue == null) {
            connue = texte.regionMatches(true, 0, "<html>", 0, 6) ? html(texte) : entoure(texte);
            cache.put(texte, connue);
        }
        return connue;
    }

    /** Traduit chaque morceau de texte entre deux balises, sans toucher aux balises ni aux symboles. */
    private String html(String texte) {
        StringBuilder resultat = new StringBuilder();
        Matcher m = BALISE.matcher(texte);
        int debut = 0;
        while (m.find()) {
            resultat.append(entoure(texte.substring(debut, m.start()))).append(m.group());
            debut = m.end();
        }
        return resultat.append(entoure(texte.substring(debut))).toString();
    }

    /** Garde les espaces placés avant et après le texte. */
    private String entoure(String texte) {
        String coeur = normaliser(texte).strip();
        String traduit = coeur.isEmpty() ? null : phrase(coeur);
        if (traduit == null) {
            return texte;
        }
        String net = texte.replace('\u00A0', ' ');
        int avant = net.length() - net.stripLeading().length();
        int apres = net.stripTrailing().length();
        return texte.substring(0, avant) + traduit + texte.substring(apres);
    }

    /** Traduction d'un texte sans espaces autour, ou null s'il n'est pas connu. */
    private String phrase(String texte) {
        String exact = textes.get(texte);
        if (exact != null) {
            return exact;
        }
        if (texte.contains("\n")) {
            return parMorceaux(texte.split("\n", -1), "\n");
        }
        for (Modele modele : modeles) {
            String traduit = modele.appliquer(texte);
            if (traduit != null) {
                return traduit;
            }
        }
        String date = date(texte);
        if (date != null) {
            return date;
        }
        if (texte.equals(texte.toUpperCase(FR)) && majuscules.containsKey(texte)) {
            return majuscules.get(texte);
        }
        // Libellé d'un champ : « Nom * », « Nom : »
        for (String fin : new String[]{" *", " :"}) {
            if (texte.endsWith(fin)) {
                String debut = phrase(texte.substring(0, texte.length() - fin.length()));
                return debut == null ? null : debut + (fin.equals(" :") ? ":" : fin);
            }
        }
        // Message de plusieurs phrases ; un texte sans point final vient plutôt de la base
        String[] phrases = FIN_DE_PHRASE.split(texte);
        return phrases.length > 1 && ".!?".indexOf(texte.charAt(texte.length() - 1)) >= 0
                ? parMorceaux(phrases, " ") : null;
    }

    /** Traduit les lignes ou les phrases connues et garde les autres ; null si aucune n'est connue. */
    private String parMorceaux(String[] morceaux, String lien) {
        boolean trouve = false;
        for (int i = 0; i < morceaux.length; i++) {
            String morceau = morceaux[i].strip();
            String traduit = morceau.isEmpty() ? null : phrase(morceau);
            if (traduit != null) {
                morceaux[i] = traduit;
                trouve = true;
            }
        }
        return trouve ? String.join(lien, morceaux) : null;
    }

    /** « mardi 29 décembre 2026 », « mar. 29/12 10:00 », « déc. 26 »… ; null si ce n'est pas une date. */
    private static String date(String texte) {
        String[] mots = texte.split(" ");
        // « août » s'écrit pareil en long et en court : on suit le reste de la date
        boolean court = texte.contains(".") || !ANNEE.matcher(texte).matches();
        boolean nombre = false;
        boolean nom = false;
        for (int i = 0; i < mots.length; i++) {
            String mot = mots[i];
            if (NOMBRE_DATE.matcher(mot).matches()) {
                nombre = true;
            } else if (!mot.equals("–") && !mot.equals("-") && !mot.equals("→")) {
                String cle = mot.toLowerCase(FR).replace(".", "");
                mots[i] = court ? NOMS_COURTS.getOrDefault(cle, NOMS_LONGS.get(cle))
                        : NOMS_LONGS.getOrDefault(cle, NOMS_COURTS.get(cle));
                if (mots[i] == null) {
                    return null;
                }
                nom = true;
            }
        }
        return nombre && nom ? String.join(" ", mots) : null;
    }

    private static Map<String, String> nomsDeDate(TextStyle style) {
        Map<String, String> noms = new HashMap<>();
        for (Month m : Month.values()) {
            noms.put(m.getDisplayName(style, FR).replace(".", ""), m.getDisplayName(style, EN));
        }
        for (DayOfWeek j : DayOfWeek.values()) {
            noms.put(j.getDisplayName(style, FR).replace(".", ""), j.getDisplayName(style, EN));
        }
        return Map.copyOf(noms);
    }

    /** Même écriture pour l'apostrophe et les espaces. */
    private static String normaliser(String texte) {
        return texte.replace('’', '\'').replaceAll("[ \\u00A0\\u202F]+", " ");
    }

    /** Ligne du fichier qui contient des variables. */
    private final class Modele {
        private final Pattern motif;
        private final List<String> variables = new ArrayList<>();
        private final String cible;
        private final int precision;

        Modele(String source, String cible) {
            this.cible = cible;
            StringBuilder regex = new StringBuilder();
            Matcher m = VARIABLE.matcher(source);
            int debut = 0;
            int lettres = 0;
            while (m.find()) {
                regex.append(Pattern.quote(source.substring(debut, m.start())));
                regex.append(m.group(1).startsWith("n") ? "(\\d+)" : "(.+?)");
                variables.add(m.group(1));
                lettres += m.start() - debut;
                debut = m.end();
            }
            regex.append(Pattern.quote(source.substring(debut)));
            this.precision = lettres + source.length() - debut;
            this.motif = Pattern.compile(regex.toString());
        }

        int precision() {
            return precision;
        }

        String appliquer(String texte) {
            Matcher m = motif.matcher(texte);
            if (!m.matches()) {
                return null;
            }
            Matcher variable = VARIABLE.matcher(cible);
            StringBuilder resultat = new StringBuilder();
            while (variable.find()) {
                String nom = variable.group(1);
                String valeur = m.group(variables.indexOf(nom) + 1);
                variable.appendReplacement(resultat,
                        Matcher.quoteReplacement(nom.startsWith("t") ? traduire(valeur) : valeur));
            }
            return variable.appendTail(resultat).toString();
        }
    }
}
