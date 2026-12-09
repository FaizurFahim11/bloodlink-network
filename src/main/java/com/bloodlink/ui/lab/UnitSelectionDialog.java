package com.bloodlink.ui.lab;

import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.ui.components.UiTheme;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Lets the lab technician tick the compatible units that passed the crossmatch. */
final class UnitSelectionDialog {

    record Result(List<BloodUnit> units, String note) {
    }

    private UnitSelectionDialog() {
    }

    /** Returns the chosen units, or null when cancelled. */
    static Result show(Component parent, WorkRequest test, List<BloodUnit> candidates) {
        String[] cols = {"Crossmatch OK", "Unit code", "Blood", "Component", "Expires", "Days left"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public Class<?> getColumnClass(int c) {
                return c == 0 ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }
        };
        for (int i = 0; i < candidates.size(); i++) {
            BloodUnit u = candidates.get(i);
            model.addRow(new Object[] {i < test.getUnitsRequested(), u.getUnitCode(), u.getBloodType().getLabel(),
                u.getComponent().getDisplayName(), u.getExpiresOn().toString(), String.valueOf(u.getDaysToExpiry())});
        }
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        JScrollPane sp = new JScrollPane(table);
        sp.setPreferredSize(new Dimension(620, 240));
        JLabel info = new JLabel("<html>Recipient <b>" + test.getBloodType() + "</b> needs <b>"
                + test.getUnitsRequested() + " x " + test.getComponent() + "</b>. Compatible available units are "
                + "listed with the same type first, then by earliest expiry (FEFO).<br>Tick exactly "
                + test.getUnitsRequested() + " unit(s) whose crossmatch was compatible.</html>");
        info.setForeground(UiTheme.TEXT);
        JTextField note = new JTextField();
        JPanel notePanel = new JPanel(new java.awt.BorderLayout(8, 0));
        notePanel.add(new JLabel("Lab note (optional):"), java.awt.BorderLayout.WEST);
        notePanel.add(note);
        int choice = JOptionPane.showConfirmDialog(parent, new Object[] {info, sp, notePanel},
                "Complete crossmatch #" + test.getId(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return null;
        }
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        List<BloodUnit> chosen = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            if (Boolean.TRUE.equals(model.getValueAt(i, 0))) {
                chosen.add(candidates.get(i));
            }
        }
        return new Result(chosen, note.getText());
    }
}
