package com.bloodlink.dao;

import com.bloodlink.model.EnterpriseType;
import com.bloodlink.model.Organization;
import com.bloodlink.model.OrganizationType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class OrganizationDao extends BaseDao<Organization> {

    private static final String SELECT = "SELECT o.*, e.name AS enterprise_name, e.type AS enterprise_type "
            + "FROM organization o JOIN enterprise e ON e.id = o.enterprise_id ";

    @Override
    protected Organization mapRow(ResultSet rs) throws SQLException {
        Organization o = new Organization(rs.getInt("enterprise_id"), rs.getString("name"),
                getEnum(rs, "type", OrganizationType.class));
        o.setId(rs.getInt("id"));
        o.setEnterpriseName(rs.getString("enterprise_name"));
        o.setEnterpriseType(getEnum(rs, "enterprise_type", EnterpriseType.class));
        return o;
    }

    @Override
    public Organization create(Organization o) {
        o.setId(insert("INSERT INTO organization (enterprise_id, name, type) VALUES (?, ?, ?)",
                o.getEnterpriseId(), o.getName(), o.getType()));
        return o;
    }

    @Override
    public Optional<Organization> findById(int id) {
        return queryOne(SELECT + "WHERE o.id = ?", id);
    }

    @Override
    public List<Organization> findAll() {
        return query(SELECT + "ORDER BY e.name, o.name");
    }

    public List<Organization> findByEnterprise(int enterpriseId) {
        return query(SELECT + "WHERE o.enterprise_id = ? ORDER BY o.name", enterpriseId);
    }

    public Optional<Organization> findByEnterpriseAndType(int enterpriseId, OrganizationType type) {
        return queryOne(SELECT + "WHERE o.enterprise_id = ? AND o.type = ? ORDER BY o.id", enterpriseId, type);
    }

    @Override
    public void update(Organization o) {
        requireRowsAffected(executeUpdate("UPDATE organization SET name = ? WHERE id = ?", o.getName(), o.getId()),
                "Organization");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM organization WHERE id = ?", id), "Organization");
    }
}
