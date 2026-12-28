package ru.sfedu.autosport.model.fleet;

import java.util.Objects;

/**
 * Domain entity {@code Car} of the Autosport team management system.
 */
public class Car {

    private Long id;
    private String chassisNumber;
    private String model;
    private String manufacturer;
    private String engineModel;
    private int horsePower;
    private double weightKg;
    private double mileageKm;
    private CarRole role;
    private CarStatus status;
    private Long teamId;

    public Car() {
    }

    public Car(Long id, String chassisNumber, String model, String manufacturer, String engineModel, int horsePower, double weightKg, double mileageKm, CarRole role, CarStatus status, Long teamId) {
        this.id = id;
        this.chassisNumber = chassisNumber;
        this.model = model;
        this.manufacturer = manufacturer;
        this.engineModel = engineModel;
        this.horsePower = horsePower;
        this.weightKg = weightKg;
        this.mileageKm = mileageKm;
        this.role = role;
        this.status = status;
        this.teamId = teamId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChassisNumber() {
        return chassisNumber;
    }

    public void setChassisNumber(String chassisNumber) {
        this.chassisNumber = chassisNumber;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getEngineModel() {
        return engineModel;
    }

    public void setEngineModel(String engineModel) {
        this.engineModel = engineModel;
    }

    public int getHorsePower() {
        return horsePower;
    }

    public void setHorsePower(int horsePower) {
        this.horsePower = horsePower;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(double weightKg) {
        this.weightKg = weightKg;
    }

    public double getMileageKm() {
        return mileageKm;
    }

    public void setMileageKm(double mileageKm) {
        this.mileageKm = mileageKm;
    }

    public CarRole getRole() {
        return role;
    }

    public void setRole(CarRole role) {
        this.role = role;
    }

    public CarStatus getStatus() {
        return status;
    }

    public void setStatus(CarStatus status) {
        this.status = status;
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
        Car that = (Car) o;
        return Objects.equals(id, that.id) && Objects.equals(chassisNumber, that.chassisNumber) && Objects.equals(model, that.model) && Objects.equals(manufacturer, that.manufacturer) && Objects.equals(engineModel, that.engineModel) && horsePower == that.horsePower && weightKg == that.weightKg && mileageKm == that.mileageKm && Objects.equals(role, that.role) && Objects.equals(status, that.status) && Objects.equals(teamId, that.teamId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, chassisNumber, model, manufacturer, engineModel, horsePower, weightKg, mileageKm, role, status, teamId);
    }

    @Override
    public String toString() {
        return "Car{" +
                "id=" + id +
                ", chassisNumber=" + chassisNumber +
                ", model=" + model +
                ", manufacturer=" + manufacturer +
                ", engineModel=" + engineModel +
                ", horsePower=" + horsePower +
                ", weightKg=" + weightKg +
                ", mileageKm=" + mileageKm +
                ", role=" + role +
                ", status=" + status +
                ", teamId=" + teamId
                + '}';
    }
}
