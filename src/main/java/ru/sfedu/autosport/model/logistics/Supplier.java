package ru.sfedu.autosport.model.logistics;

import java.util.Objects;

/**
 * Domain entity {@code Supplier} of the Autosport team management system.
 */
public class Supplier {

    private Long id;
    private String companyName;
    private SupplyCategory supplyCategory;
    private String contactPerson;
    private String phone;
    private String email;
    private String country;
    private String contractNumber;

    public Supplier() {
    }

    public Supplier(Long id, String companyName, SupplyCategory supplyCategory, String contactPerson, String phone, String email, String country, String contractNumber) {
        this.id = id;
        this.companyName = companyName;
        this.supplyCategory = supplyCategory;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.country = country;
        this.contractNumber = contractNumber;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public SupplyCategory getSupplyCategory() {
        return supplyCategory;
    }

    public void setSupplyCategory(SupplyCategory supplyCategory) {
        this.supplyCategory = supplyCategory;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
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

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Supplier that = (Supplier) o;
        return Objects.equals(id, that.id) && Objects.equals(companyName, that.companyName) && Objects.equals(supplyCategory, that.supplyCategory) && Objects.equals(contactPerson, that.contactPerson) && Objects.equals(phone, that.phone) && Objects.equals(email, that.email) && Objects.equals(country, that.country) && Objects.equals(contractNumber, that.contractNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, companyName, supplyCategory, contactPerson, phone, email, country, contractNumber);
    }

    @Override
    public String toString() {
        return "Supplier{" +
                "id=" + id +
                ", companyName=" + companyName +
                ", supplyCategory=" + supplyCategory +
                ", contactPerson=" + contactPerson +
                ", phone=" + phone +
                ", email=" + email +
                ", country=" + country +
                ", contractNumber=" + contractNumber
                + '}';
    }
}
