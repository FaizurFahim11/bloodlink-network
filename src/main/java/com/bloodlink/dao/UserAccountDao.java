package com.bloodlink.dao;

import com.bloodlink.db.Database;
import com.bloodlink.model.Employee;
import com.bloodlink.model.UserAccount;
import com.bloodlink.role.RoleType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Persists user accounts together with the owning employee record. */
public class UserAccountDao extends BaseDao<UserAccount> {

    private static final String SELECT = "SELECT u.*, emp.first_name, emp.last_name, emp.email, emp.phone, "
            + "o.name AS org_name, e.id AS ent_id, e.name AS ent_name, n.id AS net_id, n.name AS net_name "
            + "FROM user_account u JOIN employee emp ON emp.id = u.employee_id "
            + "LEFT JOIN organization o ON o.id = u.organization_id "
            + "LEFT JOIN enterprise e ON e.id = o.enterprise_id "
            + "LEFT JOIN network n ON n.id = e.network_id ";

    @Override
    protected UserAccount mapRow(ResultSet rs) throws SQLException {
        Employee emp = new Employee();
        emp.setId(rs.getInt("employee_id"));
        emp.setFirstName(rs.getString("first_name"));
        emp.setLastName(rs.getString("last_name"));
        emp.setEmail(rs.getString("email"));
        emp.setPhone(rs.getString("phone"));

        UserAccount u = new UserAccount();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setRole(getEnum(rs, "role", RoleType.class));
        u.setEmployee(emp);
        u.setOrganizationId(getNullableInt(rs, "organization_id"));
        u.setActive(rs.getBoolean("active"));
        u.setLastLogin(getDateTime(rs, "last_login"));
        u.setOrganizationName(rs.getString("org_name"));
        u.setEnterpriseId(getNullableInt(rs, "ent_id"));
        u.setEnterpriseName(rs.getString("ent_name"));
        u.setNetworkId(getNullableInt(rs, "net_id"));
        u.setNetworkName(rs.getString("net_name"));
        return u;
    }

    @Override
    public UserAccount create(UserAccount u) {
        return Database.inTransaction(c -> {
            Employee emp = u.getEmployee();
            emp.setId(insert("INSERT INTO employee (first_name, last_name, email, phone) VALUES (?, ?, ?, ?)",
                    emp.getFirstName(), emp.getLastName(), emp.getEmail(), emp.getPhone()));
            u.setId(insert("INSERT INTO user_account (username, password_hash, salt, role, employee_id, "
                            + "organization_id, active) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    u.getUsername(), u.getPasswordHash(), u.getSalt(), u.getRole(), emp.getId(),
                    u.getOrganizationId(), u.isActive()));
            return u;
        });
    }

    @Override
    public Optional<UserAccount> findById(int id) {
        return queryOne(SELECT + "WHERE u.id = ?", id);
    }

    public Optional<UserAccount> findByUsername(String username) {
        return queryOne(SELECT + "WHERE u.username = ?", username);
    }

    @Override
    public List<UserAccount> findAll() {
        return query(SELECT + "ORDER BY u.role, u.username");
    }

    public List<UserAccount> findByEnterprise(int enterpriseId) {
        return query(SELECT + "WHERE e.id = ? ORDER BY u.role, u.username", enterpriseId);
    }

    @Override
    public void update(UserAccount u) {
        Database.inTransaction(c -> {
            Employee emp = u.getEmployee();
            executeUpdate("UPDATE employee SET first_name = ?, last_name = ?, email = ?, phone = ? WHERE id = ?",
                    emp.getFirstName(), emp.getLastName(), emp.getEmail(), emp.getPhone(), emp.getId());
            requireRowsAffected(executeUpdate("UPDATE user_account SET username = ?, password_hash = ?, salt = ?, "
                            + "role = ?, organization_id = ?, active = ? WHERE id = ?",
                    u.getUsername(), u.getPasswordHash(), u.getSalt(), u.getRole(), u.getOrganizationId(),
                    u.isActive(), u.getId()), "User account");
            return null;
        });
    }

    public void updateLastLogin(int userId) {
        executeUpdate("UPDATE user_account SET last_login = CURRENT_TIMESTAMP WHERE id = ?", userId);
    }

    /** Deletes the account; the employee row is removed and cascades to the account. */
    @Override
    public void delete(int id) {
        Optional<UserAccount> existing = findById(id);
        if (existing.isEmpty()) {
            requireRowsAffected(0, "User account");
            return;
        }
        executeUpdate("DELETE FROM employee WHERE id = ?", existing.get().getEmployee().getId());
    }

    public boolean usernameExists(String username, int excludeId) {
        return queryInt("SELECT COUNT(*) FROM user_account WHERE LOWER(username) = LOWER(?) AND id <> ?",
                username, excludeId) > 0;
    }

    public int count() {
        return queryInt("SELECT COUNT(*) FROM user_account");
    }

    public int countByRole(RoleType role) {
        return queryInt("SELECT COUNT(*) FROM user_account WHERE role = ? AND active = TRUE", role);
    }

    public Map<String, Integer> countGroupedByRole() {
        return queryCounts("SELECT role, COUNT(*) FROM user_account GROUP BY role ORDER BY role");
    }
}
