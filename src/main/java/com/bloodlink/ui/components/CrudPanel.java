package com.bloodlink.ui.components;

import com.bloodlink.model.Entity;
import com.bloodlink.service.Session;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;

/**
 * Template for master/detail CRUD screens: a searchable table on the left and an edit form on the
 * right with New / Save / Delete. Subclasses only describe columns, the form and persistence,
 * and call {@link #initialize()} at the end of their constructor.
 */
public abstract class CrudPanel<T extends Entity> extends WorkAreaPanel {

    protected final ListTableModel<T> model = new ListTableModel<>();
    protected DataTable<T> table;
    protected final FormPanel form = new FormPanel();
    protected final JButton newButton = UiTheme.secondaryButton("New");
    protected final JButton saveButton = UiTheme.primaryButton("Save");
    protected final JButton deleteButton = UiTheme.button("Delete", UiTheme.DANGER);
    protected final JPanel extraActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JLabel formMode = new JLabel();
    private final JTextField search = new JTextField(18);
    private final JLabel count = new JLabel();
    private final String entityName;
    private boolean adjusting;

    protected CrudPanel(Session session, String title, String subtitle, String entityName) {
        super(session, title, subtitle);
        this.entityName = entityName;
    }

    /**
     * Builds the screen. Subclasses must call this at the end of their constructor, after their
     * own fields have been initialised (hooks are not called from the super constructor).
     */
    protected final void initialize() {
        defineColumns(model);
        table = new DataTable<>(model);
        buildForm(form);
        form.fill();

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !adjusting) {
                T selected = table.getSelected();
                if (selected != null) {
                    Ui.run(this, () -> fillForm(selected));
                    updateMode(selected);
                }
            }
        });
        newButton.addActionListener(e -> startNew());
        saveButton.addActionListener(e -> save());
        deleteButton.addActionListener(e -> delete());
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchBox.setOpaque(false);
        searchBox.add(new JLabel("Search:"));
        searchBox.add(search);
        toolbar.add(searchBox, BorderLayout.WEST);
        count.setForeground(UiTheme.MUTED);
        toolbar.add(count, BorderLayout.EAST);

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(toolbar, BorderLayout.NORTH);
        left.add(table.inScrollPane(), BorderLayout.CENTER);

        formMode.setFont(UiTheme.BODY_BOLD);
        formMode.setForeground(UiTheme.PRIMARY);
        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        buttons.add(newButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        extraActions.setOpaque(false);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(extraActions, BorderLayout.SOUTH);

        JPanel formHolder = new JPanel(new BorderLayout(0, 10));
        formHolder.setOpaque(false);
        formHolder.add(formMode, BorderLayout.NORTH);
        JScrollPane fs = new JScrollPane(form);
        fs.setBorder(BorderFactory.createEmptyBorder());
        fs.setViewportBorder(null);
        fs.getViewport().setOpaque(false);
        fs.setOpaque(false);
        formHolder.add(fs, BorderLayout.CENTER);
        formHolder.add(south, BorderLayout.SOUTH);
        Card formCard = new Card(entityName + " details", formHolder);
        formCard.setPreferredSize(new Dimension(400, 0));
        form.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        content.add(left, BorderLayout.CENTER);
        content.add(formCard, BorderLayout.EAST);
        setBody(content);
        updateMode(null);
    }

    // ------------------------------------------------------------------ subclass hooks

    protected abstract void defineColumns(ListTableModel<T> model);

    protected abstract void buildForm(FormPanel form);

    protected abstract List<T> loadRows();

    protected abstract void fillForm(T entity);

    protected abstract void clearForm();

    /** Builds an entity from the form; {@code existing} is null when creating. */
    protected abstract T readForm(T existing);

    protected abstract T persist(T entity);

    protected abstract void remove(T entity);

    protected String describe(T entity) {
        return entity.toString();
    }

    /** Called after rows are reloaded (e.g. to refresh combo boxes). */
    protected void afterReload() {
    }

    // ------------------------------------------------------------------ behaviour

    @Override
    protected void reload() {
        T selected = table.getSelected();
        adjusting = true;
        try {
            model.setRows(loadRows());
        } finally {
            adjusting = false;
        }
        afterReload();
        count.setText(model.getRowCount() + " record(s)");
        if (selected != null) {
            table.selectId(Entity::getId, selected.getId());
        }
        if (table.getSelected() == null) {
            startNew();
        }
    }

    protected T selected() {
        return table.getSelected();
    }

    protected void startNew() {
        adjusting = true;
        table.clearSelection();
        adjusting = false;
        Ui.run(this, this::clearForm);
        updateMode(null);
    }

    private void updateMode(T selected) {
        formMode.setText(selected == null ? "Creating a new " + entityName.toLowerCase()
                : "Editing " + describe(selected));
        deleteButton.setEnabled(selected != null);
    }

    private void save() {
        T current = table.getSelected();
        boolean creating = current == null;
        T[] saved = newHolder();
        boolean ok = Ui.run(this, () -> saved[0] = persist(readForm(current)));
        if (ok && saved[0] != null) {
            reload();
            table.selectId(Entity::getId, saved[0].getId());
            T now = table.getSelected();
            if (now != null) {
                Ui.run(this, () -> fillForm(now));
                updateMode(now);
            }
            Ui.info(this, entityName + (creating ? " created." : " updated."));
        }
    }

    private void delete() {
        T current = table.getSelected();
        if (current == null) {
            Ui.warn(this, "Select a " + entityName.toLowerCase() + " to delete.");
            return;
        }
        if (!Ui.confirm(this, "Delete " + describe(current) + "?" + deleteWarning(current))) {
            return;
        }
        if (Ui.run(this, () -> remove(current))) {
            reload();
            startNew();
            Ui.info(this, entityName + " deleted.");
        }
    }

    /** Extra text appended to the delete confirmation (e.g. cascade warnings). */
    protected String deleteWarning(T entity) {
        return "";
    }

    @SuppressWarnings("unchecked")
    private T[] newHolder() {
        return (T[]) new Entity[1];
    }

    private void applyFilter() {
        @SuppressWarnings("unchecked")
        TableRowSorter<ListTableModel<T>> sorter = (TableRowSorter<ListTableModel<T>>) table.getRowSorter();
        String text = search.getText().trim();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
        count.setText(table.getRowCount() + " of " + model.getRowCount() + " record(s)");
    }
}
