package com.bloodlink.ui.components;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Display formatting helpers. */
public final class Fmt {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Fmt() {
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "" : t.format(DATE_TIME);
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.toString();
    }

    public static String text(String s) {
        return s == null ? "" : s;
    }
}
