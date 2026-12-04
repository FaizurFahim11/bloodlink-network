package com.bloodlink.ui.doctor;

import com.bloodlink.model.Component;
import com.bloodlink.model.Patient;
import com.bloodlink.model.Urgency;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.service.InventoryService;
import com.bloodlink.service.Session;
import com.bloodlink.service.WorkflowService;
import com.bloodlink.ui.components.Card;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.RequestQueuePanel;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.util.Validation;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;

/** Doctor: raise blood requests for patients and track them until the blood arrives. */
public class BloodRequestPanel extends RequestQueuePanel {

    private final WorkflowService workflow = new WorkflowService();
    private final InventoryService inventory = new InventoryService();
    private final JComboBox<Patient> patient = new JComboBox<>();
    private final JLabel bloodType = new JLabel("—");
    private final JComboBox<Component> component = new JComboBox<>(Component.values());
    private final JSpinner units = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
    private final JComboBox<Urgency> urgency = new JComboBox<>(Urgency.values());
    private final JTextArea notes = new JTextArea(2, 20);
    private final JButton cancel = UiTheme.button("Cancel Request", UiTheme.DANGER);

    public BloodRequestPanel(Session session) {
        super(session, "Blood Requests", "Request blood products for your patients and follow every step");
        component.setSelectedItem(Component.PACKED_RBC);
        patient.addActionListener(e -> {
            Patient p = (Patient) patient.getSelectedItem();
            bloodType.setText(p == null ? "—" : p.getBloodType().getLabel());
        });
        initialize("My requests");
    }

    @Override
    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId).column("Patient", r -> Fmt.text(r.getPatientName()))
                .column("Request", WorkRequest::getSummary).column("Urgency", WorkRequest::getUrgency)
                .column("Status", WorkRequest::getStatus).column("Created", r -> Fmt.dateTime(r.getCreatedAt()))
                .column("Latest update", r -> Fmt.text(r.getResult()));
    }

    @Override
    protected JPanel buildHeaderExtras() {
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        bloodType.setFont(UiTheme.BODY_BOLD);
        bloodType.setForeground(UiTheme.PRIMARY);
        JButton submit = UiTheme.primaryButton("Submit Request");
        submit.addActionListener(e -> submit());
        JScrollPane notesScroll = new JScrollPane(notes);
        notesScroll.setPreferredSize(new Dimension(200, 54));
        FormPanel left = new FormPanel().add("Patient", patient).add("Patient blood type", bloodType)
                .add("Component", component);
        FormPanel right = new FormPanel().add("Units", units).add("Urgency", urgency).add("Clinical notes", notesScroll);
        JPanel grid = new JPanel(new java.awt.GridLayout(1, 2, 24, 0));
        grid.setOpaque(false);
        grid.add(left);
        grid.add(right);
        JPanel submitRow = new JPanel(new BorderLayout());
        submitRow.setOpaque(false);
        JLabel hint = UiTheme.subtitle("The request goes to Hospital Administration for approval.");
        submitRow.add(hint, BorderLayout.WEST);
        submitRow.add(submit, BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(grid, BorderLayout.CENTER);
        body.add(submitRow, BorderLayout.SOUTH);
        return new Card("New blood request", body);
    }

    private void submit() {
        if (Ui.run(this, () -> {
            Patient p = Validation.selected((Patient) patient.getSelectedItem(), "a patient");
            WorkRequest r = workflow.submitPatientRequest(session, p, (Component) component.getSelectedItem(),
                    (Integer) units.getValue(), (Urgency) urgency.getSelectedItem(), notes.getText());
            notes.setText("");
            units.setValue(1);
            refresh();
            table.selectId(WorkRequest::getId, r.getId());
        })) {
            Ui.info(this, "Request submitted to Hospital Administration.");
        }
    }

    @Override
    protected List<WorkRequest> loadRequests() {
        return workflow.sentBy(session, RequestType.PATIENT_BLOOD_REQUEST);
    }

    @Override
    protected void afterReload() {
        Patient current = (Patient) patient.getSelectedItem();
        List<Patient> patients = inventory.listPatients(session.getEnterpriseId());
        patient.setModel(new DefaultComboBoxModel<>(patients.toArray(new Patient[0])));
        if (current != null) {
            for (Patient p : patients) {
                if (p.getId() == current.getId()) {
                    patient.setSelectedItem(p);
                }
            }
        }
        Patient p = (Patient) patient.getSelectedItem();
        bloodType.setText(p == null ? "Add a patient first" : p.getBloodType().getLabel());
    }

    @Override
    protected void addActions(JPanel bar) {
        cancel.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r != null && Ui.confirm(this, "Cancel request #" + r.getId() + "?")) {
                act(() -> workflow.cancelPatientRequest(session, r), "Request cancelled.");
            }
        });
        bar.add(cancel);
    }

    @Override
    protected void updateActions(WorkRequest r) {
        cancel.setEnabled(r != null && r.getStatus() == RequestStatus.PENDING);
    }
}
