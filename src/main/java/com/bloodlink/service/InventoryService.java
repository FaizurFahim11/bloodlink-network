package com.bloodlink.service;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.DonorDao;
import com.bloodlink.dao.PatientDao;
import com.bloodlink.db.Database;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.Donor;
import com.bloodlink.model.Patient;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.util.Validation;
import com.bloodlink.util.ValidationException;
import java.time.LocalDate;
import java.util.List;

/** CRUD with business rules for patients (hospital), donors and blood units (blood bank). */
public class InventoryService {

    private final PatientDao patients = new PatientDao();
    private final DonorDao donors = new DonorDao();
    private final BloodUnitDao units = new BloodUnitDao();

    // ---------------------------------------------------------------- patients

    public List<Patient> listPatients(int enterpriseId) {
        return patients.findByEnterprise(enterpriseId);
    }

    public String suggestMrn() {
        return patients.nextMrn();
    }

    public Patient savePatient(Patient p) {
        p.setMrn(Validation.maxLength(Validation.required(p.getMrn(), "MRN"), 20, "MRN").toUpperCase());
        p.setFirstName(Validation.name(p.getFirstName(), "First name"));
        p.setLastName(Validation.name(p.getLastName(), "Last name"));
        Validation.pastDate(p.getDateOfBirth(), "Date of birth");
        Validation.selected(p.getGender(), "a gender");
        Validation.selected(p.getBloodType(), "a blood type");
        p.setWard(Validation.maxLength(trim(p.getWard()), 60, "Ward"));
        p.setDiagnosis(Validation.maxLength(trim(p.getDiagnosis()), 200, "Diagnosis"));
        if (patients.mrnExists(p.getMrn(), p.getId())) {
            throw new ValidationException("MRN " + p.getMrn() + " is already used by another patient.");
        }
        if (p.isNew()) {
            return patients.create(p);
        }
        patients.update(p);
        return p;
    }

    public void deletePatient(Patient p) {
        patients.delete(p.getId());
    }

    // ---------------------------------------------------------------- donors

    public List<Donor> listDonors(int enterpriseId) {
        return donors.findByEnterprise(enterpriseId);
    }

    public Donor saveDonor(Donor d) {
        d.setFirstName(Validation.name(d.getFirstName(), "First name"));
        d.setLastName(Validation.name(d.getLastName(), "Last name"));
        Validation.pastDate(d.getDateOfBirth(), "Date of birth");
        if (d.getAge() < 17) {
            throw new ValidationException("Donors must be at least 17 years old.");
        }
        Validation.selected(d.getGender(), "a gender");
        Validation.selected(d.getBloodType(), "a blood type");
        d.setPhone(Validation.optionalPhone(d.getPhone()));
        d.setEmail(Validation.optionalEmail(d.getEmail()));
        if (d.getLastDonationDate() != null && d.getLastDonationDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Last donation date cannot be in the future.");
        }
        if (d.isNew()) {
            return donors.create(d);
        }
        donors.update(d);
        return d;
    }

    public void deleteDonor(Donor d) {
        donors.delete(d.getId());
    }

    /** Records a donation: creates a quarantined unit for lab screening and updates the donor. */
    public BloodUnit recordDonation(Donor donor, Component component) {
        if (!donor.isEligibleToday()) {
            throw new ValidationException(donor.getFullName().trim() + " is not eligible to donate yet ("
                    + donor.getDaysUntilEligible() + " day(s) remaining, or outside age 17-75).");
        }
        Validation.selected(component, "a component");
        return Database.inTransaction(c -> {
            BloodUnit unit = new BloodUnit();
            unit.setEnterpriseId(donor.getEnterpriseId());
            unit.setUnitCode(units.nextUnitCode());
            unit.setDonorId(donor.getId());
            unit.setBloodType(donor.getBloodType());
            unit.setComponent(component);
            unit.setVolumeMl(component.getDefaultVolumeMl());
            unit.setCollectedOn(LocalDate.now());
            unit.setExpiresOn(LocalDate.now().plusDays(component.getShelfLifeDays()));
            unit.setStatus(UnitStatus.QUARANTINE);
            unit.setNotes("Collected from donor; awaiting infectious-disease screening.");
            units.create(unit);
            donor.setLastDonationDate(LocalDate.now());
            donors.update(donor);
            return unit;
        });
    }

    // ---------------------------------------------------------------- blood units

    public List<BloodUnit> listUnits(int enterpriseId) {
        return units.findByEnterprise(enterpriseId);
    }

    public List<BloodUnit> listUnits(int enterpriseId, UnitStatus status) {
        return units.findByEnterpriseAndStatus(enterpriseId, status);
    }

    public String suggestUnitCode() {
        return units.nextUnitCode();
    }

    public BloodUnit saveUnit(BloodUnit u) {
        u.setUnitCode(Validation.maxLength(Validation.required(u.getUnitCode(), "Unit code"), 30, "Unit code")
                .toUpperCase());
        Validation.selected(u.getBloodType(), "a blood type");
        Validation.selected(u.getComponent(), "a component");
        Validation.selected(u.getStatus(), "a status");
        Validation.range(u.getVolumeMl(), 50, 600, "Volume (ml)");
        Validation.pastDate(u.getCollectedOn(), "Collection date");
        if (u.getExpiresOn() == null || !u.getExpiresOn().isAfter(u.getCollectedOn())) {
            throw new ValidationException("Expiry date must be after the collection date.");
        }
        u.setNotes(Validation.maxLength(trim(u.getNotes()), 250, "Notes"));
        if (units.unitCodeExists(u.getUnitCode(), u.getId())) {
            throw new ValidationException("Unit code " + u.getUnitCode() + " already exists.");
        }
        if (u.isNew()) {
            if (u.getStatus() == UnitStatus.RESERVED || u.getStatus() == UnitStatus.DISPATCHED
                    || u.getStatus() == UnitStatus.DELIVERED) {
                throw new ValidationException("New units must start as Quarantine or Available.");
            }
            u.setReservedForRequestId(null);
            return units.create(u);
        }
        BloodUnit existing = units.findById(u.getId())
                .orElseThrow(() -> new ValidationException("This unit no longer exists."));
        if (existing.getReservedForRequestId() != null && u.getStatus() != existing.getStatus()) {
            throw new ValidationException("Unit " + existing.getUnitCode() + " is allocated to request #"
                    + existing.getReservedForRequestId() + "; its status is managed by that workflow.");
        }
        if (existing.getReservedForRequestId() == null && (u.getStatus() == UnitStatus.RESERVED
                || u.getStatus() == UnitStatus.DISPATCHED || u.getStatus() == UnitStatus.DELIVERED)
                && u.getStatus() != existing.getStatus()) {
            throw new ValidationException("Reserved / dispatched / delivered status is set by the request workflow.");
        }
        u.setReservedForRequestId(existing.getReservedForRequestId());
        units.update(u);
        return u;
    }

    public void deleteUnit(BloodUnit u) {
        if (u.getReservedForRequestId() != null) {
            throw new ValidationException("Unit " + u.getUnitCode() + " is allocated to request #"
                    + u.getReservedForRequestId() + " and cannot be deleted.");
        }
        units.delete(u.getId());
    }

    /** Lab screening of a quarantined unit. */
    public void screenUnit(BloodUnit u, boolean passed, String note) {
        BloodUnit current = units.findById(u.getId())
                .orElseThrow(() -> new ValidationException("This unit no longer exists."));
        if (current.getStatus() != UnitStatus.QUARANTINE) {
            throw new ValidationException("Unit " + current.getUnitCode() + " is not in quarantine.");
        }
        if (passed && current.isExpired()) {
            throw new ValidationException("Unit " + current.getUnitCode() + " has expired and must be discarded.");
        }
        String text = passed ? "Screening passed (HIV, HBV, HCV, syphilis negative)."
                : "Screening failed: " + Validation.required(note, "Reason");
        units.updateStatus(current.getId(), passed ? UnitStatus.AVAILABLE : UnitStatus.DISCARDED, null,
                Validation.maxLength(text, 250, "Reason"));
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
