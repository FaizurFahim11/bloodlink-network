package com.bloodlink.service;

import com.bloodlink.dao.EnterpriseDao;
import com.bloodlink.dao.NetworkDao;
import com.bloodlink.dao.OrganizationDao;
import com.bloodlink.dao.UserAccountDao;
import com.bloodlink.db.Database;
import com.bloodlink.model.Employee;
import com.bloodlink.model.Enterprise;
import com.bloodlink.model.Network;
import com.bloodlink.model.Organization;
import com.bloodlink.model.OrganizationType;
import com.bloodlink.model.UserAccount;
import com.bloodlink.role.RoleType;
import com.bloodlink.util.PasswordUtil;
import com.bloodlink.util.Validation;
import com.bloodlink.util.ValidationException;
import java.util.List;

/** Ecosystem administration: networks, enterprises (with their organizations) and user accounts. */
public class AdminService {

    private final NetworkDao networks = new NetworkDao();
    private final EnterpriseDao enterprises = new EnterpriseDao();
    private final OrganizationDao organizations = new OrganizationDao();
    private final UserAccountDao users = new UserAccountDao();

    // ---------------------------------------------------------------- networks

    public List<Network> listNetworks() {
        return networks.findAll();
    }

    public Network saveNetwork(Network n) {
        n.setName(Validation.maxLength(Validation.required(n.getName(), "Network name"), 100, "Network name"));
        n.setCity(Validation.maxLength(Validation.required(n.getCity(), "City"), 100, "City"));
        if (networks.nameExists(n.getName(), n.getId())) {
            throw new ValidationException("A network named '" + n.getName() + "' already exists.");
        }
        if (n.isNew()) {
            return networks.create(n);
        }
        networks.update(n);
        return n;
    }

    public void deleteNetwork(Network n) {
        networks.delete(n.getId());
    }

    // ---------------------------------------------------------------- enterprises

    public List<Enterprise> listEnterprises() {
        return enterprises.findAll();
    }

    /** Creates or updates an enterprise. New enterprises get their standard organizations automatically. */
    public Enterprise saveEnterprise(Enterprise e) {
        e.setName(Validation.maxLength(Validation.required(e.getName(), "Enterprise name"), 120, "Enterprise name"));
        e.setAddress(Validation.maxLength(e.getAddress() == null ? null : e.getAddress().trim(), 200, "Address"));
        e.setPhone(Validation.optionalPhone(e.getPhone()));
        if (e.getNetworkId() == 0) {
            throw new ValidationException("Please select a network.");
        }
        if (enterprises.nameExists(e.getName(), e.getId())) {
            throw new ValidationException("An enterprise named '" + e.getName() + "' already exists.");
        }
        if (!e.isNew()) {
            enterprises.update(e);
            return e;
        }
        return Database.inTransaction(c -> {
            enterprises.create(e);
            for (OrganizationType type : e.getOrganizationTypes()) {
                organizations.create(new Organization(e.getId(), type.getDefaultName(), type));
            }
            return e;
        });
    }

    public void deleteEnterprise(Enterprise e) {
        enterprises.delete(e.getId());
    }

    public List<Organization> listOrganizations(int enterpriseId) {
        return organizations.findByEnterprise(enterpriseId);
    }

    // ---------------------------------------------------------------- users

    public List<UserAccount> listUsers(Integer enterpriseId) {
        return enterpriseId == null ? users.findAll() : users.findByEnterprise(enterpriseId);
    }

    /**
     * Creates or updates an account. {@code plainPassword} is mandatory for new accounts and optional
     * on update (blank keeps the existing password).
     */
    public UserAccount saveUser(UserAccount u, String plainPassword, Session actor) {
        Employee emp = u.getEmployee();
        emp.setFirstName(Validation.name(emp.getFirstName(), "First name"));
        emp.setLastName(Validation.name(emp.getLastName(), "Last name"));
        emp.setEmail(Validation.optionalEmail(emp.getEmail()));
        emp.setPhone(Validation.optionalPhone(emp.getPhone()));
        u.setUsername(Validation.username(u.getUsername()));
        Validation.selected(u.getRole(), "a role");
        if (users.usernameExists(u.getUsername(), u.getId())) {
            throw new ValidationException("Username '" + u.getUsername() + "' is already taken.");
        }
        validateRolePlacement(u);
        if (actor.getRole() != RoleType.SYSTEM_ADMIN) {
            validateEnterpriseAdminScope(u, actor);
        }
        if (!u.isNew() && u.getId() == actor.getUserId()) {
            if (!u.isActive()) {
                throw new ValidationException("You cannot deactivate your own account.");
            }
            if (u.getRole() != actor.getRole()) {
                throw new ValidationException("You cannot change your own role.");
            }
        }
        if (u.isNew() || (plainPassword != null && !plainPassword.isEmpty())) {
            String pw = Validation.password(plainPassword);
            String salt = PasswordUtil.newSalt();
            u.setSalt(salt);
            u.setPasswordHash(PasswordUtil.hash(pw, salt));
        } else {
            UserAccount existing = users.findById(u.getId())
                    .orElseThrow(() -> new ValidationException("This account no longer exists."));
            u.setSalt(existing.getSalt());
            u.setPasswordHash(existing.getPasswordHash());
            if (existing.getRole() == RoleType.SYSTEM_ADMIN && u.getRole() != RoleType.SYSTEM_ADMIN) {
                ensureAnotherSystemAdmin(u.getId());
            }
        }
        if (u.isNew()) {
            return users.create(u);
        }
        users.update(u);
        return u;
    }

    public void deleteUser(UserAccount u, Session actor) {
        if (u.getId() == actor.getUserId()) {
            throw new ValidationException("You cannot delete the account you are signed in with.");
        }
        if (actor.getRole() != RoleType.SYSTEM_ADMIN) {
            validateEnterpriseAdminScope(u, actor);
        }
        if (u.getRole() == RoleType.SYSTEM_ADMIN) {
            ensureAnotherSystemAdmin(u.getId());
        }
        users.delete(u.getId());
    }

    private void ensureAnotherSystemAdmin(int excludedUserId) {
        long others = users.findAll().stream()
                .filter(x -> x.getRole() == RoleType.SYSTEM_ADMIN && x.getId() != excludedUserId && x.isActive())
                .count();
        if (others == 0) {
            throw new ValidationException("At least one active System Administrator must remain.");
        }
    }

    private void validateRolePlacement(UserAccount u) {
        if (u.getRole() == RoleType.SYSTEM_ADMIN) {
            u.setOrganizationId(null);
            return;
        }
        if (u.getOrganizationId() == null) {
            throw new ValidationException("Please select the organization this user works in.");
        }
        Organization org = organizations.findById(u.getOrganizationId())
                .orElseThrow(() -> new ValidationException("The selected organization no longer exists."));
        if (org.getType().getMemberRole() != u.getRole()) {
            throw new ValidationException("Role '" + u.getRole() + "' cannot be placed in organization '"
                    + org.getName() + "'. Expected role: " + org.getType().getMemberRole() + ".");
        }
    }

    /** Enterprise admins may only manage accounts inside their own enterprise and not other admins. */
    private void validateEnterpriseAdminScope(UserAccount u, Session actor) {
        if (!actor.getRole().isAdmin()) {
            throw new ValidationException("Only administrators can manage user accounts.");
        }
        Organization org = u.getOrganizationId() == null ? null
                : organizations.findById(u.getOrganizationId()).orElse(null);
        if (org == null || org.getEnterpriseId() != actor.getEnterpriseId()) {
            throw new ValidationException("You can only manage staff of " + actor.getEnterpriseName() + ".");
        }
        if (u.getRole() == RoleType.SYSTEM_ADMIN) {
            throw new ValidationException("You cannot create System Administrators.");
        }
    }
}
