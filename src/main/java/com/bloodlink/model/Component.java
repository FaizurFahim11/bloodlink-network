package com.bloodlink.model;

/** Blood components handled by the blood bank, with typical shelf life and volume. */
public enum Component {
    WHOLE_BLOOD("Whole Blood", 35, 450),
    PACKED_RBC("Packed Red Cells", 42, 300),
    PLATELETS("Platelets", 5, 250),
    PLASMA("Fresh Frozen Plasma", 365, 250);

    private final String displayName;
    private final int shelfLifeDays;
    private final int defaultVolumeMl;

    Component(String displayName, int shelfLifeDays, int defaultVolumeMl) {
        this.displayName = displayName;
        this.shelfLifeDays = shelfLifeDays;
        this.defaultVolumeMl = defaultVolumeMl;
    }

    public int getShelfLifeDays() {
        return shelfLifeDays;
    }

    public int getDefaultVolumeMl() {
        return defaultVolumeMl;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
