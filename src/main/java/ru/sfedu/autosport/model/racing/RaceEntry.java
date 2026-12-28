package ru.sfedu.autosport.model.racing;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity {@code RaceEntry} of the Autosport team management system.
 */
public class RaceEntry {

    private Long id;
    private LocalDateTime registrationDate;
    private int gridPosition;
    private int finishPosition;
    private String bestLapTime;
    private int pitStopsCount;
    private int pointsEarned;
    private boolean isFinished;
    private String dnfReason;
    private Long raceId;
    private Long driverId;
    private Long carId;

    public RaceEntry() {
    }

    public RaceEntry(Long id, LocalDateTime registrationDate, int gridPosition, int finishPosition, String bestLapTime, int pitStopsCount, int pointsEarned, boolean isFinished, String dnfReason, Long raceId, Long driverId, Long carId) {
        this.id = id;
        this.registrationDate = registrationDate;
        this.gridPosition = gridPosition;
        this.finishPosition = finishPosition;
        this.bestLapTime = bestLapTime;
        this.pitStopsCount = pitStopsCount;
        this.pointsEarned = pointsEarned;
        this.isFinished = isFinished;
        this.dnfReason = dnfReason;
        this.raceId = raceId;
        this.driverId = driverId;
        this.carId = carId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    public int getGridPosition() {
        return gridPosition;
    }

    public void setGridPosition(int gridPosition) {
        this.gridPosition = gridPosition;
    }

    public int getFinishPosition() {
        return finishPosition;
    }

    public void setFinishPosition(int finishPosition) {
        this.finishPosition = finishPosition;
    }

    public String getBestLapTime() {
        return bestLapTime;
    }

    public void setBestLapTime(String bestLapTime) {
        this.bestLapTime = bestLapTime;
    }

    public int getPitStopsCount() {
        return pitStopsCount;
    }

    public void setPitStopsCount(int pitStopsCount) {
        this.pitStopsCount = pitStopsCount;
    }

    public int getPointsEarned() {
        return pointsEarned;
    }

    public void setPointsEarned(int pointsEarned) {
        this.pointsEarned = pointsEarned;
    }

    public boolean isFinished() {
        return isFinished;
    }

    public void setFinished(boolean isFinished) {
        this.isFinished = isFinished;
    }

    public String getDnfReason() {
        return dnfReason;
    }

    public void setDnfReason(String dnfReason) {
        this.dnfReason = dnfReason;
    }

    public Long getRaceId() {
        return raceId;
    }

    public void setRaceId(Long raceId) {
        this.raceId = raceId;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public Long getCarId() {
        return carId;
    }

    public void setCarId(Long carId) {
        this.carId = carId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RaceEntry that = (RaceEntry) o;
        return Objects.equals(id, that.id) && Objects.equals(registrationDate, that.registrationDate) && gridPosition == that.gridPosition && finishPosition == that.finishPosition && Objects.equals(bestLapTime, that.bestLapTime) && pitStopsCount == that.pitStopsCount && pointsEarned == that.pointsEarned && isFinished == that.isFinished && Objects.equals(dnfReason, that.dnfReason) && Objects.equals(raceId, that.raceId) && Objects.equals(driverId, that.driverId) && Objects.equals(carId, that.carId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, registrationDate, gridPosition, finishPosition, bestLapTime, pitStopsCount, pointsEarned, isFinished, dnfReason, raceId, driverId, carId);
    }

    @Override
    public String toString() {
        return "RaceEntry{" +
                "id=" + id +
                ", registrationDate=" + registrationDate +
                ", gridPosition=" + gridPosition +
                ", finishPosition=" + finishPosition +
                ", bestLapTime=" + bestLapTime +
                ", pitStopsCount=" + pitStopsCount +
                ", pointsEarned=" + pointsEarned +
                ", isFinished=" + isFinished +
                ", dnfReason=" + dnfReason +
                ", raceId=" + raceId +
                ", driverId=" + driverId +
                ", carId=" + carId
                + '}';
    }
}
