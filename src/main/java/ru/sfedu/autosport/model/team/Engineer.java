package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code Engineer} of the Autosport team management system.
 */
public class Engineer extends TeamMember {

    private String specialization;
    private String certificationLevel;
    private boolean isTireSpecialist;

    public Engineer() {
        super();
    }

    public Engineer(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String specialization, String certificationLevel, boolean isTireSpecialist) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.specialization = specialization;
        this.certificationLevel = certificationLevel;
        this.isTireSpecialist = isTireSpecialist;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getCertificationLevel() {
        return certificationLevel;
    }

    public void setCertificationLevel(String certificationLevel) {
        this.certificationLevel = certificationLevel;
    }

    public boolean isTireSpecialist() {
        return isTireSpecialist;
    }

    public void setTireSpecialist(boolean isTireSpecialist) {
        this.isTireSpecialist = isTireSpecialist;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Engineer that = (Engineer) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(specialization, that.specialization) && Objects.equals(certificationLevel, that.certificationLevel) && isTireSpecialist == that.isTireSpecialist;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), specialization, certificationLevel, isTireSpecialist);
    }

    @Override
    public String toString() {
        return "Engineer{" +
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
                ", specialization=" + specialization +
                ", certificationLevel=" + certificationLevel +
                ", isTireSpecialist=" + isTireSpecialist
                + '}';
    }
}
