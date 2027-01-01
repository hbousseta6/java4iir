package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Consultation;
import ma.dental_ops.ui.view.charte.Charte;

import javax.swing.*;
import java.awt.*;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/** Consultations d'un patient, proposées dans une liste pour lui rattacher une ordonnance ou un certificat. */
final class ConsultationsPatient {

    private final Supplier<List<Consultation>> lecture;
    private final JComboBox<Consultation> liste = Charte.liste(new JComboBox<>());
    private List<Consultation> consultations = List.of();

    ConsultationsPatient(Supplier<List<Consultation>> lecture) {
        this.lecture = lecture;
        liste.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur, int index,
                                                          boolean selection, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selection, focus);
                if (valeur instanceof Consultation c) {
                    setText("N° " + c.getIdConsultation() + " du " + Charte.date(c.getDateConsultation()));
                } else {
                    setText("Aucune consultation");
                }
                return this;
            }
        });
    }

    JComboBox<Consultation> liste() {
        return liste;
    }

    /** Relit les consultations, la plus récente d'abord, et garde celle qui était choisie. */
    void recharger() {
        Consultation avant = (Consultation) liste.getSelectedItem();
        consultations = lecture.get().stream()
                .sorted(Comparator.comparing(Consultation::getIdConsultation).reversed()).toList();
        liste.removeAllItems();
        for (Consultation c : consultations) {
            liste.addItem(c);
            if (avant != null && avant.getIdConsultation().equals(c.getIdConsultation())) {
                liste.setSelectedItem(c);
            }
        }
    }

    Long choisie() {
        Consultation c = (Consultation) liste.getSelectedItem();
        if (c == null) {
            throw new IllegalArgumentException("Ce patient n'a pas encore de consultation.");
        }
        return c.getIdConsultation();
    }

    boolean contient(Long consultationId) {
        return consultations.stream().anyMatch(c -> c.getIdConsultation().equals(consultationId));
    }
}
