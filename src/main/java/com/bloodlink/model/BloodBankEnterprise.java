package com.bloodlink.model;

/** Blood bank: collects, screens, crossmatches and dispatches blood products. */
public class BloodBankEnterprise extends Enterprise {

    @Override
    public EnterpriseType getType() {
        return EnterpriseType.BLOOD_BANK;
    }

    @Override
    public String getMission() {
        return "Manages donors and inventory, screens and crossmatches units and dispatches them to hospitals.";
    }
}
