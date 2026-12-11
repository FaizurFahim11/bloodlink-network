package com.bloodlink.ui.components;

import com.bloodlink.db.DataAccessException;
import com.bloodlink.util.ValidationException;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Dialog helpers and a safe action runner so no exception ever escapes to the user as a crash. */
public final class Ui {

    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private Ui() {
    }

    /** Runs an action and reports problems in a dialog. Returns true when the action succeeded. */
    public static boolean run(Component parent, Action action) {
        try {
            action.run();
            return true;
        } catch (ValidationException e) {
            warn(parent, e.getMessage());
        } catch (DataAccessException e) {
            error(parent, "A database problem occurred.\n\n" + e.getMessage()
                    + "\n\nCheck that the database is running: double-click start-database.bat"
                    + " (Windows) or run sh run.sh --db-only (macOS / Linux).");
        } catch (IllegalStateException | IllegalArgumentException e) {
            warn(parent, e.getMessage());
        } catch (Exception e) {
            error(parent, "Unexpected problem: " + e.getMessage());
        }
        return false;
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "BloodLink", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Asks for free text. Returns null when cancelled; blank text is returned as "". */
    public static String prompt(Component parent, String title, String message, String initial) {
        JTextArea area = new JTextArea(initial == null ? "" : initial, 4, 36);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(420, 100));
        int choice = JOptionPane.showConfirmDialog(parent, new Object[] {message, scroll}, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return choice == JOptionPane.OK_OPTION ? area.getText().trim() : null;
    }
}
