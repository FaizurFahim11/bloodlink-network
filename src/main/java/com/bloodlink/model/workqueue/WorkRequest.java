package com.bloodlink.model.workqueue;

import com.bloodlink.model.BloodType;
import com.bloodlink.model.Component;
import com.bloodlink.model.Entity;
import com.bloodlink.model.Urgency;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Base class of every message that moves work between organizations.
 * Each subclass defines its own route and the statuses it may move through.
 */
public abstract class WorkRequest extends Entity {

    private RequestStatus status;
    private Integer senderId;
    private Integer receiverId;
    private int fromOrgId;
    private int toOrgId;
    private Integer parentId;
    private Integer patientId;
    private BloodType bloodType;
    private Component component;
    private int unitsRequested;
    private Urgency urgency = Urgency.ROUTINE;
    private String message;
    private String result;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;

    // Display-only values populated by joins
    private String senderName;
    private String receiverName;
    private String fromOrgName;
    private String fromEnterpriseName;
    private int fromEnterpriseId;
    private String toOrgName;
    private String toEnterpriseName;
    private int toEnterpriseId;
    private String patientName;

    protected WorkRequest(RequestStatus initialStatus) {
        this.status = initialStatus;
    }

    public abstract RequestType getType();

    /** Statuses this request type may legally be in. */
    public abstract Set<RequestStatus> allowedStatuses();

    /** Human readable route, e.g. "Doctor -> Hospital Admin". */
    public abstract String getRoute();

    /** Moves the request to a new status, enforcing the type's life-cycle. */
    public void transitionTo(RequestStatus next) {
        if (!allowedStatuses().contains(next)) {
            throw new IllegalStateException(getType() + " cannot be set to " + next);
        }
        if (status != null && status.isTerminal()) {
            throw new IllegalStateException("Request #" + getId() + " is already " + status + ".");
        }
        this.status = next;
        if (next.isTerminal()) {
            this.resolvedAt = LocalDateTime.now();
        }
    }

    public boolean isOpen() {
        return status != null && !status.isTerminal();
    }

    public String getSummary() {
        return unitsRequested + " x " + bloodType + " " + component;
    }

    public RequestStatus getStatus() {
        return status;
    }

    /** Raw setter used when loading from the database (no life-cycle validation). */
    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public Integer getSenderId() {
        return senderId;
    }

    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    public Integer getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Integer receiverId) {
        this.receiverId = receiverId;
    }

    public int getFromOrgId() {
        return fromOrgId;
    }

    public void setFromOrgId(int fromOrgId) {
        this.fromOrgId = fromOrgId;
    }

    public int getToOrgId() {
        return toOrgId;
    }

    public void setToOrgId(int toOrgId) {
        this.toOrgId = toOrgId;
    }

    public Integer getParentId() {
        return parentId;
    }

    public void setParentId(Integer parentId) {
        this.parentId = parentId;
    }

    public Integer getPatientId() {
        return patientId;
    }

    public void setPatientId(Integer patientId) {
        this.patientId = patientId;
    }

    public BloodType getBloodType() {
        return bloodType;
    }

    public void setBloodType(BloodType bloodType) {
        this.bloodType = bloodType;
    }

    public Component getComponent() {
        return component;
    }

    public void setComponent(Component component) {
        this.component = component;
    }

    public int getUnitsRequested() {
        return unitsRequested;
    }

    public void setUnitsRequested(int unitsRequested) {
        this.unitsRequested = unitsRequested;
    }

    public Urgency getUrgency() {
        return urgency;
    }

    public void setUrgency(Urgency urgency) {
        this.urgency = urgency;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getFromOrgName() {
        return fromOrgName;
    }

    public void setFromOrgName(String fromOrgName) {
        this.fromOrgName = fromOrgName;
    }

    public String getFromEnterpriseName() {
        return fromEnterpriseName;
    }

    public void setFromEnterpriseName(String fromEnterpriseName) {
        this.fromEnterpriseName = fromEnterpriseName;
    }

    public int getFromEnterpriseId() {
        return fromEnterpriseId;
    }

    public void setFromEnterpriseId(int fromEnterpriseId) {
        this.fromEnterpriseId = fromEnterpriseId;
    }

    public String getToOrgName() {
        return toOrgName;
    }

    public void setToOrgName(String toOrgName) {
        this.toOrgName = toOrgName;
    }

    public String getToEnterpriseName() {
        return toEnterpriseName;
    }

    public void setToEnterpriseName(String toEnterpriseName) {
        this.toEnterpriseName = toEnterpriseName;
    }

    public int getToEnterpriseId() {
        return toEnterpriseId;
    }

    public void setToEnterpriseId(int toEnterpriseId) {
        this.toEnterpriseId = toEnterpriseId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    @Override
    public String toString() {
        return getType() + " #" + getId() + " (" + getSummary() + ")";
    }
}
