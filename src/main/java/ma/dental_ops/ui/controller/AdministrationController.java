package ma.dental_ops.ui.controller;

import ma.dental_ops.dto.cabinet.Administration.*;
import ma.dental_ops.service.implementation.AdministrationService;
import java.sql.SQLException;
import java.util.List;

public record AdministrationController(AdministrationService service) {
    public Bilan bilan() throws SQLException { return service.bilan(); }
    public List<Evenement> journal() throws SQLException { return service.journal(); }
    public void basculer(Site site) throws SQLException { service.basculer(site); }
    public void enregistrer(Site site) throws SQLException { service.enregistrer(site); }
}
