package ru.sfedu.autosport.model.fleet;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code MaintenanceRecord} of the Autosport team management system.
 */
public class MaintenanceRecord {

    private Long id;
    private String maintenanceType;
    private LocalDate scheduledDate;
    private LocalDate completedDate;
    private String workDescription;
    private boolean wheelAlignmentChecked;
    private double laborHours;
    private MaintenanceStatus status;
    private Long carId;
    private Long mechanicId;

    public MaintenanceRecord() {
    }

    public MaintenanceRecord(Long id, String maintenanceType, LocalDate scheduledDate, LocalDate completedDate, String workDescription, boolean wheelAlignmentChecked, double laborHours, MaintenanceStatus status, Long carId, Long mechanicId) {
        this.id = id;
        this.maintenanceType = maintenanceType;
        this.scheduledDate = scheduledDate;
        this.completedDate = completedDate;
        this.workDescription = workDescription;
        this.wheelAlignmentChecked = wheelAlignmentChecked;
        this.laborHours = laborHours;
        this.status = status;
        this.carId = carId;
        this.mechanicId = mechanicId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMaintenanceType() {
        return maintenanceType;
    }

    public void setMaintenanceType(String maintenanceType) {
        this.maintenanceType = maintenanceType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public LocalDate getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate = completedDate;
    }

    public String getWorkDescription() {
        return workDescription;
    }

    public void setWorkDescription(String workDescription) {
        this.workDescription = workDescription;
    }

    public boolean isWheelAlignmentChecked() {
        return wheelAlignmentChecked;
    }

    public void setWheelAlignmentChecked(boolean wheelAlignmentChecked) {
        this.wheelAlignmentChecked = wheelAlignmentChecked;
    }

    public double getLaborHours() {
        return laborHours;
    }

    public void setLaborHours(double laborHours) {
        this.laborHours = laborHours;
    }

    public MaintenanceStatus getStatus() {
        return status;
    }

    public void setStatus(MaintenanceStatus status) {
        this.status = status;
    }

    public Long getCarId() {
        return carId;
    }

    public void setCarId(Long carId) {
        this.carId = carId;
    }

    public Long getMechanicId() {
        return mechanicId;
    }

    public void setMechanicId(Long mechanicId) {
        this.mechanicId = mechanicId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MaintenanceRecord that = (MaintenanceRecord) o;
        return Objects.equals(id, that.id) && Objects.equals(maintenanceType, that.maintenanceType) && Objects.equals(scheduledDate, that.scheduledDate) && Objects.equals(completedDate, that.completedDate) && Objects.equals(workDescription, that.workDescription) && wheelAlignmentChecked == that.wheelAlignmentChecked && laborHours == that.laborHours && Objects.equals(status, that.status) && Objects.equals(carId, that.carId) && Objects.equals(mechanicId, that.mechanicId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, maintenanceType, scheduledDate, completedDate, workDescription, wheelAlignmentChecked, laborHours, status, carId, mechanicId);
    }

    @Override
    public String toString() {
        return "MaintenanceRecord{" +
                "id=" + id +
                ", maintenanceType=" + maintenanceType +
                ", scheduledDate=" + scheduledDate +
                ", completedDate=" + completedDate +
                ", workDescription=" + workDescription +
                ", wheelAlignmentChecked=" + wheelAlignmentChecked +
                ", laborHours=" + laborHours +
                ", status=" + status +
                ", carId=" + carId +
                ", mechanicId=" + mechanicId
                + '}';
    }
}
