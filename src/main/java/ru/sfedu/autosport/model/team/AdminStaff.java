package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code AdminStaff} of the Autosport team management system.
 */
public class AdminStaff extends TeamMember {

    private String department;
    private String positionTitle;
    private String accessLevel;

    public AdminStaff() {
        super();
    }

    public AdminStaff(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId, String department, String positionTitle, String accessLevel) {
        super(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
        this.department = department;
        this.positionTitle = positionTitle;
        this.accessLevel = accessLevel;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public String getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(String accessLevel) {
        this.accessLevel = accessLevel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AdminStaff that = (AdminStaff) o;
        return Objects.equals(getId(), that.getId()) && Objects.equals(getFirstName(), that.getFirstName()) && Objects.equals(getLastName(), that.getLastName()) && Objects.equals(getMiddleName(), that.getMiddleName()) && Objects.equals(getBirthDate(), that.getBirthDate()) && Objects.equals(getNationality(), that.getNationality()) && Objects.equals(getPhone(), that.getPhone()) && Objects.equals(getEmail(), that.getEmail()) && Objects.equals(getHireDate(), that.getHireDate()) && getExperienceYears() == that.getExperienceYears() && getSalary() == that.getSalary() && isActive() == that.isActive() && Objects.equals(getTeamId(), that.getTeamId()) && Objects.equals(department, that.department) && Objects.equals(positionTitle, that.positionTitle) && Objects.equals(accessLevel, that.accessLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getFirstName(), getLastName(), getMiddleName(), getBirthDate(), getNationality(), getPhone(), getEmail(), getHireDate(), getExperienceYears(), getSalary(), isActive(), getTeamId(), department, positionTitle, accessLevel);
    }

    @Override
    public String toString() {
        return "AdminStaff{" +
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
                ", department=" + department +
                ", positionTitle=" + positionTitle +
                ", accessLevel=" + accessLevel
                + '}';
    }
}
