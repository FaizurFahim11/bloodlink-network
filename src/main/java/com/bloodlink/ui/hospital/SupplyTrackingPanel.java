package com.bloodlink.ui.hospital;

import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.service.Session;
import com.bloodlink.service.WorkflowService;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.RequestQueuePanel;
import com.bloodlink.ui.components.UiTheme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Hospital admin: tracks supply orders sent to blood banks and confirms incoming deliveries
 * (confirmation completes the whole chain and fulfils the doctor's request).
 */
public class SupplyTrackingPanel extends RequestQueuePanel {

    private final WorkflowService workflow = new WorkflowService();
    private final JButton confirm = UiTheme.button("Confirm Delivery Received", UiTheme.SUCCESS);

    public SupplyTrackingPanel(Session session) {
        super(session, "Orders & Deliveries",
                "Supply orders sent to blood banks and the deliveries coming back to " + session.getEnterpriseName());
        initialize("Supply orders and deliveries");
    }

    @Override
    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId).column("Type", WorkRequest::getType)
                .column("Patient", r -> Fmt.text(r.getPatientName())).column("Request", WorkRequest::getSummary)
                .column("Blood bank", r -> r.getType() == RequestType.BLOOD_SUPPLY_REQUEST
                        ? r.getToEnterpriseName() : r.getFromEnterpriseName())
                .column("Status", WorkRequest::getStatus).column("Updated", r -> Fmt.dateTime(r.getUpdatedAt()));
    }

    @Override
    protected List<WorkRequest> loadRequests() {
        List<WorkRequest> all = new ArrayList<>(workflow.outgoing(session, RequestType.BLOOD_SUPPLY_REQUEST));
        all.addAll(workflow.incoming(session, RequestType.BLOOD_DELIVERY_REQUEST));
        all.sort(Comparator.comparing(WorkRequest::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return all;
    }

    @Override
    protected void addActions(JPanel bar) {
        confirm.addActionListener(e -> {
            WorkRequest r = table.getSelected();
            if (r != null) {
                act(() -> workflow.confirmDelivery(session, r),
                        "Delivery confirmed. The doctor's request is now fulfilled.");
            }
        });
        bar.add(confirm);
    }

    @Override
    protected void updateActions(WorkRequest r) {
        confirm.setEnabled(r != null && r.getType() == RequestType.BLOOD_DELIVERY_REQUEST
                && r.getStatus() == RequestStatus.IN_TRANSIT);
    }
}
