package com.bloodlink.model;

/** A department inside an enterprise; work requests are routed between organizations. */
public class Organization extends Entity {

    private int enterpriseId;
    private String enterpriseName;
    private EnterpriseType enterpriseType;
    private String name;
    private OrganizationType type;

    public Organization() {
    }

    public Organization(int enterpriseId, String name, OrganizationType type) {
        this.enterpriseId = enterpriseId;
        this.name = name;
        this.type = type;
    }

    public int getEnterpriseId() {
        return enterpriseId;
    }

    public void setEnterpriseId(int enterpriseId) {
        this.enterpriseId = enterpriseId;
    }

    public String getEnterpriseName() {
        return enterpriseName;
    }

    public void setEnterpriseName(String enterpriseName) {
        this.enterpriseName = enterpriseName;
    }

    public EnterpriseType getEnterpriseType() {
        return enterpriseType;
    }

    public void setEnterpriseType(EnterpriseType enterpriseType) {
        this.enterpriseType = enterpriseType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public OrganizationType getType() {
        return type;
    }

    public void setType(OrganizationType type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return name;
    }
}
