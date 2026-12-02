package com.bloodlink.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;

/** Creates the BloodLink tables on start-up (idempotent: CREATE TABLE IF NOT EXISTS). */
public final class SchemaInitializer {

    private SchemaInitializer() {
    }

    public static void createSchema() {
        String script = readScript();
        Database.withConnection(connection -> {
            try (Statement st = connection.createStatement()) {
                for (String statement : script.split(";")) {
                    String sql = stripComments(statement).trim();
                    if (!sql.isEmpty()) {
                        st.execute(sql);
                    }
                }
            }
            return null;
        });
    }

    private static String stripComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\n")) {
            if (!line.trim().startsWith("--")) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private static String readScript() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new DataAccessException("schema.sql not found on classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Unable to read schema.sql", e);
        }
    }
}
