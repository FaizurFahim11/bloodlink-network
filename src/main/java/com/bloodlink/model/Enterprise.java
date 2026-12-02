package com.bloodlink.model;

import java.util.List;

/**
 * An enterprise participating in the network. Concrete subclasses define which
 * organizations they contain and what value they contribute to the ecosystem.
 */
public abstract class Enterprise extends Entity {

    private int networkId;
    private String networkName;
    private String name;
    private String address;
    private String phone;

    public abstract EnterpriseType getType();

    /** Short statement of the enterprise's contribution, shown in the UI and the presentation. */
    public abstract String getMission();

    public List<OrganizationType> getOrganizationTypes() {
        return getType().getOrganizationTypes();
    }

    /** Factory method: creates the right subclass for a stored type. */
    public static Enterprise create(EnterpriseType type) {
        return switch (type) {
            case HOSPITAL -> new HospitalEnterprise();
            case BLOOD_BANK -> new BloodBankEnterprise();
        };
    }

    public int getNetworkId() {
        return networkId;
    }

    public void setNetworkId(int networkId) {
        this.networkId = networkId;
    }

    public String getNetworkName() {
        return networkName;
    }

    public void setNetworkName(String networkName) {
        this.networkName = networkName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public String toString() {
        return name;
    }
}
