package com.bloodlink.service;

import com.bloodlink.model.UserAccount;
import com.bloodlink.role.RoleType;

/** The authenticated user and their position in the network/enterprise/organization hierarchy. */
public final class Session {

    private final UserAccount user;

    public Session(UserAccount user) {
        this.user = user;
    }

    public UserAccount getUser() {
        return user;
    }

    public RoleType getRole() {
        return user.getRole();
    }

    public int getUserId() {
        return user.getId();
    }

    public int getOrganizationId() {
        if (user.getOrganizationId() == null) {
            throw new IllegalStateException("The system administrator does not belong to an organization.");
        }
        return user.getOrganizationId();
    }

    public int getEnterpriseId() {
        if (user.getEnterpriseId() == null) {
            throw new IllegalStateException("The system administrator does not belong to an enterprise.");
        }
        return user.getEnterpriseId();
    }

    public int getNetworkId() {
        if (user.getNetworkId() == null) {
            throw new IllegalStateException("The system administrator does not belong to a network.");
        }
        return user.getNetworkId();
    }

    public String getEnterpriseName() {
        return user.getEnterpriseName() == null ? "BloodLink Ecosystem" : user.getEnterpriseName();
    }
}
