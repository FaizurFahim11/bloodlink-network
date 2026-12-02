package com.bloodlink.dao;

import com.bloodlink.model.Enterprise;
import com.bloodlink.model.EnterpriseType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class EnterpriseDao extends BaseDao<Enterprise> {

    private static final String SELECT = "SELECT e.*, n.name AS network_name FROM enterprise e "
            + "JOIN network n ON n.id = e.network_id ";

    @Override
    protected Enterprise mapRow(ResultSet rs) throws SQLException {
        Enterprise e = Enterprise.create(EnterpriseType.valueOf(rs.getString("type")));
        e.setId(rs.getInt("id"));
        e.setNetworkId(rs.getInt("network_id"));
        e.setNetworkName(rs.getString("network_name"));
        e.setName(rs.getString("name"));
        e.setAddress(rs.getString("address"));
        e.setPhone(rs.getString("phone"));
        return e;
    }

    @Override
    public Enterprise create(Enterprise e) {
        e.setId(insert("INSERT INTO enterprise (network_id, name, type, address, phone) VALUES (?, ?, ?, ?, ?)",
                e.getNetworkId(), e.getName(), e.getType(), e.getAddress(), e.getPhone()));
        return e;
    }

    @Override
    public Optional<Enterprise> findById(int id) {
        return queryOne(SELECT + "WHERE e.id = ?", id);
    }

    @Override
    public List<Enterprise> findAll() {
        return query(SELECT + "ORDER BY n.name, e.type, e.name");
    }

    public List<Enterprise> findByType(EnterpriseType type) {
        return query(SELECT + "WHERE e.type = ? ORDER BY e.name", type);
    }

    public List<Enterprise> findByNetworkAndType(int networkId, EnterpriseType type) {
        return query(SELECT + "WHERE e.network_id = ? AND e.type = ? ORDER BY e.name", networkId, type);
    }

    @Override
    public void update(Enterprise e) {
        requireRowsAffected(executeUpdate(
                "UPDATE enterprise SET network_id = ?, name = ?, address = ?, phone = ? WHERE id = ?",
                e.getNetworkId(), e.getName(), e.getAddress(), e.getPhone(), e.getId()), "Enterprise");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM enterprise WHERE id = ?", id), "Enterprise");
    }

    public boolean nameExists(String name, int excludeId) {
        return queryInt("SELECT COUNT(*) FROM enterprise WHERE LOWER(name) = LOWER(?) AND id <> ?", name, excludeId) > 0;
    }

    public Map<String, Integer> countByType() {
        return queryCounts("SELECT type, COUNT(*) FROM enterprise GROUP BY type ORDER BY type");
    }

    public int count() {
        return queryInt("SELECT COUNT(*) FROM enterprise");
    }
}
