package com.bloodlink.ui.components;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;

/** Read-only table model backed by a list of domain objects and column extractor functions. */
public class ListTableModel<T> extends AbstractTableModel {

    public record Column<T>(String name, Function<T, Object> value) {
    }

    private final List<Column<T>> columns = new ArrayList<>();
    private List<T> rows = new ArrayList<>();

    public ListTableModel<T> column(String name, Function<T, Object> value) {
        columns.add(new Column<>(name, value));
        return this;
    }

    public void setRows(List<T> newRows) {
        rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public List<T> getRows() {
        return rows;
    }

    public T getRow(int modelIndex) {
        return modelIndex >= 0 && modelIndex < rows.size() ? rows.get(modelIndex) : null;
    }

    public int indexOfId(java.util.function.ToIntFunction<T> idOf, int id) {
        for (int i = 0; i < rows.size(); i++) {
            if (idOf.applyAsInt(rows.get(i)) == id) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name();
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        for (T row : rows) {
            Object v = columns.get(columnIndex).value().apply(row);
            if (v != null) {
                return v instanceof Comparable && !(v instanceof Boolean) ? v.getClass() : Object.class;
            }
        }
        return Object.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).value().apply(rows.get(rowIndex));
    }
}
