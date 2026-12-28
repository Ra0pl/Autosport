package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code MedicalStaff} of the Autosport team management system.
 */
public class MedicalStaff extends TeamMember {

    private String medicalSpecialty;
    private String medicalLicenseId;
    private boolean emergencyCertified;

    public MedicalStaff() {
        super();
    }

    public MedicalStaff(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String medicalSpecialty, String medicalLicenseId, boolean emergencyCertified) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.medicalSpecialty = medicalSpecialty;
        this.medicalLicenseId = medicalLicenseId;
        this.emergencyCertified = emergencyCertified;
    }

    public String getMedicalSpecialty() {
        return medicalSpecialty;
    }

    public void setMedicalSpecialty(String medicalSpecialty) {
        this.medicalSpecialty = medicalSpecialty;
    }

    public String getMedicalLicenseId() {
        return medicalLicenseId;
    }

    public void setMedicalLicenseId(String medicalLicenseId) {
        this.medicalLicenseId = medicalLicenseId;
    }

    public boolean isEmergencyCertified() {
        return emergencyCertified;
    }

    public void setEmergencyCertified(boolean emergencyCertified) {
        this.emergencyCertified = emergencyCertified;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MedicalStaff that = (MedicalStaff) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(medicalSpecialty, that.medicalSpecialty) && Objects.equals(medicalLicenseId, that.medicalLicenseId) && emergencyCertified == that.emergencyCertified;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), medicalSpecialty, medicalLicenseId, emergencyCertified);
    }

    @Override
    public String toString() {
        return "MedicalStaff{" +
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
                ", medicalSpecialty=" + medicalSpecialty +
                ", medicalLicenseId=" + medicalLicenseId +
                ", emergencyCertified=" + emergencyCertified
                + '}';
    }
}
