package com.bloodlink.ui.lab;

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
import javax.swing.JButton;
import javax.swing.JPanel;

/** Lab technician: pick up crossmatch requests, select compatible units and report the result. */
public class CrossmatchQueuePanel extends RequestQueuePanel {

    private final WorkflowService workflow = new WorkflowService();
    private final JButton start = UiTheme.button("Start Testing", UiTheme.INFO);
    private final JButton complete = UiTheme.button("Select Units & Complete", UiTheme.SUCCESS);
    private final JButton fail = UiTheme.button("Report Failure", UiTheme.DANGER);

    public CrossmatchQueuePanel(Session session) {
        super(session, "Crossmatch Queue", "Compatibility testing requested by Blood Bank Operations");
        initialize("Crossmatch requests");
    }

    @Override
    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId).column("For hospital order", r -> "#" + r.getParentId())
                .column("Recipient", WorkRequest::getBloodType).column("Request", WorkRequest::getSummary)
                .column("Urgency", WorkRequest::getUrgency).column("Status", WorkRequest::getStatus)
                .column("Technician", r -> Fmt.text(r.getReceiverName()))
                .column("Created", r -> Fmt.dateTime(r.getCreatedAt()));
    }

    @Override
    protected List<WorkRequest> loadRequests() {
        return workflow.incoming(session, RequestType.CROSSMATCH_TEST_REQUEST);
    }

    @Override
    protected void addActions(JPanel bar) {
        start.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r != null) {
                act(() -> workflow.startCrossmatch(session, r), null);
            }
        });
        complete.addActionListener(e -> completeSelected());
        fail.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r == null) {
                return;
            }
            String reason = Ui.prompt(this, "Report failure for #" + r.getId(),
                    "Why could the crossmatch not be completed?", "Insufficient compatible units in stock.");
            if (reason != null) {
                act(() -> workflow.failCrossmatch(session, r, reason), "Failure reported to Blood Bank Operations.");
            }
        });
        bar.add(start);
        bar.add(complete);
        bar.add(fail);
    }

    private void completeSelected() {
        WorkRequest r = table.getSelected();
        if (r == null) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<BloodUnit>[] candidates = new List[1];
        if (!Ui.run(this, () -> candidates[0] = workflow.compatibleUnits(session, r))) {
            return;
        }
        if (candidates[0].size() < r.getUnitsRequested()) {
            Ui.warn(this, "Only " + candidates[0].size() + " compatible unit(s) are available but "
                    + r.getUnitsRequested() + " are needed.\nUse 'Report Failure' or screen quarantined units first.");
            return;
        }
        UnitSelectionDialog.Result result = UnitSelectionDialog.show(this, r, candidates[0]);
        if (result != null) {
            act(() -> workflow.completeCrossmatch(session, r, result.units(), result.note()),
                    "Crossmatch completed. Units are reserved and ready to dispatch.");
        }
    }

    @Override
    protected void updateActions(WorkRequest r) {
        RequestStatus s = r == null ? null : r.getStatus();
        boolean mine = r != null && r.getReceiverId() != null && r.getReceiverId() == session.getUserId();
        start.setEnabled(s == RequestStatus.PENDING);
        complete.setEnabled(s == RequestStatus.IN_PROGRESS && mine);
        fail.setEnabled(s == RequestStatus.IN_PROGRESS && mine);
    }
}
