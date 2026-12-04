package com.bloodlink.ui.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/** Styled, sortable, single-selection table bound to a {@link ListTableModel}. */
public class DataTable<T> extends JTable {

    private final ListTableModel<T> listModel;

    public DataTable(ListTableModel<T> model) {
        super(model);
        this.listModel = model;
        setRowHeight(28);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(false);
        setRowSorter(new TableRowSorter<>(model));
        setFillsViewportHeight(true);
        setShowHorizontalLines(true);
        setShowVerticalLines(false);
        setGridColor(UiTheme.BORDER);
        setSelectionBackground(new Color(0xFD, 0xE7, 0xE7));
        setSelectionForeground(UiTheme.TEXT);
        JTableHeader header = getTableHeader();
        header.setFont(UiTheme.BODY_BOLD);
        header.setReorderingAllowed(false);
        setDefaultRenderer(Object.class, new StatusAwareRenderer());
        setDefaultRenderer(Integer.class, new StatusAwareRenderer());
        setDefaultRenderer(String.class, new StatusAwareRenderer());
    }

    /** Returns the selected domain object, or null. */
    public T getSelected() {
        int view = getSelectedRow();
        return view < 0 ? null : listModel.getRow(convertRowIndexToModel(view));
    }

    public void setRows(java.util.List<T> rows) {
        listModel.setRows(rows);
    }

    /** Re-selects the row holding the given id after a refresh. */
    public void selectId(java.util.function.ToIntFunction<T> idOf, int id) {
        int model = listModel.indexOfId(idOf, id);
        if (model >= 0) {
            int view = convertRowIndexToView(model);
            if (view >= 0) {
                getSelectionModel().setSelectionInterval(view, view);
                scrollRectToVisible(getCellRect(view, 0, true));
            }
        }
    }

    public JScrollPane inScrollPane() {
        JScrollPane sp = new JScrollPane(this);
        sp.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    @Override
    public Class<?> getColumnClass(int column) {
        Class<?> c = super.getColumnClass(column);
        return Number.class.isAssignableFrom(c) ? Integer.class : c;
    }

    /** Colours workflow / inventory statuses so the state of each row is visible at a glance. */
    private static class StatusAwareRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            l.setHorizontalAlignment(value instanceof Number ? CENTER : LEFT);
            Color color = StatusColors.colorFor(value);
            if (color != null) {
                l.setForeground(color);
                l.setFont(l.getFont().deriveFont(Font.BOLD));
            } else {
                l.setForeground(UiTheme.TEXT);
                l.setFont(l.getFont().deriveFont(Font.PLAIN));
            }
            return l;
        }
    }
}
