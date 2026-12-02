package com.bloodlink.dao;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.UnitStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BloodUnitDao extends BaseDao<BloodUnit> {

    private static final String SELECT = "SELECT bu.*, CONCAT(d.first_name, ' ', d.last_name) AS donor_name "
            + "FROM blood_unit bu LEFT JOIN donor d ON d.id = bu.donor_id ";

    @Override
    protected BloodUnit mapRow(ResultSet rs) throws SQLException {
        BloodUnit u = new BloodUnit();
        u.setId(rs.getInt("id"));
        u.setEnterpriseId(rs.getInt("enterprise_id"));
        u.setUnitCode(rs.getString("unit_code"));
        u.setDonorId(getNullableInt(rs, "donor_id"));
        u.setDonorName(rs.getString("donor_name"));
        u.setBloodType(getEnum(rs, "blood_type", BloodType.class));
        u.setComponent(getEnum(rs, "component", Component.class));
        u.setVolumeMl(rs.getInt("volume_ml"));
        u.setCollectedOn(getDate(rs, "collected_on"));
        u.setExpiresOn(getDate(rs, "expires_on"));
        u.setStatus(getEnum(rs, "status", UnitStatus.class));
        u.setReservedForRequestId(getNullableInt(rs, "reserved_for_request_id"));
        u.setNotes(rs.getString("notes"));
        return u;
    }

    @Override
    public BloodUnit create(BloodUnit u) {
        u.setId(insert("INSERT INTO blood_unit (enterprise_id, unit_code, donor_id, blood_type, component, volume_ml, "
                        + "collected_on, expires_on, status, reserved_for_request_id, notes) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                u.getEnterpriseId(), u.getUnitCode(), u.getDonorId(), u.getBloodType(), u.getComponent(),
                u.getVolumeMl(), u.getCollectedOn(), u.getExpiresOn(), u.getStatus(), u.getReservedForRequestId(),
                u.getNotes()));
        return u;
    }

    @Override
    public Optional<BloodUnit> findById(int id) {
        return queryOne(SELECT + "WHERE bu.id = ?", id);
    }

    @Override
    public List<BloodUnit> findAll() {
        return query(SELECT + "ORDER BY bu.expires_on");
    }

    public List<BloodUnit> findByEnterprise(int enterpriseId) {
        return query(SELECT + "WHERE bu.enterprise_id = ? ORDER BY bu.status, bu.expires_on", enterpriseId);
    }

    public List<BloodUnit> findByEnterpriseAndStatus(int enterpriseId, UnitStatus status) {
        return query(SELECT + "WHERE bu.enterprise_id = ? AND bu.status = ? ORDER BY bu.expires_on",
                enterpriseId, status);
    }

    public List<BloodUnit> findReservedFor(int requestId) {
        return query(SELECT + "WHERE bu.reserved_for_request_id = ? ORDER BY bu.unit_code", requestId);
    }

    @Override
    public void update(BloodUnit u) {
        requireRowsAffected(executeUpdate("UPDATE blood_unit SET unit_code = ?, donor_id = ?, blood_type = ?, "
                        + "component = ?, volume_ml = ?, collected_on = ?, expires_on = ?, status = ?, "
                        + "reserved_for_request_id = ?, notes = ? WHERE id = ?",
                u.getUnitCode(), u.getDonorId(), u.getBloodType(), u.getComponent(), u.getVolumeMl(),
                u.getCollectedOn(), u.getExpiresOn(), u.getStatus(), u.getReservedForRequestId(), u.getNotes(),
                u.getId()), "Blood unit");
    }

    public void updateStatus(int unitId, UnitStatus status, Integer reservedFor, String notes) {
        requireRowsAffected(executeUpdate(
                "UPDATE blood_unit SET status = ?, reserved_for_request_id = ?, notes = COALESCE(?, notes) WHERE id = ?",
                status, reservedFor, notes, unitId), "Blood unit");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM blood_unit WHERE id = ?", id), "Blood unit");
    }

    public boolean unitCodeExists(String code, int excludeId) {
        return queryInt("SELECT COUNT(*) FROM blood_unit WHERE LOWER(unit_code) = LOWER(?) AND id <> ?",
                code, excludeId) > 0;
    }

    public String nextUnitCode() {
        String prefix = "BU-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        int next = queryInt("SELECT COALESCE(MAX(id), 0) FROM blood_unit") + 1;
        String code = prefix + String.format("%04d", next);
        while (unitCodeExists(code, 0)) {
            next++;
            code = prefix + String.format("%04d", next);
        }
        return code;
    }

    /** Non-expired available units per blood type for one blood bank. */
    public Map<String, Integer> countAvailableByBloodType(int enterpriseId) {
        return queryCounts("SELECT blood_type, COUNT(*) FROM blood_unit WHERE enterprise_id = ? "
                + "AND status = 'AVAILABLE' AND expires_on >= CURRENT_DATE GROUP BY blood_type", enterpriseId);
    }

    public Map<String, Integer> countByStatus(int enterpriseId) {
        return queryCounts("SELECT status, COUNT(*) FROM blood_unit WHERE enterprise_id = ? GROUP BY status",
                enterpriseId);
    }

    public Map<String, Integer> countAvailableByComponent(int enterpriseId) {
        return queryCounts("SELECT component, COUNT(*) FROM blood_unit WHERE enterprise_id = ? "
                + "AND status = 'AVAILABLE' AND expires_on >= CURRENT_DATE GROUP BY component", enterpriseId);
    }

    public int countExpiringWithin(int enterpriseId, int days) {
        return queryInt("SELECT COUNT(*) FROM blood_unit WHERE enterprise_id = ? AND status = 'AVAILABLE' "
                + "AND expires_on BETWEEN CURRENT_DATE AND DATE_ADD(CURRENT_DATE, INTERVAL ? DAY)", enterpriseId, days);
    }

    public int countTotalAvailable() {
        return queryInt("SELECT COUNT(*) FROM blood_unit WHERE status = 'AVAILABLE' AND expires_on >= CURRENT_DATE");
    }
}
