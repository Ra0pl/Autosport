package ru.sfedu.autosport.model.finance;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code FinancialTransaction} of the Autosport team management system.
 */
public class FinancialTransaction {

    private Long id;
    private LocalDate transactionDate;
    private TransactionType type;
    private FinanceCategory category;
    private double amount;
    private String currency;
    private String invoiceNumber;
    private String description;
    private Long teamId;
    private Long supplyOrderId;

    public FinancialTransaction() {
    }

    public FinancialTransaction(Long id, LocalDate transactionDate, TransactionType type, FinanceCategory category, double amount, String currency, String invoiceNumber, String description, Long teamId, Long supplyOrderId) {
        this.id = id;
        this.transactionDate = transactionDate;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.currency = currency;
        this.invoiceNumber = invoiceNumber;
        this.description = description;
        this.teamId = teamId;
        this.supplyOrderId = supplyOrderId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public FinanceCategory getCategory() {
        return category;
    }

    public void setCategory(FinanceCategory category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public Long getSupplyOrderId() {
        return supplyOrderId;
    }

    public void setSupplyOrderId(Long supplyOrderId) {
        this.supplyOrderId = supplyOrderId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        FinancialTransaction that = (FinancialTransaction) o;
        return Objects.equals(id, that.id) && Objects.equals(transactionDate, that.transactionDate) && Objects.equals(type, that.type) && Objects.equals(category, that.category) && amount == that.amount && Objects.equals(currency, that.currency) && Objects.equals(invoiceNumber, that.invoiceNumber) && Objects.equals(description, that.description) && Objects.equals(teamId, that.teamId) && Objects.equals(supplyOrderId, that.supplyOrderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, transactionDate, type, category, amount, currency, invoiceNumber, description, teamId, supplyOrderId);
    }

    @Override
    public String toString() {
        return "FinancialTransaction{" +
                "id=" + id +
                ", transactionDate=" + transactionDate +
                ", type=" + type +
                ", category=" + category +
                ", amount=" + amount +
                ", currency=" + currency +
                ", invoiceNumber=" + invoiceNumber +
                ", description=" + description +
                ", teamId=" + teamId +
                ", supplyOrderId=" + supplyOrderId
                + '}';
    }
}
