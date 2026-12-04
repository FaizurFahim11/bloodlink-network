package com.bloodlink.ui.components;

import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.service.Session;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Template for work-queue screens: a request table, a details card and action buttons that are
 * enabled according to the selected request's status.
 */
public abstract class RequestQueuePanel extends WorkAreaPanel {

    protected final ListTableModel<WorkRequest> model = new ListTableModel<>();
    protected DataTable<WorkRequest> table;
    protected final RequestDetailsPanel details = new RequestDetailsPanel();
    protected final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JCheckBox openOnly = new JCheckBox("Show open requests only", false);
    private final JLabel count = new JLabel();

    protected RequestQueuePanel(Session session, String title, String subtitle) {
        super(session, title, subtitle);
    }

    /** Must be called at the end of the subclass constructor. */
    protected final void initialize(String tableTitle) {
        defineColumns(model);
        table = new DataTable<>(model);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                details.display(table.getSelected());
                updateActions(table.getSelected());
            }
        });
        openOnly.setOpaque(false);
        openOnly.addActionListener(e -> refresh());
        actions.setOpaque(false);
        addActions(actions);
        JButton refresh = UiTheme.secondaryButton("Refresh");
        refresh.addActionListener(e -> refresh());
        actions.add(refresh);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(openOnly, BorderLayout.WEST);
        count.setForeground(UiTheme.MUTED);
        top.add(count, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(table.inScrollPane(), BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        Card tableCard = new Card(tableTitle, center);

        details.setPreferredSize(new Dimension(360, 0));
        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        JPanel north = buildHeaderExtras();
        if (north != null) {
            JPanel stack = new JPanel(new BorderLayout(0, 14));
            stack.setOpaque(false);
            stack.add(north, BorderLayout.NORTH);
            stack.add(tableCard, BorderLayout.CENTER);
            content.add(stack, BorderLayout.CENTER);
        } else {
            content.add(tableCard, BorderLayout.CENTER);
        }
        content.add(details, BorderLayout.EAST);
        setBody(content);
        updateActions(null);
    }

    protected void defineColumns(ListTableModel<WorkRequest> m) {
        m.column("#", WorkRequest::getId)
                .column("Patient", r -> Fmt.text(r.getPatientName()))
                .column("Request", WorkRequest::getSummary)
                .column("Urgency", WorkRequest::getUrgency)
                .column("Status", WorkRequest::getStatus)
                .column("From", r -> r.getFromEnterpriseName())
                .column("Created", r -> Fmt.dateTime(r.getCreatedAt()));
    }

    /** Optional component shown above the table (e.g. a KPI row). */
    protected JPanel buildHeaderExtras() {
        return null;
    }

    protected abstract List<WorkRequest> loadRequests();

    protected abstract void addActions(JPanel bar);

    /** Enable / disable action buttons for the selected request (null = none selected). */
    protected abstract void updateActions(WorkRequest selected);

    @Override
    protected void reload() {
        WorkRequest selected = table.getSelected();
        List<WorkRequest> rows = loadRequests();
        if (openOnly.isSelected()) {
            rows = rows.stream().filter(WorkRequest::isOpen).toList();
        }
        model.setRows(rows);
        count.setText(rows.size() + " request(s)");
        if (selected != null) {
            table.selectId(WorkRequest::getId, selected.getId());
        }
        details.display(table.getSelected());
        updateActions(table.getSelected());
        afterReload();
    }

    protected void afterReload() {
    }

    /** Runs a workflow action on the selected request and refreshes the queue on success. */
    protected void act(Ui.Action action, String successMessage) {
        if (Ui.run(this, action)) {
            refresh();
            if (successMessage != null) {
                Ui.info(this, successMessage);
            }
        }
    }

    protected WorkRequest requireSelection() {
        WorkRequest r = table.getSelected();
        if (r == null) {
            throw new com.bloodlink.util.ValidationException("Please select a request first.");
        }
        return r;
    }
}
