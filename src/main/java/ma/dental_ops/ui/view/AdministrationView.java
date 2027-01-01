package ma.dental_ops.ui.view;

import ma.dental_ops.dto.cabinet.Administration.*;
import ma.dental_ops.ui.controller.AdministrationController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte.Type;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.*;
import java.util.regex.Pattern;

final class AdministrationView extends MainView.PageLargeurFenetre {
    private final AdministrationController controller;
    private boolean chargement;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    AdministrationView(AdministrationController controller) {
        super(new BorderLayout(0,16));
        this.controller = controller;
        setBackground(Charte.FOND);
    }

    private static JPanel panneau(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static JButton bouton(String titre, Type icone, Runnable action) {
        var b = Charte.boutonSecondaire(titre,icone);
        b.addActionListener(e -> action.run());
        return b;
    }

    private <T> void charger(Callable<T> lecture, Consumer<T> rendu) {
        if (chargement) return;
        chargement = true;
        removeAll();
        add(Charte.libelle("Chargement…"));
        revalidate();
        repaint();
        new SwingWorker<T,Void>() {
            @Override protected T doInBackground() throws Exception { return lecture.call(); }
            @Override protected void done() {
                chargement = false;
                removeAll();
                try { rendu.accept(get()); }
                catch (Exception e) {
                    removeAll();
                    e.printStackTrace();
                    add(Charte.enTete(Type.INFO,"Données indisponibles","Vérifiez la connexion et la migration V13.",
                        bouton("Réessayer", Type.RECHERCHE, () -> charger(lecture,rendu))),BorderLayout.NORTH);
                }
                revalidate();
                repaint();
            }
        }.execute();
    }

    void actualiser() {
        charger(controller::bilan, b -> {
            add(Charte.enTete(Type.GRAPHIQUE,"Tableau de bord","Vue d’ensemble de la plateforme",
                    bouton("Actualiser",Type.TENDANCE,this::actualiser)),BorderLayout.NORTH);
            JPanel corps = panneau(new BorderLayout(0,16));
            corps.setBorder(BorderFactory.createEmptyBorder(0,26,24,26));
            long actifs = b.sites().stream().filter(Site::actif).count();
            long inactifs = b.sites().size()-actifs;
            JPanel stats = panneau(new GridLayout(1,4,14,0));
            stats.add(kpi("Cabinets",Type.BATIMENT,Charte.PETROLE,Charte.TURQUOISE_CLAIR,b.sites().size(),actifs+(actifs==1?" actif":" actifs")));
            stats.add(kpi("Désactivés",Type.ALIMENTATION,Charte.ORANGE,Charte.ORANGE_CLAIR,inactifs,"Cabinets"));
            stats.add(kpi("Utilisateurs",Type.UTILISATEURS,Charte.BLEU,Charte.BLEU_CLAIR,b.comptes(),b.inactifs()+(b.inactifs()==1?" compte désactivé":" comptes désactivés")));
            stats.add(kpi("Équipe",Type.COMPTES,Charte.VERT,Charte.VERT_CLAIR,b.medecins()+b.secretaires(),b.medecins()+(b.medecins()==1?" médecin · ":" médecins · ")+b.secretaires()+(b.secretaires()==1?" secrétaire":" secrétaires")));
            corps.add(stats,BorderLayout.NORTH);
            var graphiques = panneau(new GridLayout(1,2,16,0));
            var roles = carte("Répartition des comptes");
            var lignes = panneau(new GridLayout(3,1,0,8));
            lignes.add(barre("Médecins",b.medecins(),b.comptes(),Charte.TURQUOISE));
            lignes.add(barre("Secrétaires",b.secretaires(),b.comptes(),Charte.BLEU));
            lignes.add(barre("Administrateurs",b.administrateurs(),b.comptes(),Charte.ORANGE));
            roles.add(lignes);
            graphiques.add(roles);
            var evolution = carte("Créations de cabinets · 6 mois");
            var mois = panneau(new GridLayout(1,6,6,0));
            var fin = YearMonth.now();
            int[] nombres = new int[6];
            for (var site:b.sites()) {
                if (site.creation()==null) continue;
                long delta = java.time.temporal.ChronoUnit.MONTHS.between(YearMonth.from(site.creation()),fin);
                if (delta>=0 && delta<6) nombres[5-(int)delta]++;
            }
            int max = java.util.Arrays.stream(nombres).max().orElse(0);
            for (int i=0; i<6; i++) {
                var colonne = panneau(new BorderLayout(0,3));
                var jauge = new JProgressBar(SwingConstants.VERTICAL,0,Math.max(1,max));
                jauge.setPreferredSize(new Dimension(20,62));
                jauge.setForeground(Charte.TURQUOISE);
                jauge.setBackground(Charte.GRIS_CLAIR);
                jauge.setValue(nombres[i]);
                colonne.add(new JLabel(""+nombres[i],SwingConstants.CENTER),BorderLayout.NORTH);
                colonne.add(jauge);
                colonne.add(new JLabel(fin.minusMonths(5-i).format(DateTimeFormatter.ofPattern("MM/yy")),SwingConstants.CENTER),BorderLayout.SOUTH);
                mois.add(colonne);
            }
            evolution.add(max==0 ? Charte.libelle("Aucune création datée sur cette période.") : mois);
            graphiques.add(evolution);
            var suite = panneau(new BorderLayout(0,16));
            suite.add(graphiques,BorderLayout.NORTH);
            var derniers = carte("Derniers cabinets");
            var repartition = carte("État des cabinets");
            var statuts = panneau(new GridLayout(2,1,0,8));
            statuts.add(barre("Actifs",(int)actifs,b.sites().size(),Charte.VERT));
            statuts.add(barre("Désactivés",(int)inactifs,b.sites().size(),Charte.ORANGE));
            repartition.add(statuts);
            var liste = panneau(new GridLayout(0,1,0,6));
            b.sites().stream().limit(4).forEach(s -> liste.add(Charte.libelle(s.nom()+"  ·  "+(s.actif()?"Actif":"Désactivé"))));
            if (b.sites().isEmpty()) liste.add(Charte.libelle("Aucun cabinet enregistré."));
            derniers.add(liste);
            var bas = panneau(new BorderLayout(0,16));
            var details = panneau(new GridLayout(1,2,16,0));
            details.add(derniers);
            details.add(repartition);
            bas.add(details,BorderLayout.NORTH);
            bas.add(activite(b.activite(),true));
            suite.add(bas);
            corps.add(suite);
            add(corps);
        });
    }

    private static JComponent kpi(String nom,Type icone,Color couleur,Color fond,long nombre,String note) {
        var indicateur = new MainView.Indicateur(nom,icone,couleur,fond);
        indicateur.afficher(Long.toString(nombre),note,null,null);
        return indicateur;
    }

    private static JPanel carte(String titre) {
        var p = Charte.carte(18);
        p.setLayout(new BorderLayout(0,14));
        var libelle = Charte.libelle(titre);
        libelle.setFont(Charte.TITRE_CARTE);
        p.add(libelle,BorderLayout.NORTH);
        return p;
    }

    private static JPanel barre(String titre,int n,int total,Color couleur) {
        var ligne = panneau(new BorderLayout(12,0));
        var label = Charte.libelle(titre);
        label.setPreferredSize(new Dimension(132,22));
        ligne.add(label,BorderLayout.WEST);
        var bar = new JProgressBar(0,Math.max(1,total));
        bar.setBackground(Charte.GRIS_CLAIR);
        bar.setValue(n);
        bar.setPreferredSize(new Dimension(60,16));
        bar.setForeground(couleur);
        ligne.add(bar);
        ligne.add(Charte.libelle(""+n),BorderLayout.EAST);
        return ligne;
    }

    private static JTable tableau(String... titres) {
        var t = new JTable(new DefaultTableModel(titres,0) {
            @Override public boolean isCellEditable(int i,int j) { return false; }
        });
        Charte.styliserTable(t,42);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        return t;
    }

    private static JPanel activite(List<Evenement> evenements, boolean court) {
        var carte = carte(court ? "Activité récente" : "Historique des actions");
        var t = tableau("Date","Auteur","Action","Cabinet","Compte");
        for (var e:evenements) ((DefaultTableModel)t.getModel()).addRow(new Object[]{
                DATE.format(e.date()),e.auteur(),e.action(),e.cabinet(),e.compte()});
        t.getColumnModel().getColumn(2).setPreferredWidth(180);
        var scroll = Charte.defilement(t);
        if (court) scroll.setPreferredSize(new Dimension(400, 44+42*evenements.size()));
        carte.add(evenements.isEmpty() ? Charte.libelle("Aucune action enregistrée.") : scroll);
        return carte;
    }

    JPanel journal() {
        charger(controller::journal, liste -> {
            add(Charte.enTete(Type.HORLOGE,"Journal d’activité","Actions des administrateurs",
                    bouton("Actualiser",Type.TENDANCE,this::journal)),BorderLayout.NORTH);
            add(activite(liste,false));
        });
        return this;
    }

    JPanel selection(LongConsumer ouvrir) { return afficherSites(ouvrir,true); }
    JPanel cabinets(LongConsumer ouvrir) { return afficherSites(ouvrir,false); }

    private JPanel afficherSites(LongConsumer ouvrir, boolean comptes) {
        charger(controller::bilan, b -> {
            var nouveau = Charte.boutonPrincipal("Nouveau cabinet",Type.PLUS);
            nouveau.addActionListener(e -> editer(null,ouvrir));
            add(Charte.enTete(comptes?Type.COMPTES:Type.BATIMENT, comptes?"Utilisateurs":"Cabinets",
                    comptes?"Sélectionnez le cabinet des utilisateurs.":"Coordonnées et état des cabinets",
                    comptes?bouton("Administrateurs",Type.CLE,()->ouvrir.accept(0)):nouveau),BorderLayout.NORTH);
            var cadre = Charte.carte(18);
            cadre.setLayout(new BorderLayout(0,14));
            var t = tableau("Nom","Ville","Téléphone","Comptes","Statut","Création");
            t.getColumnModel().getColumn(0).setPreferredWidth(200);
            t.getColumnModel().getColumn(5).setPreferredWidth(130);
            for (Site s:b.sites()) ((DefaultTableModel)t.getModel()).addRow(new Object[]{
                    s.nom(),s.ville(),s.telephone(),s.comptes(),s.actif()?"Actif":"Désactivé",
                    s.creation()==null?"Non renseignée":DATE.format(s.creation())});
            var recherche = Charte.champ(new JTextField());
            recherche.putClientProperty("JTextField.placeholderText","Rechercher un cabinet par nom ou ville…");
            recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
                void filtrer() {
                    ((TableRowSorter<?>)t.getRowSorter()).setRowFilter(RowFilter.regexFilter("(?iu)"+Pattern.quote(recherche.getText()),0,1));
                }
                public void insertUpdate(javax.swing.event.DocumentEvent e){ filtrer(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e){ filtrer(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e){ filtrer(); }
            });
            cadre.add(recherche,BorderLayout.NORTH);
            cadre.add(b.sites().isEmpty()?Charte.libelle("Aucun cabinet enregistré."):Charte.defilement(t));
            Consumer<Consumer<Site>> selection = action -> {
                if (t.getSelectedRow()<0) JOptionPane.showMessageDialog(this,"Sélectionnez un cabinet.");
                else action.accept(b.sites().get(t.convertRowIndexToModel(t.getSelectedRow())));
            };
            var actions = panneau(new FlowLayout(FlowLayout.RIGHT,8,0));
            if (!comptes) {
                actions.add(bouton("Détails et modification",Type.CRAYON,()->selection.accept(s->editer(s,ouvrir))));
                actions.add(bouton("Activer / désactiver",Type.ALIMENTATION,()->selection.accept(s->{
                    String message = s.actif()?"Désactiver ce cabinet et fermer les sessions de son équipe ?":"Réactiver ce cabinet ?";
                    if (JOptionPane.showConfirmDialog(this,message,s.nom(),JOptionPane.YES_NO_OPTION)==0) {
                        try { controller.basculer(s); cabinets(ouvrir); }
                        catch (Exception e) { erreur(e); }
                    }
                })));
            }
            var utilisateurs = Charte.boutonPrincipal("Voir les comptes",Type.COMPTES);
            utilisateurs.addActionListener(e -> selection.accept(s -> ouvrir.accept(s.id())));
            actions.add(utilisateurs);
            cadre.add(actions,BorderLayout.SOUTH);
            add(cadre);
        });
        return this;
    }

    private void erreur(Exception e) {
        JOptionPane.showMessageDialog(this,e instanceof IllegalArgumentException ? e.getMessage() :
            "Enregistrement impossible. Actualisez la liste et vérifiez la connexion.","Cabinets",JOptionPane.ERROR_MESSAGE);
    }

    private void editer(Site s, LongConsumer ouvrir) {
        String[] noms = {"Nom","Ville","Adresse","Téléphone","E-mail","Logo (facultatif)"};
        String[] valeurs = s==null ? new String[6] : new String[]{s.nom(),s.ville(),s.adresse(),s.telephone(),s.email(),s.logo()};
        var form = Charte.carte(18);
        form.setLayout(new GridLayout(0,2,12,10));
        var champs = new JTextField[6];
        for (int i=0;i<6;i++) {
            champs[i]=Charte.champ(new JTextField(valeurs[i],22));
            form.add(Charte.libelle(noms[i]));
            if (i<5) form.add(champs[i]);
            else {
                var ligne = panneau(new BorderLayout(4,0));
                ligne.add(champs[i]);
                ligne.add(bouton("…",Type.RECHERCHE,()->{
                    var choix = new JFileChooser();
                    if (choix.showOpenDialog(form)==JFileChooser.APPROVE_OPTION)
                        champs[5].setText(choix.getSelectedFile().getAbsolutePath());
                }),BorderLayout.EAST);
                form.add(ligne);
            }
        }
        while (JOptionPane.showOptionDialog(this,form,s==null?"Nouveau cabinet":"Détails du cabinet",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE,null,new String[]{"Enregistrer","Annuler"},"Enregistrer")==0) {
            try {
                for (int i=0;i<6;i++) valeurs[i]=champs[i].getText().trim();
                controller.enregistrer(new Site(s==null?0:s.id(),valeurs[0],valeurs[1],valeurs[2],
                    valeurs[3],valeurs[4],valeurs[5],s==null||s.actif(),s==null?null:s.creation(),0));
                cabinets(ouvrir);
                return;
            } catch (Exception e) { erreur(e); }
        }
    }
}
