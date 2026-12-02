package com.bloodlink.model;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;

/** Registered blood donor managed by a blood bank. */
public class Donor extends Person {

    /** Minimum days between whole-blood donations (FDA/AABB guidance). */
    public static final int DONATION_INTERVAL_DAYS = 56;

    private int enterpriseId;
    private LocalDate dateOfBirth;
    private Gender gender;
    private BloodType bloodType;
    private String phone;
    private String email;
    private LocalDate lastDonationDate;

    public int getAge() {
        return dateOfBirth == null ? 0 : Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    /** Next date the donor may donate again. */
    public LocalDate getNextEligibleDate() {
        return lastDonationDate == null ? LocalDate.now() : lastDonationDate.plusDays(DONATION_INTERVAL_DAYS);
    }

    public boolean isEligibleToday() {
        int age = getAge();
        return age >= 17 && age <= 75 && !LocalDate.now().isBefore(getNextEligibleDate());
    }

    public long getDaysUntilEligible() {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), getNextEligibleDate());
        return Math.max(0, days);
    }

    public int getEnterpriseId() {
        return enterpriseId;
    }

    public void setEnterpriseId(int enterpriseId) {
        this.enterpriseId = enterpriseId;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public BloodType getBloodType() {
        return bloodType;
    }

    public void setBloodType(BloodType bloodType) {
        this.bloodType = bloodType;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getLastDonationDate() {
        return lastDonationDate;
    }

    public void setLastDonationDate(LocalDate lastDonationDate) {
        this.lastDonationDate = lastDonationDate;
    }

    @Override
    public String toString() {
        return getFullName().trim() + " (" + bloodType + ")";
    }
}
