package com.bloodlink.ui.components;

import com.bloodlink.model.workqueue.WorkRequest;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Read-only view of every field of the selected work request, including its audit trail. */
public class RequestDetailsPanel extends Card {

    private final JTextArea text = new JTextArea();

    public RequestDetailsPanel() {
        super("Request details", null);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UiTheme.BODY);
        text.setForeground(UiTheme.TEXT);
        text.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        JScrollPane sp = new JScrollPane(text);
        sp.setBorder(null);
        sp.setPreferredSize(new Dimension(320, 200));
        add(sp, BorderLayout.CENTER);
        display(null);
    }

    public void display(WorkRequest r) {
        if (r == null) {
            text.setText("Select a request to see its details.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        line(sb, "Request", r.getType() + " #" + r.getId());
        line(sb, "Status", String.valueOf(r.getStatus()));
        line(sb, "Route", r.getRoute());
        line(sb, "From", r.getFromOrgName() + " — " + r.getFromEnterpriseName());
        line(sb, "To", r.getToOrgName() + " — " + r.getToEnterpriseName());
        line(sb, "Patient", r.getPatientName());
        line(sb, "Blood", r.getSummary());
        line(sb, "Urgency", String.valueOf(r.getUrgency()));
        line(sb, "Sent by", r.getSenderName());
        line(sb, "Handled by", r.getReceiverName());
        line(sb, "Created", Fmt.dateTime(r.getCreatedAt()));
        line(sb, "Last update", Fmt.dateTime(r.getUpdatedAt()));
        line(sb, "Resolved", Fmt.dateTime(r.getResolvedAt()));
        line(sb, "Parent request", r.getParentId() == null ? null : "#" + r.getParentId());
        sb.append("\nMessage:\n").append(Fmt.text(r.getMessage()).isEmpty() ? "—" : r.getMessage()).append('\n');
        sb.append("\nResult / progress:\n").append(Fmt.text(r.getResult()).isEmpty() ? "—" : r.getResult());
        text.setText(sb.toString());
        text.setCaretPosition(0);
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank() && !"null".equals(value)) {
            sb.append(label).append(": ").append(value).append('\n');
        }
    }
}
