package com.bloodlink.ui.doctor;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.Gender;
import com.bloodlink.model.Patient;
import com.bloodlink.service.InventoryService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.DatePicker;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/** Doctor: CRUD of the hospital's patients. */
public class PatientPanel extends CrudPanel<Patient> {

    private final InventoryService service = new InventoryService();
    private final JTextField mrn = new JTextField();
    private final JTextField first = new JTextField();
    private final JTextField last = new JTextField();
    private final DatePicker dob = new DatePicker(LocalDate.of(1980, 1, 1));
    private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
    private final JComboBox<BloodType> bloodType = new JComboBox<>(BloodType.values());
    private final JTextField ward = new JTextField();
    private final JTextField diagnosis = new JTextField();

    public PatientPanel(Session session) {
        super(session, "Patients", "Patients admitted to " + session.getEnterpriseName(), "Patient");
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<Patient> m) {
        m.column("MRN", Patient::getMrn).column("Name", p -> p.getFullName().trim()).column("Age", Patient::getAge)
                .column("Gender", Patient::getGender).column("Blood", Patient::getBloodType)
                .column("Ward", p -> Fmt.text(p.getWard())).column("Diagnosis", p -> Fmt.text(p.getDiagnosis()));
    }

    @Override
    protected void buildForm(FormPanel f) {
        f.add("MRN", mrn).add("First name", first).add("Last name", last).add("Date of birth", dob)
                .add("Gender", gender).add("Blood type", bloodType).add("Ward / unit", ward).add("Diagnosis", diagnosis);
    }

    @Override
    protected List<Patient> loadRows() {
        return service.listPatients(session.getEnterpriseId());
    }

    @Override
    protected void fillForm(Patient p) {
        mrn.setText(p.getMrn());
        first.setText(p.getFirstName());
        last.setText(p.getLastName());
        dob.setDate(p.getDateOfBirth());
        gender.setSelectedItem(p.getGender());
        bloodType.setSelectedItem(p.getBloodType());
        ward.setText(Fmt.text(p.getWard()));
        diagnosis.setText(Fmt.text(p.getDiagnosis()));
    }

    @Override
    protected void clearForm() {
        mrn.setText(service.suggestMrn());
        first.setText("");
        last.setText("");
        dob.setDate(LocalDate.of(1980, 1, 1));
        gender.setSelectedIndex(0);
        bloodType.setSelectedIndex(0);
        ward.setText("");
        diagnosis.setText("");
    }

    @Override
    protected Patient readForm(Patient existing) {
        Patient p = new Patient();
        if (existing != null) {
            p.setId(existing.getId());
        }
        p.setEnterpriseId(session.getEnterpriseId());
        p.setMrn(mrn.getText());
        p.setFirstName(first.getText());
        p.setLastName(last.getText());
        p.setDateOfBirth(dob.getDate());
        p.setGender((Gender) gender.getSelectedItem());
        p.setBloodType((BloodType) bloodType.getSelectedItem());
        p.setWard(ward.getText());
        p.setDiagnosis(diagnosis.getText());
        return p;
    }

    @Override
    protected Patient persist(Patient p) {
        return service.savePatient(p);
    }

    @Override
    protected void remove(Patient p) {
        service.deletePatient(p);
    }

    @Override
    protected String deleteWarning(Patient p) {
        return "\n\nExisting blood requests stay on record without the patient link.";
    }
}
