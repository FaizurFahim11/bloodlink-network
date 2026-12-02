package com.bloodlink.service;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.EnterpriseDao;
import com.bloodlink.dao.OrganizationDao;
import com.bloodlink.dao.PatientDao;
import com.bloodlink.dao.WorkRequestDao;
import com.bloodlink.db.Database;
import com.bloodlink.model.BloodType;
import com.bloodlink.model.BloodUnit;
import com.bloodlink.model.Component;
import com.bloodlink.model.Enterprise;
import com.bloodlink.model.EnterpriseType;
import com.bloodlink.model.Organization;
import com.bloodlink.model.OrganizationType;
import com.bloodlink.model.Patient;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.model.Urgency;
import com.bloodlink.model.workqueue.BloodDeliveryRequest;
import com.bloodlink.model.workqueue.BloodSupplyRequest;
import com.bloodlink.model.workqueue.CrossmatchTestRequest;
import com.bloodlink.model.workqueue.PatientBloodRequest;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.role.RoleType;
import com.bloodlink.util.Validation;
import com.bloodlink.util.ValidationException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Orchestrates the end-to-end blood supply process across both enterprises:
 *
 * <pre>
 *  Doctor --PatientBloodRequest--> Hospital Admin --BloodSupplyRequest--> Blood Bank Admin
 *  Blood Bank Admin --CrossmatchTestRequest--> Lab Technician (selects + crossmatches units)
 *  Blood Bank Admin --BloodDeliveryRequest--> Hospital Admin (confirms receipt) => patient request fulfilled
 * </pre>
 *
 * Every operation runs in one database transaction, re-reads the request and checks its current
 * state, so stale screens or concurrent users cannot corrupt the workflow.
 */
public class WorkflowService {

    private final WorkRequestDao requests = new WorkRequestDao();
    private final OrganizationDao organizations = new OrganizationDao();
    private final EnterpriseDao enterprises = new EnterpriseDao();
    private final PatientDao patients = new PatientDao();
    private final BloodUnitDao units = new BloodUnitDao();

    // ================================================================== queries

    public List<WorkRequest> incoming(Session s, RequestType type) {
        return requests.findByToOrg(s.getOrganizationId(), type);
    }

    public List<WorkRequest> outgoing(Session s, RequestType type) {
        return requests.findByFromOrg(s.getOrganizationId(), type);
    }

    public List<WorkRequest> sentBy(Session s, RequestType type) {
        return requests.findBySender(s.getUserId(), type);
    }

    public List<WorkRequest> children(WorkRequest parent, RequestType type) {
        return requests.findChildren(parent.getId(), type);
    }

    public List<WorkRequest> all() {
        return requests.findAll();
    }

    public List<WorkRequest> forEnterprise(int enterpriseId) {
        return requests.findByEnterprise(enterpriseId);
    }

    public List<BloodUnit> unitsAllocatedTo(WorkRequest supplyRequest) {
        return units.findReservedFor(supplyRequest.getId());
    }

    /** Blood banks in the user's network that a hospital can order from. */
    public List<Enterprise> bloodBanksFor(Session s) {
        return enterprises.findByNetworkAndType(s.getNetworkId(), EnterpriseType.BLOOD_BANK);
    }

    /** Available, non-expired units compatible with the crossmatch request, oldest expiry first (FEFO). */
    public List<BloodUnit> compatibleUnits(Session s, WorkRequest test) {
        BloodType recipient = test.getBloodType();
        Component component = test.getComponent();
        return units.findByEnterpriseAndStatus(s.getEnterpriseId(), UnitStatus.AVAILABLE).stream()
                .filter(u -> u.isUsableFor(recipient, component))
                .sorted(Comparator.comparing((BloodUnit u) -> u.getBloodType() != recipient)
                        .thenComparing(BloodUnit::getExpiresOn))
                .collect(Collectors.toList());
    }

    // ================================================================== 1. Doctor -> Hospital admin

    public WorkRequest submitPatientRequest(Session s, Patient patient, Component component, int units,
                                            Urgency urgency, String notes) {
        requireRole(s, RoleType.DOCTOR);
        Validation.selected(patient, "a patient");
        Validation.selected(component, "a component");
        Validation.selected(urgency, "an urgency");
        Validation.range(units, 1, 10, "Units");
        String message = Validation.maxLength(blankToNull(notes), 500, "Clinical notes");
        return Database.inTransaction(c -> {
            Patient current = patients.findById(patient.getId())
                    .orElseThrow(() -> new ValidationException("The patient record no longer exists."));
            if (current.getEnterpriseId() != s.getEnterpriseId()) {
                throw new ValidationException("Patient does not belong to your hospital.");
            }
            Organization admin = organization(s.getEnterpriseId(), OrganizationType.HOSPITAL_ADMIN);
            PatientBloodRequest r = new PatientBloodRequest();
            r.setSenderId(s.getUserId());
            r.setFromOrgId(s.getOrganizationId());
            r.setToOrgId(admin.getId());
            r.setPatientId(current.getId());
            r.setBloodType(current.getBloodType());
            r.setComponent(component);
            r.setUnitsRequested(units);
            r.setUrgency(urgency);
            r.setMessage(message);
            return requests.create(r);
        });
    }

    public void cancelPatientRequest(Session s, WorkRequest request) {
        requireRole(s, RoleType.DOCTOR);
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.PATIENT_BLOOD_REQUEST);
            if (r.getSenderId() == null || r.getSenderId() != s.getUserId()) {
                throw new ValidationException("You can only cancel your own requests.");
            }
            requireStatus(r, RequestStatus.PENDING);
            r.transitionTo(RequestStatus.CANCELLED);
            r.setResult("Cancelled by the requesting doctor.");
            requests.update(r);
            return null;
        });
    }

    // ================================================================== 2. Hospital admin -> Blood bank

    public WorkRequest approveAndForward(Session s, WorkRequest request, Enterprise bloodBank, String note) {
        requireRole(s, RoleType.HOSPITAL_ADMIN);
        Validation.selected(bloodBank, "a blood bank");
        String message = Validation.maxLength(blankToNull(note), 500, "Note");
        return Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.PATIENT_BLOOD_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.PENDING);
            Enterprise bank = enterprises.findById(bloodBank.getId())
                    .orElseThrow(() -> new ValidationException("The selected blood bank no longer exists."));
            if (bank.getType() != EnterpriseType.BLOOD_BANK || bank.getNetworkId() != s.getNetworkId()) {
                throw new ValidationException("Please choose a blood bank in your network.");
            }
            Organization bankOps = organization(bank.getId(), OrganizationType.BLOOD_BANK_ADMIN);

            r.transitionTo(RequestStatus.APPROVED);
            r.setReceiverId(s.getUserId());
            r.setResult("Approved and ordered from " + bank.getName() + ".");
            requests.update(r);

            BloodSupplyRequest supply = new BloodSupplyRequest();
            supply.setSenderId(s.getUserId());
            supply.setFromOrgId(s.getOrganizationId());
            supply.setToOrgId(bankOps.getId());
            supply.setParentId(r.getId());
            supply.setPatientId(r.getPatientId());
            supply.setBloodType(r.getBloodType());
            supply.setComponent(r.getComponent());
            supply.setUnitsRequested(r.getUnitsRequested());
            supply.setUrgency(r.getUrgency());
            supply.setMessage(message == null ? r.getMessage() : message);
            return requests.create(supply);
        });
    }

    public void rejectPatientRequest(Session s, WorkRequest request, String reason) {
        requireRole(s, RoleType.HOSPITAL_ADMIN);
        String why = Validation.maxLength(Validation.required(reason, "Reason"), 450, "Reason");
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.PATIENT_BLOOD_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.PENDING);
            r.transitionTo(RequestStatus.REJECTED);
            r.setReceiverId(s.getUserId());
            r.setResult("Rejected: " + why);
            requests.update(r);
            return null;
        });
    }

    // ================================================================== 3. Blood bank admin -> Lab

    /** Accepts a supply order and asks the laboratory to crossmatch units (also used to retry after a failed test). */
    public WorkRequest acceptAndSendToLab(Session s, WorkRequest request, String note) {
        requireRole(s, RoleType.BLOOD_BANK_ADMIN);
        String message = Validation.maxLength(blankToNull(note), 500, "Note");
        return Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.BLOOD_SUPPLY_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.PENDING, RequestStatus.ACCEPTED);
            if (hasOpenChild(r, RequestType.CROSSMATCH_TEST_REQUEST)) {
                throw new ValidationException("A crossmatch test is already open for request #" + r.getId() + ".");
            }
            Organization lab = organization(s.getEnterpriseId(), OrganizationType.LAB);
            r.transitionTo(RequestStatus.ACCEPTED);
            r.setReceiverId(s.getUserId());
            r.setResult("Accepted; sent to laboratory for crossmatch.");
            requests.update(r);

            CrossmatchTestRequest test = new CrossmatchTestRequest();
            test.setSenderId(s.getUserId());
            test.setFromOrgId(s.getOrganizationId());
            test.setToOrgId(lab.getId());
            test.setParentId(r.getId());
            test.setPatientId(r.getPatientId());
            test.setBloodType(r.getBloodType());
            test.setComponent(r.getComponent());
            test.setUnitsRequested(r.getUnitsRequested());
            test.setUrgency(r.getUrgency());
            test.setMessage(message == null ? "Select and crossmatch " + r.getSummary() + " for "
                    + r.getFromEnterpriseName() + "." : message);
            return requests.create(test);
        });
    }

    public void rejectSupplyRequest(Session s, WorkRequest request, String reason) {
        requireRole(s, RoleType.BLOOD_BANK_ADMIN);
        String why = Validation.maxLength(Validation.required(reason, "Reason"), 450, "Reason");
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.BLOOD_SUPPLY_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.PENDING, RequestStatus.ACCEPTED, RequestStatus.READY);
            if (hasOpenChild(r, RequestType.CROSSMATCH_TEST_REQUEST)) {
                throw new ValidationException("The laboratory is still working on this request.");
            }
            for (BloodUnit u : units.findReservedFor(r.getId())) {
                units.updateStatus(u.getId(), UnitStatus.AVAILABLE, null, "Released: supply request rejected.");
            }
            r.transitionTo(RequestStatus.REJECTED);
            r.setReceiverId(s.getUserId());
            r.setResult("Rejected by blood bank: " + why);
            requests.update(r);
            failParent(r, "Blood bank could not supply: " + why);
            return null;
        });
    }

    // ================================================================== 4. Lab technician

    public void startCrossmatch(Session s, WorkRequest request) {
        requireRole(s, RoleType.LAB_TECHNICIAN);
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.CROSSMATCH_TEST_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.PENDING);
            r.transitionTo(RequestStatus.IN_PROGRESS);
            r.setReceiverId(s.getUserId());
            r.setResult("Testing started.");
            requests.update(r);
            return null;
        });
    }

    public void completeCrossmatch(Session s, WorkRequest request, List<BloodUnit> selected, String note) {
        requireRole(s, RoleType.LAB_TECHNICIAN);
        String extra = Validation.maxLength(blankToNull(note), 200, "Note");
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.CROSSMATCH_TEST_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.IN_PROGRESS);
            requireAssignee(s, r);
            if (selected == null || selected.size() != r.getUnitsRequested()) {
                throw new ValidationException("Select exactly " + r.getUnitsRequested() + " compatible unit(s).");
            }
            WorkRequest supply = requests.findById(r.getParentId())
                    .orElseThrow(() -> new ValidationException("The supply request no longer exists."));
            requireStatus(supply, RequestStatus.ACCEPTED);
            StringBuilder codes = new StringBuilder();
            for (BloodUnit chosen : selected) {
                BloodUnit u = units.findById(chosen.getId())
                        .orElseThrow(() -> new ValidationException("Unit " + chosen.getUnitCode() + " no longer exists."));
                if (u.getEnterpriseId() != s.getEnterpriseId() || !u.isUsableFor(r.getBloodType(), r.getComponent())) {
                    throw new ValidationException("Unit " + u.getUnitCode() + " is no longer available or compatible.");
                }
                units.updateStatus(u.getId(), UnitStatus.RESERVED, supply.getId(),
                        "Crossmatch compatible for request #" + supply.getId() + ".");
                codes.append(codes.length() == 0 ? "" : ", ").append(u.getUnitCode());
            }
            r.transitionTo(RequestStatus.COMPLETED);
            r.setResult("Crossmatch compatible. Reserved: " + codes + (extra == null ? "" : ". " + extra));
            requests.update(r);
            supply.transitionTo(RequestStatus.READY);
            supply.setResult("Lab reserved units " + codes + ". Ready to dispatch.");
            requests.update(supply);
            return null;
        });
    }

    public void failCrossmatch(Session s, WorkRequest request, String reason) {
        requireRole(s, RoleType.LAB_TECHNICIAN);
        String why = Validation.maxLength(Validation.required(reason, "Reason"), 400, "Reason");
        Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.CROSSMATCH_TEST_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.IN_PROGRESS);
            requireAssignee(s, r);
            r.transitionTo(RequestStatus.FAILED);
            r.setResult("Crossmatch failed: " + why);
            requests.update(r);
            requests.findById(r.getParentId()).ifPresent(supply -> {
                supply.setResult("Lab could not complete crossmatch: " + why
                        + " -- resend to lab once stock is available, or reject.");
                requests.update(supply);
            });
            return null;
        });
    }

    // ================================================================== 5. Blood bank -> Hospital (delivery)

    public WorkRequest dispatch(Session s, WorkRequest request, String note) {
        requireRole(s, RoleType.BLOOD_BANK_ADMIN);
        String extra = Validation.maxLength(blankToNull(note), 200, "Courier note");
        return Database.inTransaction(c -> {
            WorkRequest r = reload(request, RequestType.BLOOD_SUPPLY_REQUEST);
            requireAddressedTo(s, r);
            requireStatus(r, RequestStatus.READY);
            List<BloodUnit> reserved = units.findReservedFor(r.getId());
            if (reserved.isEmpty()) {
                throw new ValidationException("No units are reserved for request #" + r.getId() + ".");
            }
            String codes = reserved.stream().map(BloodUnit::getUnitCode).collect(Collectors.joining(", "));
            for (BloodUnit u : reserved) {
                units.updateStatus(u.getId(), UnitStatus.DISPATCHED, r.getId(), "Dispatched to " + r.getFromEnterpriseName());
            }
            r.transitionTo(RequestStatus.DISPATCHED);
            r.setResult("Dispatched units " + codes + ".");
            requests.update(r);

            BloodDeliveryRequest delivery = new BloodDeliveryRequest();
            delivery.setSenderId(s.getUserId());
            delivery.setFromOrgId(s.getOrganizationId());
            delivery.setToOrgId(r.getFromOrgId());
            delivery.setParentId(r.getId());
            delivery.setPatientId(r.getPatientId());
            delivery.setBloodType(r.getBloodType());
            delivery.setComponent(r.getComponent());
            delivery.setUnitsRequested(reserved.size());
            delivery.setUrgency(r.getUrgency());
            delivery.setMessage("Units: " + codes + (extra == null ? "" : ". " + extra));
            return requests.create(delivery);
        });
    }

    public void confirmDelivery(Session s, WorkRequest request) {
        requireRole(s, RoleType.HOSPITAL_ADMIN);
        Database.inTransaction(c -> {
            WorkRequest d = reload(request, RequestType.BLOOD_DELIVERY_REQUEST);
            requireAddressedTo(s, d);
            requireStatus(d, RequestStatus.IN_TRANSIT);
            d.transitionTo(RequestStatus.RECEIVED);
            d.setReceiverId(s.getUserId());
            d.setResult("Received and verified at " + s.getEnterpriseName() + ".");
            requests.update(d);

            WorkRequest supply = requests.findById(d.getParentId())
                    .orElseThrow(() -> new ValidationException("The supply request no longer exists."));
            for (BloodUnit u : units.findReservedFor(supply.getId())) {
                units.updateStatus(u.getId(), UnitStatus.DELIVERED, supply.getId(), "Delivered to " + s.getEnterpriseName());
            }
            supply.transitionTo(RequestStatus.COMPLETED);
            supply.setResult("Delivered and received by " + s.getUser().getDisplayName() + ".");
            requests.update(supply);

            if (supply.getParentId() != null) {
                requests.findById(supply.getParentId()).ifPresent(patientRequest -> {
                    if (patientRequest.isOpen()) {
                        patientRequest.transitionTo(RequestStatus.FULFILLED);
                        patientRequest.setResult("Blood received from " + supply.getToEnterpriseName()
                                + ". Ready for transfusion.");
                        requests.update(patientRequest);
                    }
                });
            }
            return null;
        });
    }

    // ================================================================== helpers

    private WorkRequest reload(WorkRequest r, RequestType expected) {
        Validation.selected(r, "a request");
        WorkRequest current = requests.findById(r.getId())
                .orElseThrow(() -> new ValidationException("Request #" + r.getId() + " no longer exists."));
        if (current.getType() != expected) {
            throw new ValidationException("Request #" + r.getId() + " is not a " + expected + ".");
        }
        return current;
    }

    private Organization organization(int enterpriseId, OrganizationType type) {
        return organizations.findByEnterpriseAndType(enterpriseId, type).orElseThrow(() ->
                new ValidationException("The enterprise has no '" + type.getDefaultName()
                        + "' organization. Ask the system administrator to restore it."));
    }

    private boolean hasOpenChild(WorkRequest r, RequestType type) {
        return requests.findChildren(r.getId(), type).stream().anyMatch(WorkRequest::isOpen);
    }

    private void failParent(WorkRequest supply, String reason) {
        if (supply.getParentId() == null) {
            return;
        }
        requests.findById(supply.getParentId()).ifPresent(parent -> {
            if (parent.isOpen()) {
                parent.transitionTo(RequestStatus.FAILED);
                parent.setResult(reason);
                requests.update(parent);
            }
        });
    }

    private static void requireRole(Session s, RoleType role) {
        if (s.getRole() != role) {
            throw new ValidationException("Only a " + role + " can perform this action.");
        }
    }

    private static void requireAddressedTo(Session s, WorkRequest r) {
        if (r.getToOrgId() != s.getOrganizationId()) {
            throw new ValidationException("Request #" + r.getId() + " is not addressed to your organization.");
        }
    }

    private static void requireAssignee(Session s, WorkRequest r) {
        if (r.getReceiverId() == null || r.getReceiverId() != s.getUserId()) {
            throw new ValidationException("Request #" + r.getId() + " is assigned to " + r.getReceiverName() + ".");
        }
    }

    private static void requireStatus(WorkRequest r, RequestStatus... allowed) {
        for (RequestStatus st : allowed) {
            if (r.getStatus() == st) {
                return;
            }
        }
        throw new ValidationException("Request #" + r.getId() + " is " + r.getStatus()
                + "; this action is not possible any more. Refresh to see the latest state.");
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
