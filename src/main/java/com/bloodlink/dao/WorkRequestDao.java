package com.bloodlink.dao;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.Component;
import com.bloodlink.model.Urgency;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Single-table persistence of the WorkRequest class hierarchy (discriminator: request_type). */
public class WorkRequestDao extends BaseDao<WorkRequest> {

    private static final String SELECT = "SELECT wr.*, "
            + "CONCAT(se.first_name, ' ', se.last_name) AS sender_name, "
            + "CONCAT(re.first_name, ' ', re.last_name) AS receiver_name, "
            + "fo.name AS from_org_name, fe.id AS from_ent_id, fe.name AS from_ent_name, "
            + "tog.name AS to_org_name, te.id AS to_ent_id, te.name AS to_ent_name, "
            + "CONCAT(p.first_name, ' ', p.last_name) AS patient_name "
            + "FROM work_request wr "
            + "LEFT JOIN user_account su ON su.id = wr.sender_id LEFT JOIN employee se ON se.id = su.employee_id "
            + "LEFT JOIN user_account ru ON ru.id = wr.receiver_id LEFT JOIN employee re ON re.id = ru.employee_id "
            + "JOIN organization fo ON fo.id = wr.from_org_id JOIN enterprise fe ON fe.id = fo.enterprise_id "
            + "JOIN organization tog ON tog.id = wr.to_org_id JOIN enterprise te ON te.id = tog.enterprise_id "
            + "LEFT JOIN patient p ON p.id = wr.patient_id ";

    private static final String ORDER = " ORDER BY wr.created_at DESC, wr.id DESC";

    @Override
    protected WorkRequest mapRow(ResultSet rs) throws SQLException {
        RequestType type = RequestType.valueOf(rs.getString("request_type"));
        WorkRequest r = type.newInstance();
        r.setId(rs.getInt("id"));
        r.setStatus(getEnum(rs, "status", RequestStatus.class));
        r.setSenderId(getNullableInt(rs, "sender_id"));
        r.setReceiverId(getNullableInt(rs, "receiver_id"));
        r.setFromOrgId(rs.getInt("from_org_id"));
        r.setToOrgId(rs.getInt("to_org_id"));
        r.setParentId(getNullableInt(rs, "parent_id"));
        r.setPatientId(getNullableInt(rs, "patient_id"));
        r.setBloodType(getEnum(rs, "blood_type", BloodType.class));
        r.setComponent(getEnum(rs, "component", Component.class));
        r.setUnitsRequested(rs.getInt("units_requested"));
        r.setUrgency(getEnum(rs, "urgency", Urgency.class));
        r.setMessage(rs.getString("message"));
        r.setResult(rs.getString("result"));
        r.setCreatedAt(getDateTime(rs, "created_at"));
        r.setUpdatedAt(getDateTime(rs, "updated_at"));
        r.setResolvedAt(getDateTime(rs, "resolved_at"));
        r.setSenderName(rs.getString("sender_name"));
        r.setReceiverName(rs.getString("receiver_name"));
        r.setFromOrgName(rs.getString("from_org_name"));
        r.setFromEnterpriseId(rs.getInt("from_ent_id"));
        r.setFromEnterpriseName(rs.getString("from_ent_name"));
        r.setToOrgName(rs.getString("to_org_name"));
        r.setToEnterpriseId(rs.getInt("to_ent_id"));
        r.setToEnterpriseName(rs.getString("to_ent_name"));
        r.setPatientName(rs.getString("patient_name"));
        return r;
    }

    @Override
    public WorkRequest create(WorkRequest r) {
        r.setId(insert("INSERT INTO work_request (request_type, status, sender_id, receiver_id, from_org_id, "
                        + "to_org_id, parent_id, patient_id, blood_type, component, units_requested, urgency, "
                        + "message, result) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                r.getType(), r.getStatus(), r.getSenderId(), r.getReceiverId(), r.getFromOrgId(), r.getToOrgId(),
                r.getParentId(), r.getPatientId(), r.getBloodType(), r.getComponent(), r.getUnitsRequested(),
                r.getUrgency(), r.getMessage(), r.getResult()));
        return r;
    }

    @Override
    public Optional<WorkRequest> findById(int id) {
        return queryOne(SELECT + "WHERE wr.id = ?", id);
    }

    @Override
    public List<WorkRequest> findAll() {
        return query(SELECT + ORDER);
    }

    public List<WorkRequest> findByToOrg(int orgId, RequestType type) {
        return query(SELECT + "WHERE wr.to_org_id = ? AND wr.request_type = ?" + ORDER, orgId, type);
    }

    public List<WorkRequest> findByFromOrg(int orgId, RequestType type) {
        return query(SELECT + "WHERE wr.from_org_id = ? AND wr.request_type = ?" + ORDER, orgId, type);
    }

    public List<WorkRequest> findBySender(int userId, RequestType type) {
        return query(SELECT + "WHERE wr.sender_id = ? AND wr.request_type = ?" + ORDER, userId, type);
    }

    public List<WorkRequest> findChildren(int parentId, RequestType type) {
        return query(SELECT + "WHERE wr.parent_id = ? AND wr.request_type = ?" + ORDER, parentId, type);
    }

    /** All requests sent from or to the given enterprise. */
    public List<WorkRequest> findByEnterprise(int enterpriseId) {
        return query(SELECT + "WHERE fe.id = ? OR te.id = ?" + ORDER, enterpriseId, enterpriseId);
    }

    @Override
    public void update(WorkRequest r) {
        // Timestamps come from the database clock so created/updated/resolved are always consistent.
        requireRowsAffected(executeUpdate("UPDATE work_request SET status = ?, receiver_id = ?, message = ?, "
                        + "result = ?, units_requested = ?, urgency = ?, "
                        + "resolved_at = CASE WHEN ? THEN COALESCE(resolved_at, CURRENT_TIMESTAMP) ELSE NULL END "
                        + "WHERE id = ?",
                r.getStatus(), r.getReceiverId(), r.getMessage(), r.getResult(), r.getUnitsRequested(),
                r.getUrgency(), r.getStatus().isTerminal(), r.getId()), "Work request");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM work_request WHERE id = ?", id), "Work request");
    }

    public Map<String, Integer> countByStatus(Integer enterpriseId) {
        if (enterpriseId == null) {
            return queryCounts("SELECT status, COUNT(*) FROM work_request GROUP BY status ORDER BY status");
        }
        return queryCounts("SELECT wr.status, COUNT(*) FROM work_request wr "
                + "JOIN organization fo ON fo.id = wr.from_org_id JOIN organization tog ON tog.id = wr.to_org_id "
                + "WHERE fo.enterprise_id = ? OR tog.enterprise_id = ? GROUP BY wr.status ORDER BY wr.status",
                enterpriseId, enterpriseId);
    }

    public Map<String, Integer> countByType() {
        return queryCounts("SELECT request_type, COUNT(*) FROM work_request GROUP BY request_type ORDER BY request_type");
    }

    public int countOpenToOrg(int orgId, RequestType type) {
        return queryInt("SELECT COUNT(*) FROM work_request WHERE to_org_id = ? AND request_type = ? "
                + "AND status NOT IN ('RECEIVED','COMPLETED','FULFILLED','REJECTED','FAILED','CANCELLED')", orgId, type);
    }

    public int countOpenFromOrg(int orgId, RequestType type) {
        return queryInt("SELECT COUNT(*) FROM work_request WHERE from_org_id = ? AND request_type = ? "
                + "AND status NOT IN ('RECEIVED','COMPLETED','FULFILLED','REJECTED','FAILED','CANCELLED')", orgId, type);
    }

    public int countOpen() {
        return queryInt("SELECT COUNT(*) FROM work_request "
                + "WHERE status NOT IN ('RECEIVED','COMPLETED','FULFILLED','REJECTED','FAILED','CANCELLED')");
    }
}
