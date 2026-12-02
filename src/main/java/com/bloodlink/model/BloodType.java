package com.bloodlink.model;

/** ABO/Rh blood groups with transfusion compatibility rules. */
public enum BloodType {
    A_POS("A+", "A", true),
    A_NEG("A-", "A", false),
    B_POS("B+", "B", true),
    B_NEG("B-", "B", false),
    AB_POS("AB+", "AB", true),
    AB_NEG("AB-", "AB", false),
    O_POS("O+", "", true),
    O_NEG("O-", "", false);

    private final String label;
    private final String antigens;
    private final boolean rhPositive;

    BloodType(String label, String antigens, boolean rhPositive) {
        this.label = label;
        this.antigens = antigens;
        this.rhPositive = rhPositive;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Whether a unit of {@code component} collected from this (donor) type can be given to a
     * recipient of {@code recipient} type.
     * Red cells / whole blood / platelets: donor ABO antigens must be a subset of the
     * recipient's, and Rh+ units only go to Rh+ recipients.
     * Plasma: reverse rule (recipient antigens must be a subset of the donor's), Rh ignored.
     */
    public boolean canDonateTo(BloodType recipient, Component component) {
        if (component == Component.PLASMA) {
            return containsAll(this.antigens, recipient.antigens);
        }
        boolean aboOk = containsAll(recipient.antigens, this.antigens);
        boolean rhOk = !this.rhPositive || recipient.rhPositive;
        return aboOk && rhOk;
    }

    private static boolean containsAll(String superset, String subset) {
        for (char c : subset.toCharArray()) {
            if (superset.indexOf(c) < 0) {
                return false;
            }
        }
        return true;
    }

    public static BloodType fromLabel(String label) {
        for (BloodType t : values()) {
            if (t.label.equalsIgnoreCase(label) || t.name().equalsIgnoreCase(label)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown blood type: " + label);
    }

    @Override
    public String toString() {
        return label;
    }
}
