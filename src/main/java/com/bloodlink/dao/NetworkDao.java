package com.bloodlink.dao;

import com.bloodlink.model.Network;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class NetworkDao extends BaseDao<Network> {

    @Override
    protected Network mapRow(ResultSet rs) throws SQLException {
        Network n = new Network(rs.getString("name"), rs.getString("city"));
        n.setId(rs.getInt("id"));
        return n;
    }

    @Override
    public Network create(Network n) {
        n.setId(insert("INSERT INTO network (name, city) VALUES (?, ?)", n.getName(), n.getCity()));
        return n;
    }

    @Override
    public Optional<Network> findById(int id) {
        return queryOne("SELECT * FROM network WHERE id = ?", id);
    }

    @Override
    public List<Network> findAll() {
        return query("SELECT * FROM network ORDER BY name");
    }

    @Override
    public void update(Network n) {
        requireRowsAffected(executeUpdate("UPDATE network SET name = ?, city = ? WHERE id = ?",
                n.getName(), n.getCity(), n.getId()), "Network");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM network WHERE id = ?", id), "Network");
    }

    public boolean nameExists(String name, int excludeId) {
        return queryInt("SELECT COUNT(*) FROM network WHERE LOWER(name) = LOWER(?) AND id <> ?", name, excludeId) > 0;
    }

    public int count() {
        return queryInt("SELECT COUNT(*) FROM network");
    }
}
