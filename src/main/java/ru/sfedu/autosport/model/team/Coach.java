package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code Coach} of the Autosport team management system.
 */
public class Coach extends TeamMember {

    private String trainingFocus;
    private String coachingLicense;

    public Coach() {
        super();
    }

    public Coach(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String trainingFocus, String coachingLicense) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.trainingFocus = trainingFocus;
        this.coachingLicense = coachingLicense;
    }

    public String getTrainingFocus() {
        return trainingFocus;
    }

    public void setTrainingFocus(String trainingFocus) {
        this.trainingFocus = trainingFocus;
    }

    public String getCoachingLicense() {
        return coachingLicense;
    }

    public void setCoachingLicense(String coachingLicense) {
        this.coachingLicense = coachingLicense;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Coach that = (Coach) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(trainingFocus, that.trainingFocus) && Objects.equals(coachingLicense, that.coachingLicense);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), trainingFocus, coachingLicense);
    }

    @Override
    public String toString() {
        return "Coach{" +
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
                ", trainingFocus=" + trainingFocus +
                ", coachingLicense=" + coachingLicense
                + '}';
    }
}
