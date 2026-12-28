package ru.sfedu.autosport.model.logistics;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code SupplyOrder} of the Autosport team management system.
 */
public class SupplyOrder {

    private Long id;
    private String orderNumber;
    private SupplyCategory category;
    private LocalDate orderDate;
    private LocalDate expectedDeliveryDate;
    private LocalDate actualDeliveryDate;
    private String itemDescription;
    private int quantity;
    private double unitPrice;
    private DeliveryStatus status;
    private Long teamId;
    private Long supplierId;

    public SupplyOrder() {
    }

    public SupplyOrder(Long id, String orderNumber, SupplyCategory category, LocalDate orderDate, LocalDate expectedDeliveryDate, LocalDate actualDeliveryDate, String itemDescription, int quantity, double unitPrice, DeliveryStatus status, Long teamId, Long supplierId) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.category = category;
        this.orderDate = orderDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.actualDeliveryDate = actualDeliveryDate;
        this.itemDescription = itemDescription;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.status = status;
        this.teamId = teamId;
        this.supplierId = supplierId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public SupplyCategory getCategory() {
        return category;
    }

    public void setCategory(SupplyCategory category) {
        this.category = category;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDate orderDate) {
        this.orderDate = orderDate;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public void setExpectedDeliveryDate(LocalDate expectedDeliveryDate) {
        this.expectedDeliveryDate = expectedDeliveryDate;
    }

    public LocalDate getActualDeliveryDate() {
        return actualDeliveryDate;
    }

    public void setActualDeliveryDate(LocalDate actualDeliveryDate) {
        this.actualDeliveryDate = actualDeliveryDate;
    }

    public String getItemDescription() {
        return itemDescription;
    }

    public void setItemDescription(String itemDescription) {
        this.itemDescription = itemDescription;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    /**
     * Derived attribute: total order amount = quantity * unit price.
     *
     * @return calculated total amount
     */
    public double getTotalAmount() {
        return quantity * unitPrice;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SupplyOrder that = (SupplyOrder) o;
        return Objects.equals(id, that.id) && Objects.equals(orderNumber, that.orderNumber) && Objects.equals(category, that.category) && Objects.equals(orderDate, that.orderDate) && Objects.equals(expectedDeliveryDate, that.expectedDeliveryDate) && Objects.equals(actualDeliveryDate, that.actualDeliveryDate) && Objects.equals(itemDescription, that.itemDescription) && quantity == that.quantity && unitPrice == that.unitPrice && Objects.equals(status, that.status) && Objects.equals(teamId, that.teamId) && Objects.equals(supplierId, that.supplierId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, orderNumber, category, orderDate, expectedDeliveryDate, actualDeliveryDate, itemDescription, quantity, unitPrice, status, teamId, supplierId);
    }

    @Override
    public String toString() {
        return "SupplyOrder{" +
                "id=" + id +
                ", orderNumber=" + orderNumber +
                ", category=" + category +
                ", orderDate=" + orderDate +
                ", expectedDeliveryDate=" + expectedDeliveryDate +
                ", actualDeliveryDate=" + actualDeliveryDate +
                ", itemDescription=" + itemDescription +
                ", quantity=" + quantity +
                ", unitPrice=" + unitPrice +
                ", status=" + status +
                ", teamId=" + teamId +
                ", supplierId=" + supplierId
                + '}';
    }
}
