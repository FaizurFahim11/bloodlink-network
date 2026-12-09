package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.bloodbank.BloodBankDashboardPanel;
import com.bloodlink.ui.bloodbank.DonorPanel;
import com.bloodlink.ui.bloodbank.InventoryPanel;
import com.bloodlink.ui.bloodbank.SupplyRequestPanel;
import com.bloodlink.ui.sysadmin.UserAccountPanel;
import java.util.List;

/** Blood bank administrator: handles hospital orders, inventory, donors and lab staff. */
public class BloodBankAdminRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.BLOOD_BANK_ADMIN;
    }

    @Override
    protected List<NavItem> workAreas(Session s) {
        return List.of(
                new NavItem("Dashboard", () -> new BloodBankDashboardPanel(s)),
                new NavItem("Hospital Orders", () -> new SupplyRequestPanel(s)),
                new NavItem("Blood Inventory", () -> new InventoryPanel(s)),
                new NavItem("Donors", () -> new DonorPanel(s)),
                new NavItem("Staff Accounts", () -> new UserAccountPanel(s, s.getEnterpriseId())));
    }
}
