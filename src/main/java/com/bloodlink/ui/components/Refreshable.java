package com.bloodlink.ui.components;

/** Implemented by screens that reload their data from the database when shown. */
public interface Refreshable {
    void refresh();
}
