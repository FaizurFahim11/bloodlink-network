package com.bloodlink.ui.components;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

/** Spinner-based date field (yyyy-MM-dd) that can never hold an unparsable value. */
public class DatePicker extends JSpinner {

    public DatePicker(LocalDate initial) {
        super(new SpinnerDateModel(toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        setEditor(new JSpinner.DateEditor(this, "yyyy-MM-dd"));
    }

    public LocalDate getDate() {
        Date d = (Date) getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public void setDate(LocalDate date) {
        setValue(toDate(date == null ? LocalDate.now() : date));
    }

    private static Date toDate(LocalDate d) {
        return Date.from((d == null ? LocalDate.now() : d).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
