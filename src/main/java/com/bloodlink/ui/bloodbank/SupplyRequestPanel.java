package com.bloodlink.ui.bloodbank;

import com.bloodlink.model.BloodUnit;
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
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Blood bank admin: incoming supply orders from hospitals. Accept (sends a crossmatch request to the
 * lab), dispatch once the lab has reserved units, or reject.
 */
public class SupplyRequestPanel extends RequestQueuePanel {

    private final WorkflowService workflow = new WorkflowService();
    private final JButton toLab = UiTheme.button("Accept & Send to Lab", UiTheme.INFO);
    private final JButton dispatch = UiTheme.button("Dispatch to Hospital", UiTheme.SUCCESS);
    private final JButton reject = UiTheme.button("Reject", UiTheme.DANGER);

    public SupplyRequestPanel(Session session) {
        super(session, "Hospital Orders", "Supply requests from hospitals in the network");
        initialize("Incoming supply requests");
    }

    @Override
    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId).column("Hospital", WorkRequest::getFromEnterpriseName)
                .column("Patient", r -> Fmt.text(r.getPatientName())).column("Request", WorkRequest::getSummary)
                .column("Urgency", WorkRequest::getUrgency).column("Status", WorkRequest::getStatus)
                .column("Received", r -> Fmt.dateTime(r.getCreatedAt()));
    }

    @Override
    protected List<WorkRequest> loadRequests() {
        return workflow.incoming(session, RequestType.BLOOD_SUPPLY_REQUEST);
    }

    @Override
    protected void addActions(JPanel bar) {
        toLab.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r == null) {
                return;
            }
            String note = Ui.prompt(this, "Send request #" + r.getId() + " to the laboratory",
                    "Instructions for the lab (optional):", "");
            if (note != null) {
                act(() -> workflow.acceptAndSendToLab(session, r, note),
                        "Crossmatch request sent to the Testing Laboratory.");
            }
        });
        dispatch.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r == null) {
                return;
            }
            String[] units = new String[1];
            if (!Ui.run(this, () -> units[0] = workflow.unitsAllocatedTo(r).stream().map(BloodUnit::getUnitCode)
                    .collect(Collectors.joining(", ")))) {
                return;
            }
            String note = Ui.prompt(this, "Dispatch request #" + r.getId(),
                    "Units " + units[0] + " will be shipped to " + r.getFromEnterpriseName()
                            + ".\nCourier / transport note (optional):", "");
            if (note != null) {
                act(() -> workflow.dispatch(session, r, note), "Units dispatched. The hospital has been notified.");
            }
        });
        reject.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r == null) {
                return;
            }
            String reason = Ui.prompt(this, "Reject request #" + r.getId(), "Reason shown to the hospital:", "");
            if (reason != null) {
                act(() -> workflow.rejectSupplyRequest(session, r, reason), "Supply request rejected.");
            }
        });
        bar.add(toLab);
        bar.add(dispatch);
        bar.add(reject);
    }

    @Override
    protected void updateActions(WorkRequest r) {
        RequestStatus s = r == null ? null : r.getStatus();
        toLab.setEnabled(s == RequestStatus.PENDING || s == RequestStatus.ACCEPTED);
        dispatch.setEnabled(s == RequestStatus.READY);
        reject.setEnabled(s == RequestStatus.PENDING || s == RequestStatus.ACCEPTED || s == RequestStatus.READY);
    }
}
