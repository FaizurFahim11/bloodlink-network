package com.bloodlink.db;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.DonorDao;
import com.bloodlink.dao.EnterpriseDao;
import com.bloodlink.dao.NetworkDao;
import com.bloodlink.dao.OrganizationDao;
import com.bloodlink.dao.PatientDao;
import com.bloodlink.dao.UserAccountDao;
import com.bloodlink.model.BloodBankEnterprise;
import com.bloodlink.model.BloodType;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.Donor;
import com.bloodlink.model.Employee;
import com.bloodlink.model.Enterprise;
import com.bloodlink.model.Gender;
import com.bloodlink.model.HospitalEnterprise;
import com.bloodlink.model.Network;
import com.bloodlink.model.Organization;
import com.bloodlink.model.OrganizationType;
import com.bloodlink.model.Patient;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.model.UserAccount;
import com.bloodlink.role.RoleType;
import com.bloodlink.util.PasswordUtil;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/** Loads demo data the first time the application starts against an empty database. */
public final class DataSeeder {

    private final NetworkDao networks = new NetworkDao();
    private final EnterpriseDao enterprises = new EnterpriseDao();
    private final OrganizationDao organizations = new OrganizationDao();
    private final UserAccountDao users = new UserAccountDao();
    private final PatientDao patients = new PatientDao();
    private final DonorDao donors = new DonorDao();
    private final BloodUnitDao units = new BloodUnitDao();

    public boolean seedIfEmpty() {
        if (users.count() > 0) {
            return false;
        }
        Database.inTransaction(c -> {
            seed();
            return null;
        });
        return true;
    }

    private void seed() {
        user("sysadmin", "admin123", RoleType.SYSTEM_ADMIN, null, "Alex", "Morgan", "alex.morgan@bloodlink.org");

        Network boston = networks.create(new Network("Greater Boston Network", "Boston, MA"));

        Map<OrganizationType, Organization> hospitalOrgs = enterprise(new HospitalEnterprise(), boston,
                "Boston General Hospital", "55 Fruit St, Boston, MA 02114", "617-555-0100");
        Map<OrganizationType, Organization> bankOrgs = enterprise(new BloodBankEnterprise(), boston,
                "New England Regional Blood Center", "180 Rustcraft Rd, Dedham, MA 02026", "781-555-0150");

        int hospitalId = hospitalOrgs.get(OrganizationType.HOSPITAL_ADMIN).getEnterpriseId();
        int bankId = bankOrgs.get(OrganizationType.BLOOD_BANK_ADMIN).getEnterpriseId();

        user("hadmin", "hadmin123", RoleType.HOSPITAL_ADMIN, hospitalOrgs.get(OrganizationType.HOSPITAL_ADMIN),
                "Priya", "Raman", "priya.raman@bgh.org");
        user("drsmith", "doctor123", RoleType.DOCTOR, hospitalOrgs.get(OrganizationType.DOCTOR),
                "Daniel", "Smith", "daniel.smith@bgh.org");
        user("drlee", "doctor123", RoleType.DOCTOR, hospitalOrgs.get(OrganizationType.DOCTOR),
                "Grace", "Lee", "grace.lee@bgh.org");
        user("bbadmin", "bbadmin123", RoleType.BLOOD_BANK_ADMIN, bankOrgs.get(OrganizationType.BLOOD_BANK_ADMIN),
                "Marcus", "Johnson", "marcus.johnson@nerbc.org");
        user("labtech", "lab123", RoleType.LAB_TECHNICIAN, bankOrgs.get(OrganizationType.LAB),
                "Sofia", "Garcia", "sofia.garcia@nerbc.org");

        patient(hospitalId, "MRN100001", "Emily", "Carter", LocalDate.of(1985, 4, 12), Gender.FEMALE,
                BloodType.A_POS, "Surgery - 4B", "Scheduled hip replacement");
        patient(hospitalId, "MRN100002", "James", "Wilson", LocalDate.of(1962, 9, 3), Gender.MALE,
                BloodType.O_NEG, "ICU - 2A", "GI bleed, Hb 6.8 g/dL");
        patient(hospitalId, "MRN100003", "Aisha", "Khan", LocalDate.of(1994, 1, 27), Gender.FEMALE,
                BloodType.B_POS, "Oncology - 7C", "Chemotherapy-induced thrombocytopenia");
        patient(hospitalId, "MRN100004", "Robert", "Nguyen", LocalDate.of(1978, 11, 19), Gender.MALE,
                BloodType.AB_NEG, "Trauma - ED", "Motor vehicle accident");

        Donor[] d = {
            donor(bankId, "Olivia", "Brown", LocalDate.of(1990, 2, 14), Gender.FEMALE, BloodType.O_NEG, "617-555-0201", 120),
            donor(bankId, "Liam", "Davis", LocalDate.of(1988, 7, 22), Gender.MALE, BloodType.A_POS, "617-555-0202", 90),
            donor(bankId, "Noah", "Martinez", LocalDate.of(1995, 5, 5), Gender.MALE, BloodType.O_POS, "617-555-0203", 30),
            donor(bankId, "Emma", "Lopez", LocalDate.of(1983, 12, 1), Gender.FEMALE, BloodType.B_POS, "617-555-0204", 200),
            donor(bankId, "Ava", "Clark", LocalDate.of(1999, 3, 9), Gender.FEMALE, BloodType.A_NEG, "617-555-0205", 70),
            donor(bankId, "Ethan", "Walker", LocalDate.of(1975, 8, 30), Gender.MALE, BloodType.AB_POS, "617-555-0206", -1),
        };

        int n = 1;
        n = unit(bankId, n, d[0], BloodType.O_NEG, Component.PACKED_RBC, 4, 10, UnitStatus.AVAILABLE);
        n = unit(bankId, n, d[1], BloodType.A_POS, Component.PACKED_RBC, 3, 8, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.A_NEG, Component.PACKED_RBC, 2, 12, UnitStatus.AVAILABLE);
        n = unit(bankId, n, d[2], BloodType.O_POS, Component.PACKED_RBC, 5, 5, UnitStatus.AVAILABLE);
        n = unit(bankId, n, d[3], BloodType.B_POS, Component.PACKED_RBC, 2, 15, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.B_NEG, Component.PACKED_RBC, 1, 9, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.AB_POS, Component.PLASMA, 3, 40, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.AB_NEG, Component.PLASMA, 1, 60, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.O_POS, Component.PLATELETS, 2, 1, UnitStatus.AVAILABLE);
        n = unit(bankId, n, null, BloodType.B_POS, Component.PLATELETS, 2, 1, UnitStatus.AVAILABLE);
        n = unit(bankId, n, d[4], BloodType.A_NEG, Component.WHOLE_BLOOD, 1, 3, UnitStatus.AVAILABLE);
        unit(bankId, n, d[5], BloodType.AB_POS, Component.PACKED_RBC, 2, 0, UnitStatus.QUARANTINE);
    }

    private Map<OrganizationType, Organization> enterprise(Enterprise e, Network net, String name, String address,
                                                           String phone) {
        e.setNetworkId(net.getId());
        e.setName(name);
        e.setAddress(address);
        e.setPhone(phone);
        enterprises.create(e);
        Map<OrganizationType, Organization> orgs = new EnumMap<>(OrganizationType.class);
        for (OrganizationType t : e.getOrganizationTypes()) {
            orgs.put(t, organizations.create(new Organization(e.getId(), t.getDefaultName(), t)));
        }
        return orgs;
    }

    private void user(String username, String password, RoleType role, Organization org, String first, String last,
                      String email) {
        Employee emp = new Employee();
        emp.setFirstName(first);
        emp.setLastName(last);
        emp.setEmail(email);
        UserAccount u = new UserAccount();
        u.setUsername(username);
        String salt = PasswordUtil.newSalt();
        u.setSalt(salt);
        u.setPasswordHash(PasswordUtil.hash(password, salt));
        u.setRole(role);
        u.setEmployee(emp);
        u.setOrganizationId(org == null ? null : org.getId());
        users.create(u);
    }

    private void patient(int enterpriseId, String mrn, String first, String last, LocalDate dob, Gender g,
                         BloodType bt, String ward, String diagnosis) {
        Patient p = new Patient();
        p.setEnterpriseId(enterpriseId);
        p.setMrn(mrn);
        p.setFirstName(first);
        p.setLastName(last);
        p.setDateOfBirth(dob);
        p.setGender(g);
        p.setBloodType(bt);
        p.setWard(ward);
        p.setDiagnosis(diagnosis);
        patients.create(p);
    }

    private Donor donor(int enterpriseId, String first, String last, LocalDate dob, Gender g, BloodType bt,
                        String phone, int daysSinceDonation) {
        Donor d = new Donor();
        d.setEnterpriseId(enterpriseId);
        d.setFirstName(first);
        d.setLastName(last);
        d.setDateOfBirth(dob);
        d.setGender(g);
        d.setBloodType(bt);
        d.setPhone(phone);
        d.setEmail(first.toLowerCase() + "." + last.toLowerCase() + "@mail.com");
        d.setLastDonationDate(daysSinceDonation < 0 ? null : LocalDate.now().minusDays(daysSinceDonation));
        return donors.create(d);
    }

    /** Creates {@code count} units collected {@code ageDays} days ago; returns the next sequence number. */
    private int unit(int enterpriseId, int seq, Donor donor, BloodType bt, Component comp, int count, int ageDays,
                     UnitStatus status) {
        for (int i = 0; i < count; i++) {
            BloodUnit u = new BloodUnit();
            u.setEnterpriseId(enterpriseId);
            u.setUnitCode(String.format("BU-SEED-%04d", seq++));
            u.setDonorId(donor == null ? null : donor.getId());
            u.setBloodType(bt);
            u.setComponent(comp);
            u.setVolumeMl(comp.getDefaultVolumeMl());
            LocalDate collected = LocalDate.now().minusDays(ageDays);
            u.setCollectedOn(collected);
            u.setExpiresOn(collected.plusDays(comp.getShelfLifeDays()));
            u.setStatus(status);
            u.setNotes(status == UnitStatus.AVAILABLE ? "Screening passed." : "Awaiting screening.");
            units.create(u);
        }
        return seq;
    }
}
