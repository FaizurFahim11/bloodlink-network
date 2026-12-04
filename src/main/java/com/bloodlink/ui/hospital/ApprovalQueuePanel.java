package com.bloodlink.ui.hospital;

import com.bloodlink.model.Enterprise;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.service.Session;
import com.bloodlink.service.WorkflowService;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.RequestQueuePanel;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.util.ValidationException;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Hospital admin: approve doctors' requests (ordering from a blood bank) or reject them. */
public class ApprovalQueuePanel extends RequestQueuePanel {

    private final WorkflowService workflow = new WorkflowService();
    private final JButton approve = UiTheme.button("Approve & Order from Blood Bank", UiTheme.SUCCESS);
    private final JButton reject = UiTheme.button("Reject", UiTheme.DANGER);

    public ApprovalQueuePanel(Session session) {
        super(session, "Request Approvals", "Blood requests raised by doctors of " + session.getEnterpriseName());
        initialize("Requests from doctors");
    }

    @Override
    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId).column("Patient", r -> Fmt.text(r.getPatientName()))
                .column("Request", WorkRequest::getSummary).column("Urgency", WorkRequest::getUrgency)
                .column("Doctor", r -> Fmt.text(r.getSenderName())).column("Status", WorkRequest::getStatus)
                .column("Created", r -> Fmt.dateTime(r.getCreatedAt()));
    }

    @Override
    protected List<WorkRequest> loadRequests() {
        return workflow.incoming(session, RequestType.PATIENT_BLOOD_REQUEST);
    }

    @Override
    protected void addActions(JPanel bar) {
        approve.addActionListener(e -> approveSelected());
        reject.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r == null) {
                return;
            }
            String reason = Ui.prompt(this, "Reject request #" + r.getId(), "Reason shown to the doctor:", "");
            if (reason != null) {
                act(() -> workflow.rejectPatientRequest(session, r, reason), "Request rejected.");
            }
        });
        bar.add(approve);
        bar.add(reject);
    }

    private void approveSelected() {
        WorkRequest r = table.getSelected();
        if (r == null) {
            return;
        }
        List<Enterprise> banks = workflow.bloodBanksFor(session);
        if (banks.isEmpty()) {
            Ui.warn(this, "There is no blood bank in your network yet. Ask the system administrator to add one.");
            return;
        }
        JComboBox<Enterprise> bank = new JComboBox<>(banks.toArray(new Enterprise[0]));
        JTextArea note = new JTextArea(3, 30);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(note);
        sp.setPreferredSize(new Dimension(380, 70));
        int choice = JOptionPane.showConfirmDialog(this, new Object[] {
            "Order " + r.getSummary() + " (" + r.getUrgency() + ") for " + r.getPatientName() + " from:", bank,
            "Note to the blood bank (optional):", sp}, "Approve request #" + r.getId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice == JOptionPane.OK_OPTION) {
            act(() -> {
                Enterprise selected = (Enterprise) bank.getSelectedItem();
                if (selected == null) {
                    throw new ValidationException("Please select a blood bank.");
                }
                workflow.approveAndForward(session, r, selected, note.getText());
            }, "Approved. A supply request was sent to the blood bank.");
        }
    }

    @Override
    protected void updateActions(WorkRequest r) {
        boolean pending = r != null && r.getStatus() == RequestStatus.PENDING;
        approve.setEnabled(pending);
        reject.setEnabled(pending);
    }
}
