package ru.sfedu.autosport.model.team;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code TeamMember} of the Autosport team management system.
 */
public abstract class TeamMember {

    private Long id;
    private String firstName;
    private String lastName;
    private String middleName;
    private LocalDate birthDate;
    private String nationality;
    private String phone;
    private String email;
    private LocalDate hireDate;
    private int experienceYears;
    private double salary;
    private boolean isActive;
    private Long teamId;

    public TeamMember() {
    }

    public TeamMember(Long id, String firstName, String lastName, String middleName, LocalDate birthDate, String nationality, String phone, String email, LocalDate hireDate, int experienceYears, double salary, boolean isActive, Long teamId) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.middleName = middleName;
        this.birthDate = birthDate;
        this.nationality = nationality;
        this.phone = phone;
        this.email = email;
        this.hireDate = hireDate;
        this.experienceYears = experienceYears;
        this.salary = salary;
        this.isActive = isActive;
        this.teamId = teamId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getNationality() {
        return nationality;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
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

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TeamMember that = (TeamMember) o;
        return Objects.equals(id, that.id) && Objects.equals(firstName, that.firstName) && Objects.equals(lastName, that.lastName) && Objects.equals(middleName, that.middleName) && Objects.equals(birthDate, that.birthDate) && Objects.equals(nationality, that.nationality) && Objects.equals(phone, that.phone) && Objects.equals(email, that.email) && Objects.equals(hireDate, that.hireDate) && experienceYears == that.experienceYears && salary == that.salary && isActive == that.isActive && Objects.equals(teamId, that.teamId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, firstName, lastName, middleName, birthDate, nationality, phone, email, hireDate, experienceYears, salary, isActive, teamId);
    }

    @Override
    public String toString() {
        return "TeamMember{" +
                "id=" + id +
                ", firstName=" + firstName +
                ", lastName=" + lastName +
                ", middleName=" + middleName +
                ", birthDate=" + birthDate +
                ", nationality=" + nationality +
                ", phone=" + phone +
                ", email=" + email +
                ", hireDate=" + hireDate +
                ", experienceYears=" + experienceYears +
                ", salary=" + salary +
                ", isActive=" + isActive +
                ", teamId=" + teamId
                + '}';
    }
}
