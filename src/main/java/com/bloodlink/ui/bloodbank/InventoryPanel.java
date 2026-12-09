package com.bloodlink.ui.bloodbank;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.Donor;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.service.InventoryService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.DatePicker;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.UiTheme;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Blood bank admin: CRUD of the blood unit inventory. */
public class InventoryPanel extends CrudPanel<BloodUnit> {

    private static final String NO_DONOR = "— not linked to a donor —";

    private final InventoryService service = new InventoryService();
    private final JTextField code = new JTextField();
    private final JComboBox<Object> donor = new JComboBox<>();
    private final JComboBox<BloodType> bloodType = new JComboBox<>(BloodType.values());
    private final JComboBox<Component> component = new JComboBox<>(Component.values());
    private final JSpinner volume = new JSpinner(new SpinnerNumberModel(450, 50, 600, 10));
    private final DatePicker collected = new DatePicker(LocalDate.now());
    private final DatePicker expires = new DatePicker(LocalDate.now().plusDays(35));
    private final JComboBox<UnitStatus> status = new JComboBox<>(UnitStatus.values());
    private final JTextField notes = new JTextField();
    private final JLabel allocation = new JLabel();
    private boolean filling;

    public InventoryPanel(Session session) {
        super(session, "Blood Inventory", "Every unit held by " + session.getEnterpriseName(), "Blood unit");
        component.addActionListener(e -> applyComponentDefaults());
        collected.addChangeListener(e -> applyComponentDefaults());
        donor.addActionListener(e -> {
            if (!filling && donor.getSelectedItem() instanceof Donor d) {
                bloodType.setSelectedItem(d.getBloodType());
            }
        });
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<BloodUnit> m) {
        m.column("Unit code", BloodUnit::getUnitCode).column("Blood", BloodUnit::getBloodType)
                .column("Component", BloodUnit::getComponent).column("ml", BloodUnit::getVolumeMl)
                .column("Collected", BloodUnit::getCollectedOn).column("Expires", BloodUnit::getExpiresOn)
                .column("Days left", u -> u.isExpired() ? "Expired" : String.valueOf(u.getDaysToExpiry()))
                .column("Status", BloodUnit::getStatus)
                .column("Request", u -> u.getReservedForRequestId() == null ? "" : "#" + u.getReservedForRequestId());
    }

    @Override
    protected void buildForm(FormPanel f) {
        allocation.setForeground(UiTheme.MUTED);
        f.add("Unit code", code).add("Donor", donor).add("Blood type", bloodType).add("Component", component)
                .add("Volume (ml)", volume).add("Collected on", collected).add("Expires on", expires)
                .add("Status", status).add("Notes", notes).addFull(allocation);
    }

    @Override
    protected List<BloodUnit> loadRows() {
        return service.listUnits(session.getEnterpriseId());
    }

    @Override
    protected void afterReload() {
        List<Object> items = new ArrayList<>();
        items.add(NO_DONOR);
        items.addAll(service.listDonors(session.getEnterpriseId()));
        donor.setModel(new DefaultComboBoxModel<>(items.toArray()));
    }

    private void applyComponentDefaults() {
        if (filling) {
            return;
        }
        Component c = (Component) component.getSelectedItem();
        if (c != null) {
            expires.setDate(collected.getDate().plusDays(c.getShelfLifeDays()));
            if (selected() == null) {
                volume.setValue(c.getDefaultVolumeMl());
            }
        }
    }

    @Override
    protected void fillForm(BloodUnit u) {
        filling = true;
        try {
            code.setText(u.getUnitCode());
            donor.setSelectedIndex(0);
            for (int i = 1; i < donor.getItemCount(); i++) {
                if (donor.getItemAt(i) instanceof Donor d && u.getDonorId() != null && d.getId() == u.getDonorId()) {
                    donor.setSelectedIndex(i);
                }
            }
            bloodType.setSelectedItem(u.getBloodType());
            component.setSelectedItem(u.getComponent());
            volume.setValue(u.getVolumeMl());
            collected.setDate(u.getCollectedOn());
            expires.setDate(u.getExpiresOn());
            status.setSelectedItem(u.getStatus());
            notes.setText(Fmt.text(u.getNotes()));
            allocation.setText(u.getReservedForRequestId() == null ? " "
                    : FormPanel.wrap("Allocated to supply request #" + u.getReservedForRequestId()
                    + " — status is managed by the workflow."));
            status.setEnabled(u.getReservedForRequestId() == null);
        } finally {
            filling = false;
        }
    }

    @Override
    protected void clearForm() {
        filling = true;
        try {
            code.setText(service.suggestUnitCode());
            if (donor.getItemCount() > 0) {
                donor.setSelectedIndex(0);
            }
            bloodType.setSelectedIndex(0);
            component.setSelectedItem(Component.PACKED_RBC);
            collected.setDate(LocalDate.now());
            status.setSelectedItem(UnitStatus.QUARANTINE);
            status.setEnabled(true);
            notes.setText("");
            allocation.setText(FormPanel.wrap("New units normally start in Quarantine until the lab screens them."));
        } finally {
            filling = false;
        }
        applyComponentDefaults();
    }

    @Override
    protected BloodUnit readForm(BloodUnit existing) {
        BloodUnit u = new BloodUnit();
        if (existing != null) {
            u.setId(existing.getId());
        }
        u.setEnterpriseId(session.getEnterpriseId());
        u.setUnitCode(code.getText());
        u.setDonorId(donor.getSelectedItem() instanceof Donor d ? d.getId() : null);
        u.setBloodType((BloodType) bloodType.getSelectedItem());
        u.setComponent((Component) component.getSelectedItem());
        u.setVolumeMl((Integer) volume.getValue());
        u.setCollectedOn(collected.getDate());
        u.setExpiresOn(expires.getDate());
        u.setStatus((UnitStatus) status.getSelectedItem());
        u.setNotes(notes.getText());
        return u;
    }

    @Override
    protected BloodUnit persist(BloodUnit u) {
        return service.saveUnit(u);
    }

    @Override
    protected void remove(BloodUnit u) {
        service.deleteUnit(u);
    }
}
