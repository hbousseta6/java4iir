package ma.dental_ops.ui.view;

import ma.dental_ops.dto.PatientSecretariatDTO;

import javax.swing.table.AbstractTableModel;
import java.util.List;

/** T06 : modèle du tableau des patients (E-04), en lecture seule. */
public class PatientTableModel extends AbstractTableModel {

    private static final String[] COLONNES = {"ID", "Nom", "Prénom", "Téléphone", "Email", "État"};

    private List<PatientSecretariatDTO> patients = List.of();

    public void remplacer(List<PatientSecretariatDTO> nouveaux) {
        patients = List.copyOf(nouveaux);
        fireTableDataChanged();
    }

    public PatientSecretariatDTO getPatient(int ligne) {
        return patients.get(ligne);
    }

    @Override
    public int getRowCount() {
        return patients.size();
    }

    @Override
    public int getColumnCount() {
        return COLONNES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLONNES[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == 0 ? Long.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        PatientSecretariatDTO p = patients.get(row);
        return switch (column) {
            case 0 -> p.getId();
            case 1 -> p.getNom();
            case 2 -> p.getPrenom();
            case 3 -> p.getTelephone();
            case 4 -> p.getEmail();
            default -> p.isArchive() ? "Archivé" : "Actif";
        };
    }
}
