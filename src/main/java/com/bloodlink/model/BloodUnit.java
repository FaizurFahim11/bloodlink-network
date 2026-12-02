package com.bloodlink.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A single bag of a blood component in a blood bank's inventory. */
public class BloodUnit extends Entity {

    private int enterpriseId;
    private String unitCode;
    private Integer donorId;
    private String donorName;
    private BloodType bloodType;
    private Component component;
    private int volumeMl;
    private LocalDate collectedOn;
    private LocalDate expiresOn;
    private UnitStatus status = UnitStatus.QUARANTINE;
    private Integer reservedForRequestId;
    private String notes;

    public boolean isExpired() {
        return expiresOn != null && expiresOn.isBefore(LocalDate.now());
    }

    public long getDaysToExpiry() {
        return expiresOn == null ? 0 : ChronoUnit.DAYS.between(LocalDate.now(), expiresOn);
    }

    /** True when the unit can be allocated to a recipient of the given type. */
    public boolean isUsableFor(BloodType recipient, Component wanted) {
        return status == UnitStatus.AVAILABLE && !isExpired() && component == wanted
                && bloodType.canDonateTo(recipient, wanted);
    }

    public int getEnterpriseId() {
        return enterpriseId;
    }

    public void setEnterpriseId(int enterpriseId) {
        this.enterpriseId = enterpriseId;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public void setUnitCode(String unitCode) {
        this.unitCode = unitCode;
    }

    public Integer getDonorId() {
        return donorId;
    }

    public void setDonorId(Integer donorId) {
        this.donorId = donorId;
    }

    public String getDonorName() {
        return donorName;
    }

    public void setDonorName(String donorName) {
        this.donorName = donorName;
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

    public int getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(int volumeMl) {
        this.volumeMl = volumeMl;
    }

    public LocalDate getCollectedOn() {
        return collectedOn;
    }

    public void setCollectedOn(LocalDate collectedOn) {
        this.collectedOn = collectedOn;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public UnitStatus getStatus() {
        return status;
    }

    public void setStatus(UnitStatus status) {
        this.status = status;
    }

    public Integer getReservedForRequestId() {
        return reservedForRequestId;
    }

    public void setReservedForRequestId(Integer reservedForRequestId) {
        this.reservedForRequestId = reservedForRequestId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        return unitCode + " " + bloodType + " " + component;
    }
}
