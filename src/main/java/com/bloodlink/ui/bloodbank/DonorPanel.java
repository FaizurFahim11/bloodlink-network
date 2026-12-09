package com.bloodlink.ui.bloodbank;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.Donor;
import com.bloodlink.model.Gender;
import com.bloodlink.service.InventoryService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.DatePicker;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

/** Blood bank admin: donor registry and donation recording (donations feed the inventory). */
public class DonorPanel extends CrudPanel<Donor> {

    private final InventoryService service = new InventoryService();
    private final JTextField first = new JTextField();
    private final JTextField last = new JTextField();
    private final DatePicker dob = new DatePicker(LocalDate.of(1990, 1, 1));
    private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
    private final JComboBox<BloodType> bloodType = new JComboBox<>(BloodType.values());
    private final JTextField phone = new JTextField();
    private final JTextField email = new JTextField();
    private final JCheckBox donatedBefore = new JCheckBox("Has donated before");
    private final DatePicker lastDonation = new DatePicker(LocalDate.now());
    private final JButton recordDonation = UiTheme.button("Record Donation", UiTheme.SUCCESS);

    public DonorPanel(Session session) {
        super(session, "Donors", "Registered donors of " + session.getEnterpriseName(), "Donor");
        donatedBefore.setOpaque(false);
        donatedBefore.addActionListener(e -> lastDonation.setEnabled(donatedBefore.isSelected()));
        recordDonation.addActionListener(e -> recordDonation());
        extraActions.add(recordDonation);
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<Donor> m) {
        m.column("ID", Donor::getId).column("Name", d -> d.getFullName().trim()).column("Blood", Donor::getBloodType)
                .column("Age", Donor::getAge).column("Phone", d -> Fmt.text(d.getPhone()))
                .column("Last donation", d -> Fmt.date(d.getLastDonationDate()))
                .column("Eligible", d -> d.isEligibleToday() ? "Yes"
                        : d.getDaysUntilEligible() > 0 ? "In " + d.getDaysUntilEligible() + " days" : "No (age)");
    }

    @Override
    protected void buildForm(FormPanel f) {
        f.add("First name", first).add("Last name", last).add("Date of birth", dob).add("Gender", gender)
                .add("Blood type", bloodType).add("Phone", phone).add("Email", email).addFull(donatedBefore)
                .add("Last donation", lastDonation);
    }

    @Override
    protected List<Donor> loadRows() {
        return service.listDonors(session.getEnterpriseId());
    }

    @Override
    protected void fillForm(Donor d) {
        first.setText(d.getFirstName());
        last.setText(d.getLastName());
        dob.setDate(d.getDateOfBirth());
        gender.setSelectedItem(d.getGender());
        bloodType.setSelectedItem(d.getBloodType());
        phone.setText(Fmt.text(d.getPhone()));
        email.setText(Fmt.text(d.getEmail()));
        donatedBefore.setSelected(d.getLastDonationDate() != null);
        lastDonation.setDate(d.getLastDonationDate());
        lastDonation.setEnabled(d.getLastDonationDate() != null);
        recordDonation.setEnabled(true);
    }

    @Override
    protected void clearForm() {
        first.setText("");
        last.setText("");
        dob.setDate(LocalDate.of(1990, 1, 1));
        gender.setSelectedIndex(0);
        bloodType.setSelectedIndex(0);
        phone.setText("");
        email.setText("");
        donatedBefore.setSelected(false);
        lastDonation.setDate(LocalDate.now());
        lastDonation.setEnabled(false);
        recordDonation.setEnabled(false);
    }

    @Override
    protected Donor readForm(Donor existing) {
        Donor d = new Donor();
        if (existing != null) {
            d.setId(existing.getId());
        }
        d.setEnterpriseId(session.getEnterpriseId());
        d.setFirstName(first.getText());
        d.setLastName(last.getText());
        d.setDateOfBirth(dob.getDate());
        d.setGender((Gender) gender.getSelectedItem());
        d.setBloodType((BloodType) bloodType.getSelectedItem());
        d.setPhone(phone.getText());
        d.setEmail(email.getText());
        d.setLastDonationDate(donatedBefore.isSelected() ? lastDonation.getDate() : null);
        return d;
    }

    @Override
    protected Donor persist(Donor d) {
        return service.saveDonor(d);
    }

    @Override
    protected void remove(Donor d) {
        service.deleteDonor(d);
    }

    @Override
    protected String deleteWarning(Donor d) {
        return "\n\nUnits collected from this donor stay in inventory without the donor link.";
    }

    private void recordDonation() {
        Donor d = selected();
        if (d == null) {
            Ui.warn(this, "Select a donor first.");
            return;
        }
        Object choice = JOptionPane.showInputDialog(this, "Component collected from " + d.getFullName().trim()
                        + " (" + d.getBloodType() + "):", "Record donation", JOptionPane.PLAIN_MESSAGE, null,
                Component.values(), Component.WHOLE_BLOOD);
        if (choice == null) {
            return;
        }
        BloodUnit[] unit = new BloodUnit[1];
        if (Ui.run(this, () -> unit[0] = service.recordDonation(d, (Component) choice))) {
            refresh();
            Ui.info(this, "Donation recorded as unit " + unit[0].getUnitCode()
                    + ".\nIt is in Quarantine until the laboratory screens it.");
        }
    }
}
