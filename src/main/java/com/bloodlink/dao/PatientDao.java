package com.bloodlink.dao;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.Gender;
import com.bloodlink.model.Patient;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PatientDao extends BaseDao<Patient> {

    @Override
    protected Patient mapRow(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getInt("id"));
        p.setEnterpriseId(rs.getInt("enterprise_id"));
        p.setMrn(rs.getString("mrn"));
        p.setFirstName(rs.getString("first_name"));
        p.setLastName(rs.getString("last_name"));
        p.setDateOfBirth(getDate(rs, "date_of_birth"));
        p.setGender(getEnum(rs, "gender", Gender.class));
        p.setBloodType(getEnum(rs, "blood_type", BloodType.class));
        p.setWard(rs.getString("ward"));
        p.setDiagnosis(rs.getString("diagnosis"));
        return p;
    }

    @Override
    public Patient create(Patient p) {
        p.setId(insert("INSERT INTO patient (enterprise_id, mrn, first_name, last_name, date_of_birth, gender, "
                        + "blood_type, ward, diagnosis) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                p.getEnterpriseId(), p.getMrn(), p.getFirstName(), p.getLastName(), p.getDateOfBirth(),
                p.getGender(), p.getBloodType(), p.getWard(), p.getDiagnosis()));
        return p;
    }

    @Override
    public Optional<Patient> findById(int id) {
        return queryOne("SELECT * FROM patient WHERE id = ?", id);
    }

    @Override
    public List<Patient> findAll() {
        return query("SELECT * FROM patient ORDER BY last_name, first_name");
    }

    public List<Patient> findByEnterprise(int enterpriseId) {
        return query("SELECT * FROM patient WHERE enterprise_id = ? ORDER BY last_name, first_name", enterpriseId);
    }

    @Override
    public void update(Patient p) {
        requireRowsAffected(executeUpdate("UPDATE patient SET mrn = ?, first_name = ?, last_name = ?, "
                        + "date_of_birth = ?, gender = ?, blood_type = ?, ward = ?, diagnosis = ? WHERE id = ?",
                p.getMrn(), p.getFirstName(), p.getLastName(), p.getDateOfBirth(), p.getGender(),
                p.getBloodType(), p.getWard(), p.getDiagnosis(), p.getId()), "Patient");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM patient WHERE id = ?", id), "Patient");
    }

    public boolean mrnExists(String mrn, int excludeId) {
        return queryInt("SELECT COUNT(*) FROM patient WHERE LOWER(mrn) = LOWER(?) AND id <> ?", mrn, excludeId) > 0;
    }

    public String nextMrn() {
        int next = queryInt("SELECT COALESCE(MAX(id), 0) FROM patient") + 1;
        String candidate = String.format("MRN%06d", 100000 + next);
        while (mrnExists(candidate, 0)) {
            next++;
            candidate = String.format("MRN%06d", 100000 + next);
        }
        return candidate;
    }

    public int countByEnterprise(int enterpriseId) {
        return queryInt("SELECT COUNT(*) FROM patient WHERE enterprise_id = ?", enterpriseId);
    }
}
