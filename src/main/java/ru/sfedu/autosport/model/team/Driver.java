package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;
import ru.sfedu.autosport.model.fleet.TireCompound;

/**
 * Domain entity {@code Driver} of the Autosport team management system.
 */
public class Driver extends TeamMember {

    private String licenseNumber;
    private LocalDate licenseExpiryDate;
    private int racingNumber;
    private double weightKg;
    private TireCompound preferredTireCompound;
    private int totalPoints;
    private int winsCount;
    private boolean medicalCleared;

    public Driver() {
        super();
    }

    public Driver(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String licenseNumber, LocalDate licenseExpiryDate, int racingNumber, double weightKg, TireCompound preferredTireCompound, int totalPoints, int winsCount, boolean medicalCleared) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.licenseNumber = licenseNumber;
        this.licenseExpiryDate = licenseExpiryDate;
        this.racingNumber = racingNumber;
        this.weightKg = weightKg;
        this.preferredTireCompound = preferredTireCompound;
        this.totalPoints = totalPoints;
        this.winsCount = winsCount;
        this.medicalCleared = medicalCleared;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public LocalDate getLicenseExpiryDate() {
        return licenseExpiryDate;
    }

    public void setLicenseExpiryDate(LocalDate licenseExpiryDate) {
        this.licenseExpiryDate = licenseExpiryDate;
    }

    public int getRacingNumber() {
        return racingNumber;
    }

    public void setRacingNumber(int racingNumber) {
        this.racingNumber = racingNumber;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(double weightKg) {
        this.weightKg = weightKg;
    }

    public TireCompound getPreferredTireCompound() {
        return preferredTireCompound;
    }

    public void setPreferredTireCompound(TireCompound preferredTireCompound) {
        this.preferredTireCompound = preferredTireCompound;
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public void setTotalPoints(int totalPoints) {
        this.totalPoints = totalPoints;
    }

    public int getWinsCount() {
        return winsCount;
    }

    public void setWinsCount(int winsCount) {
        this.winsCount = winsCount;
    }

    public boolean isMedicalCleared() {
        return medicalCleared;
    }

    public void setMedicalCleared(boolean medicalCleared) {
        this.medicalCleared = medicalCleared;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Driver that = (Driver) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(licenseNumber, that.licenseNumber) && Objects.equals(licenseExpiryDate, that.licenseExpiryDate) && racingNumber == that.racingNumber && weightKg == that.weightKg && Objects.equals(preferredTireCompound, that.preferredTireCompound) && totalPoints == that.totalPoints && winsCount == that.winsCount && medicalCleared == that.medicalCleared;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), licenseNumber, licenseExpiryDate, racingNumber, weightKg, preferredTireCompound, totalPoints, winsCount, medicalCleared);
    }

    @Override
    public String toString() {
        return "Driver{" +
                "id=" + getId() +
                ", firstName=" + getFirstName() +
                ", lastName=" + getLastName() +
                ", middleName=" + getMiddleName() +
                ", birthDate=" + getBirthDate() +
                ", nationality=" + getNationality() +
                ", phone=" + getPhone() +
                ", email=" + getEmail() +
                ", hireDate=" + getHireDate() +
                ", experienceYears=" + getExperienceYears() +
                ", salary=" + getSalary() +
                ", isActive=" + isActive() +
                ", teamId=" + getTeamId() +
                ", licenseNumber=" + licenseNumber +
                ", licenseExpiryDate=" + licenseExpiryDate +
                ", racingNumber=" + racingNumber +
                ", weightKg=" + weightKg +
                ", preferredTireCompound=" + preferredTireCompound +
                ", totalPoints=" + totalPoints +
                ", winsCount=" + winsCount +
                ", medicalCleared=" + medicalCleared
                + '}';
    }
}
