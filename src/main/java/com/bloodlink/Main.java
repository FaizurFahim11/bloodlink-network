package com.bloodlink;

import com.bloodlink.db.DataSeeder;
import com.bloodlink.db.Database;
import com.bloodlink.db.SchemaInitializer;
import com.bloodlink.ui.LoginFrame;
import com.bloodlink.ui.components.UiTheme;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Entry point: prepares the MySQL schema, loads demo data on first run and opens the login window. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            if (initialiseDatabase()) {
                new LoginFrame().setVisible(true);
            } else {
                System.exit(1);
            }
        });
    }

    /** Connects to MySQL (offering retries), creates the tables and seeds demo data. */
    static boolean initialiseDatabase() {
        while (true) {
            try {
                if (!Database.ping()) {
                    throw new IllegalStateException("Cannot connect to " + Database.describeTarget());
                }
                SchemaInitializer.createSchema();
                new DataSeeder().seedIfEmpty();
                return true;
            } catch (RuntimeException e) {
                int choice = JOptionPane.showOptionDialog(null,
                        "BloodLink could not reach its MySQL database.\n\n" + e.getMessage()
                                + "\n\nStart the database, then press Retry:"
                                + "\n  Windows:  double-click start-database.bat in the project folder"
                                + "\n  macOS / Linux:  sh run.sh --db-only"
                                + "\n  (or: docker compose up -d)",
                        "Database unavailable", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE, null,
                        new Object[] {"Retry", "Exit"}, "Retry");
                if (choice != 0) {
                    return false;
                }
            }
        }
    }
}
