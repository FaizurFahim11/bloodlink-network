package com.bloodlink.dao;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.Donor;
import com.bloodlink.model.Gender;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class DonorDao extends BaseDao<Donor> {

    @Override
    protected Donor mapRow(ResultSet rs) throws SQLException {
        Donor d = new Donor();
        d.setId(rs.getInt("id"));
        d.setEnterpriseId(rs.getInt("enterprise_id"));
        d.setFirstName(rs.getString("first_name"));
        d.setLastName(rs.getString("last_name"));
        d.setDateOfBirth(getDate(rs, "date_of_birth"));
        d.setGender(getEnum(rs, "gender", Gender.class));
        d.setBloodType(getEnum(rs, "blood_type", BloodType.class));
        d.setPhone(rs.getString("phone"));
        d.setEmail(rs.getString("email"));
        d.setLastDonationDate(getDate(rs, "last_donation_date"));
        return d;
    }

    @Override
    public Donor create(Donor d) {
        d.setId(insert("INSERT INTO donor (enterprise_id, first_name, last_name, date_of_birth, gender, blood_type, "
                        + "phone, email, last_donation_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                d.getEnterpriseId(), d.getFirstName(), d.getLastName(), d.getDateOfBirth(), d.getGender(),
                d.getBloodType(), d.getPhone(), d.getEmail(), d.getLastDonationDate()));
        return d;
    }

    @Override
    public Optional<Donor> findById(int id) {
        return queryOne("SELECT * FROM donor WHERE id = ?", id);
    }

    @Override
    public List<Donor> findAll() {
        return query("SELECT * FROM donor ORDER BY last_name, first_name");
    }

    public List<Donor> findByEnterprise(int enterpriseId) {
        return query("SELECT * FROM donor WHERE enterprise_id = ? ORDER BY last_name, first_name", enterpriseId);
    }

    @Override
    public void update(Donor d) {
        requireRowsAffected(executeUpdate("UPDATE donor SET first_name = ?, last_name = ?, date_of_birth = ?, "
                        + "gender = ?, blood_type = ?, phone = ?, email = ?, last_donation_date = ? WHERE id = ?",
                d.getFirstName(), d.getLastName(), d.getDateOfBirth(), d.getGender(), d.getBloodType(),
                d.getPhone(), d.getEmail(), d.getLastDonationDate(), d.getId()), "Donor");
    }

    @Override
    public void delete(int id) {
        requireRowsAffected(executeUpdate("DELETE FROM donor WHERE id = ?", id), "Donor");
    }

    public int countByEnterprise(int enterpriseId) {
        return queryInt("SELECT COUNT(*) FROM donor WHERE enterprise_id = ?", enterpriseId);
    }
}
