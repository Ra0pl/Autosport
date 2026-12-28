package ru.sfedu.autosport.model.fleet;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import ru.sfedu.autosport.model.fleet.TireCompound;

/**
 * Domain entity {@code TireSet} of the Autosport team management system.
 */
public class TireSet {

    private Long id;
    private String setCode;
    private TireCompound compound;
    private LocalDate receivedDate;
    private double wearPercent;
    private double treadDepthMm;
    private int heatCyclesCount;
    private double totalMileageKm;
    private TireSetStatus status;
    private Long carId;
    private Long supplyOrderId;
    private List<Long> maintenanceRecordIds = new ArrayList<>();

    public TireSet() {
    }

    public TireSet(Long id, String setCode, TireCompound compound, LocalDate receivedDate, double wearPercent, double treadDepthMm, int heatCyclesCount, double totalMileageKm, TireSetStatus status, Long carId, Long supplyOrderId, List<Long> maintenanceRecordIds) {
        this.id = id;
        this.setCode = setCode;
        this.compound = compound;
        this.receivedDate = receivedDate;
        this.wearPercent = wearPercent;
        this.treadDepthMm = treadDepthMm;
        this.heatCyclesCount = heatCyclesCount;
        this.totalMileageKm = totalMileageKm;
        this.status = status;
        this.carId = carId;
        this.supplyOrderId = supplyOrderId;
        this.maintenanceRecordIds = maintenanceRecordIds;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSetCode() {
        return setCode;
    }

    public void setSetCode(String setCode) {
        this.setCode = setCode;
    }

    public TireCompound getCompound() {
        return compound;
    }

    public void setCompound(TireCompound compound) {
        this.compound = compound;
    }

    public LocalDate getReceivedDate() {
        return receivedDate;
    }

    public void setReceivedDate(LocalDate receivedDate) {
        this.receivedDate = receivedDate;
    }

    public double getWearPercent() {
        return wearPercent;
    }

    public void setWearPercent(double wearPercent) {
        this.wearPercent = wearPercent;
    }

    public double getTreadDepthMm() {
        return treadDepthMm;
    }

    public void setTreadDepthMm(double treadDepthMm) {
        this.treadDepthMm = treadDepthMm;
    }

    public int getHeatCyclesCount() {
        return heatCyclesCount;
    }

    public void setHeatCyclesCount(int heatCyclesCount) {
        this.heatCyclesCount = heatCyclesCount;
    }

    public double getTotalMileageKm() {
        return totalMileageKm;
    }

    public void setTotalMileageKm(double totalMileageKm) {
        this.totalMileageKm = totalMileageKm;
    }

    public TireSetStatus getStatus() {
        return status;
    }

    public void setStatus(TireSetStatus status) {
        this.status = status;
    }

    public Long getCarId() {
        return carId;
    }

    public void setCarId(Long carId) {
        this.carId = carId;
    }

    public Long getSupplyOrderId() {
        return supplyOrderId;
    }

    public void setSupplyOrderId(Long supplyOrderId) {
        this.supplyOrderId = supplyOrderId;
    }

    public List<Long> getMaintenanceRecordIds() {
        return maintenanceRecordIds;
    }

    public void setMaintenanceRecordIds(List<Long> maintenanceRecordIds) {
        this.maintenanceRecordIds = maintenanceRecordIds;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TireSet that = (TireSet) o;
        return Objects.equals(id, that.id) && Objects.equals(setCode, that.setCode) && Objects.equals(compound, that.compound) && Objects.equals(receivedDate, that.receivedDate) && wearPercent == that.wearPercent && treadDepthMm == that.treadDepthMm && heatCyclesCount == that.heatCyclesCount && totalMileageKm == that.totalMileageKm && Objects.equals(status, that.status) && Objects.equals(carId, that.carId) && Objects.equals(supplyOrderId, that.supplyOrderId) && Objects.equals(maintenanceRecordIds, that.maintenanceRecordIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, setCode, compound, receivedDate, wearPercent, treadDepthMm, heatCyclesCount, totalMileageKm, status, carId, supplyOrderId, maintenanceRecordIds);
    }

    @Override
    public String toString() {
        return "TireSet{" +
                "id=" + id +
                ", setCode=" + setCode +
                ", compound=" + compound +
                ", receivedDate=" + receivedDate +
                ", wearPercent=" + wearPercent +
                ", treadDepthMm=" + treadDepthMm +
                ", heatCyclesCount=" + heatCyclesCount +
                ", totalMileageKm=" + totalMileageKm +
                ", status=" + status +
                ", carId=" + carId +
                ", supplyOrderId=" + supplyOrderId +
                ", maintenanceRecordIds=" + maintenanceRecordIds
                + '}';
    }
}
