package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code Mechanic} of the Autosport team management system.
 */
public class Mechanic extends TeamMember {

    private String pitStopRole;
    private int assignedGarageBay;
    private String toolCertification;

    public Mechanic() {
        super();
    }

    public Mechanic(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String pitStopRole, int assignedGarageBay, String toolCertification) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.pitStopRole = pitStopRole;
        this.assignedGarageBay = assignedGarageBay;
        this.toolCertification = toolCertification;
    }

    public String getPitStopRole() {
        return pitStopRole;
    }

    public void setPitStopRole(String pitStopRole) {
        this.pitStopRole = pitStopRole;
    }

    public int getAssignedGarageBay() {
        return assignedGarageBay;
    }

    public void setAssignedGarageBay(int assignedGarageBay) {
        this.assignedGarageBay = assignedGarageBay;
    }

    public String getToolCertification() {
        return toolCertification;
    }

    public void setToolCertification(String toolCertification) {
        this.toolCertification = toolCertification;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Mechanic that = (Mechanic) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(pitStopRole, that.pitStopRole) && assignedGarageBay == that.assignedGarageBay && Objects.equals(toolCertification, that.toolCertification);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), pitStopRole, assignedGarageBay, toolCertification);
    }

    @Override
    public String toString() {
        return "Mechanic{" +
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
                ", pitStopRole=" + pitStopRole +
                ", assignedGarageBay=" + assignedGarageBay +
                ", toolCertification=" + toolCertification
                + '}';
    }
}
