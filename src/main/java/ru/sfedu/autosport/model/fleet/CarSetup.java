package ru.sfedu.autosport.model.fleet;

import java.time.LocalDateTime;
import java.util.Objects;
import ru.sfedu.autosport.model.fleet.TireCompound;

/**
 * Domain entity {@code CarSetup} of the Autosport team management system.
 */
public class CarSetup {

    private Long id;
    private String versionTag;
    private String trackType;
    private TireCompound tireCompound;
    private double frontTirePressurePsi;
    private double rearTirePressurePsi;
    private double frontCamberDeg;
    private double rearCamberDeg;
    private double frontWingAngle;
    private double rearWingAngle;
    private double rideHeightMm;
    private LocalDateTime createdAt;
    private Long carId;
    private Long engineerId;

    public CarSetup() {
    }

    public CarSetup(Long id, String versionTag, String trackType, TireCompound tireCompound, double frontTirePressurePsi, double rearTirePressurePsi, double frontCamberDeg, double rearCamberDeg, double frontWingAngle, double rearWingAngle, double rideHeightMm, LocalDateTime createdAt, Long carId, Long engineerId) {
        this.id = id;
        this.versionTag = versionTag;
        this.trackType = trackType;
        this.tireCompound = tireCompound;
        this.frontTirePressurePsi = frontTirePressurePsi;
        this.rearTirePressurePsi = rearTirePressurePsi;
        this.frontCamberDeg = frontCamberDeg;
        this.rearCamberDeg = rearCamberDeg;
        this.frontWingAngle = frontWingAngle;
        this.rearWingAngle = rearWingAngle;
        this.rideHeightMm = rideHeightMm;
        this.createdAt = createdAt;
        this.carId = carId;
        this.engineerId = engineerId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVersionTag() {
        return versionTag;
    }

    public void setVersionTag(String versionTag) {
        this.versionTag = versionTag;
    }

    public String getTrackType() {
        return trackType;
    }

    public void setTrackType(String trackType) {
        this.trackType = trackType;
    }

    public TireCompound getTireCompound() {
        return tireCompound;
    }

    public void setTireCompound(TireCompound tireCompound) {
        this.tireCompound = tireCompound;
    }

    public double getFrontTirePressurePsi() {
        return frontTirePressurePsi;
    }

    public void setFrontTirePressurePsi(double frontTirePressurePsi) {
        this.frontTirePressurePsi = frontTirePressurePsi;
    }

    public double getRearTirePressurePsi() {
        return rearTirePressurePsi;
    }

    public void setRearTirePressurePsi(double rearTirePressurePsi) {
        this.rearTirePressurePsi = rearTirePressurePsi;
    }

    public double getFrontCamberDeg() {
        return frontCamberDeg;
    }

    public void setFrontCamberDeg(double frontCamberDeg) {
        this.frontCamberDeg = frontCamberDeg;
    }

    public double getRearCamberDeg() {
        return rearCamberDeg;
    }

    public void setRearCamberDeg(double rearCamberDeg) {
        this.rearCamberDeg = rearCamberDeg;
    }

    public double getFrontWingAngle() {
        return frontWingAngle;
    }

    public void setFrontWingAngle(double frontWingAngle) {
        this.frontWingAngle = frontWingAngle;
    }

    public double getRearWingAngle() {
        return rearWingAngle;
    }

    public void setRearWingAngle(double rearWingAngle) {
        this.rearWingAngle = rearWingAngle;
    }

    public double getRideHeightMm() {
        return rideHeightMm;
    }

    public void setRideHeightMm(double rideHeightMm) {
        this.rideHeightMm = rideHeightMm;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getCarId() {
        return carId;
    }

    public void setCarId(Long carId) {
        this.carId = carId;
    }

    public Long getEngineerId() {
        return engineerId;
    }

    public void setEngineerId(Long engineerId) {
        this.engineerId = engineerId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CarSetup that = (CarSetup) o;
        return Objects.equals(id, that.id) && Objects.equals(versionTag, that.versionTag) && Objects.equals(trackType, that.trackType) && Objects.equals(tireCompound, that.tireCompound) && frontTirePressurePsi == that.frontTirePressurePsi && rearTirePressurePsi == that.rearTirePressurePsi && frontCamberDeg == that.frontCamberDeg && rearCamberDeg == that.rearCamberDeg && frontWingAngle == that.frontWingAngle && rearWingAngle == that.rearWingAngle && rideHeightMm == that.rideHeightMm && Objects.equals(createdAt, that.createdAt) && Objects.equals(carId, that.carId) && Objects.equals(engineerId, that.engineerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, versionTag, trackType, tireCompound, frontTirePressurePsi, rearTirePressurePsi, frontCamberDeg, rearCamberDeg, frontWingAngle, rearWingAngle, rideHeightMm, createdAt, carId, engineerId);
    }

    @Override
    public String toString() {
        return "CarSetup{" +
                "id=" + id +
                ", versionTag=" + versionTag +
                ", trackType=" + trackType +
                ", tireCompound=" + tireCompound +
                ", frontTirePressurePsi=" + frontTirePressurePsi +
                ", rearTirePressurePsi=" + rearTirePressurePsi +
                ", frontCamberDeg=" + frontCamberDeg +
                ", rearCamberDeg=" + rearCamberDeg +
                ", frontWingAngle=" + frontWingAngle +
                ", rearWingAngle=" + rearWingAngle +
                ", rideHeightMm=" + rideHeightMm +
                ", createdAt=" + createdAt +
                ", carId=" + carId +
                ", engineerId=" + engineerId
                + '}';
    }
}
