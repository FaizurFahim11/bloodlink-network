package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.common.ProfilePanel;
import java.util.ArrayList;
import java.util.List;

/**
 * A role decides which work areas a user can open (polymorphism: each subclass builds its own menu).
 */
public abstract class Role {

    public abstract RoleType getType();

    /** Work areas specific to the role, in menu order. */
    protected abstract List<NavItem> workAreas(Session session);

    /** Full menu: the role's work areas followed by the shared profile screen. */
    public final List<NavItem> createMenu(Session session) {
        List<NavItem> items = new ArrayList<>(workAreas(session));
        items.add(new NavItem("My Profile", () -> new ProfilePanel(session)));
        return items;
    }

    public static Role forType(RoleType type) {
        return RoleFactory.create(type);
    }
}
