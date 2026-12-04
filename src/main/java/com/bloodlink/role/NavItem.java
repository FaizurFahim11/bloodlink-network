package com.bloodlink.role;

import com.bloodlink.ui.components.WorkAreaPanel;
import java.util.function.Supplier;

/** One entry of the sidebar menu: a label and a factory for the work area it opens. */
public record NavItem(String label, Supplier<WorkAreaPanel> factory) {
}
