package com.bloodlink.ui.lab;

import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.service.InventoryService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.Card;
import com.bloodlink.ui.components.DataTable;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.ui.components.WorkAreaPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Lab technician: infectious-disease screening of newly collected (quarantined) units. */
public class ScreeningPanel extends WorkAreaPanel {

    private final InventoryService service = new InventoryService();
    private final ListTableModel<BloodUnit> model = new ListTableModel<>();
    private final DataTable<BloodUnit> table;
    private final JButton pass = UiTheme.button("Mark Screening Passed", UiTheme.SUCCESS);
    private final JButton failButton = UiTheme.button("Mark Failed / Discard", UiTheme.DANGER);

    public ScreeningPanel(Session session) {
        super(session, "Unit Screening", "Quarantined units waiting for infectious-disease screening");
        model.column("Unit code", BloodUnit::getUnitCode).column("Blood", BloodUnit::getBloodType)
                .column("Component", BloodUnit::getComponent).column("Donor", u -> Fmt.text(u.getDonorName()))
                .column("Collected", BloodUnit::getCollectedOn).column("Expires", BloodUnit::getExpiresOn)
                .column("Status", BloodUnit::getStatus).column("Notes", u -> Fmt.text(u.getNotes()));
        table = new DataTable<>(model);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        pass.addActionListener(e -> {
            BloodUnit u = table.getSelected();
            if (u != null && Ui.run(this, () -> service.screenUnit(u, true, null))) {
                refresh();
                Ui.info(this, "Unit " + u.getUnitCode() + " is now available for crossmatching.");
            }
        });
        failButton.addActionListener(e -> {
            BloodUnit u = table.getSelected();
            if (u == null) {
                return;
            }
            String reason = Ui.prompt(this, "Discard " + u.getUnitCode(), "Screening result / reason:", "");
            if (reason != null && Ui.run(this, () -> service.screenUnit(u, false, reason))) {
                refresh();
                Ui.info(this, "Unit " + u.getUnitCode() + " was discarded.");
            }
        });
        JButton refresh = UiTheme.secondaryButton("Refresh");
        refresh.addActionListener(e -> refresh());
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(pass);
        bar.add(failButton);
        bar.add(refresh);
        JPanel inner = new JPanel(new BorderLayout(0, 10));
        inner.setOpaque(false);
        inner.add(table.inScrollPane(), BorderLayout.CENTER);
        inner.add(bar, BorderLayout.SOUTH);
        setBody(new Card("Units in quarantine", inner));
        updateButtons();
    }

    private void updateButtons() {
        boolean selected = table.getSelected() != null;
        pass.setEnabled(selected);
        failButton.setEnabled(selected);
    }

    @Override
    protected void reload() {
        model.setRows(service.listUnits(session.getEnterpriseId(), UnitStatus.QUARANTINE));
        updateButtons();
    }
}
