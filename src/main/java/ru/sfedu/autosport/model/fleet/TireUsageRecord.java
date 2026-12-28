package ru.sfedu.autosport.model.fleet;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code TireUsageRecord} of the Autosport team management system.
 */
public class TireUsageRecord {

    private Long id;
    private SessionType sessionType;
    private LocalDate usageDate;
    private int stintOrder;
    private int lapsCompleted;
    private double distanceKm;
    private double wearBeforePercent;
    private double wearAfterPercent;
    private int heatCyclesAdded;
    private double avgTrackTempC;
    private Long tireSetId;
    private Long raceEntryId;

    public TireUsageRecord() {
    }

    public TireUsageRecord(Long id, SessionType sessionType, LocalDate usageDate, int stintOrder, int lapsCompleted, double distanceKm, double wearBeforePercent, double wearAfterPercent, int heatCyclesAdded, double avgTrackTempC, Long tireSetId, Long raceEntryId) {
        this.id = id;
        this.sessionType = sessionType;
        this.usageDate = usageDate;
        this.stintOrder = stintOrder;
        this.lapsCompleted = lapsCompleted;
        this.distanceKm = distanceKm;
        this.wearBeforePercent = wearBeforePercent;
        this.wearAfterPercent = wearAfterPercent;
        this.heatCyclesAdded = heatCyclesAdded;
        this.avgTrackTempC = avgTrackTempC;
        this.tireSetId = tireSetId;
        this.raceEntryId = raceEntryId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public void setUsageDate(LocalDate usageDate) {
        this.usageDate = usageDate;
    }

    public int getStintOrder() {
        return stintOrder;
    }

    public void setStintOrder(int stintOrder) {
        this.stintOrder = stintOrder;
    }

    public int getLapsCompleted() {
        return lapsCompleted;
    }

    public void setLapsCompleted(int lapsCompleted) {
        this.lapsCompleted = lapsCompleted;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public double getWearBeforePercent() {
        return wearBeforePercent;
    }

    public void setWearBeforePercent(double wearBeforePercent) {
        this.wearBeforePercent = wearBeforePercent;
    }

    public double getWearAfterPercent() {
        return wearAfterPercent;
    }

    public void setWearAfterPercent(double wearAfterPercent) {
        this.wearAfterPercent = wearAfterPercent;
    }

    public int getHeatCyclesAdded() {
        return heatCyclesAdded;
    }

    public void setHeatCyclesAdded(int heatCyclesAdded) {
        this.heatCyclesAdded = heatCyclesAdded;
    }

    public double getAvgTrackTempC() {
        return avgTrackTempC;
    }

    public void setAvgTrackTempC(double avgTrackTempC) {
        this.avgTrackTempC = avgTrackTempC;
    }

    public Long getTireSetId() {
        return tireSetId;
    }

    public void setTireSetId(Long tireSetId) {
        this.tireSetId = tireSetId;
    }

    public Long getRaceEntryId() {
        return raceEntryId;
    }

    public void setRaceEntryId(Long raceEntryId) {
        this.raceEntryId = raceEntryId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TireUsageRecord that = (TireUsageRecord) o;
        return Objects.equals(id, that.id) && Objects.equals(sessionType, that.sessionType) && Objects.equals(usageDate, that.usageDate) && stintOrder == that.stintOrder && lapsCompleted == that.lapsCompleted && distanceKm == that.distanceKm && wearBeforePercent == that.wearBeforePercent && wearAfterPercent == that.wearAfterPercent && heatCyclesAdded == that.heatCyclesAdded && avgTrackTempC == that.avgTrackTempC && Objects.equals(tireSetId, that.tireSetId) && Objects.equals(raceEntryId, that.raceEntryId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sessionType, usageDate, stintOrder, lapsCompleted, distanceKm, wearBeforePercent, wearAfterPercent, heatCyclesAdded, avgTrackTempC, tireSetId, raceEntryId);
    }

    @Override
    public String toString() {
        return "TireUsageRecord{" +
                "id=" + id +
                ", sessionType=" + sessionType +
                ", usageDate=" + usageDate +
                ", stintOrder=" + stintOrder +
                ", lapsCompleted=" + lapsCompleted +
                ", distanceKm=" + distanceKm +
                ", wearBeforePercent=" + wearBeforePercent +
                ", wearAfterPercent=" + wearAfterPercent +
                ", heatCyclesAdded=" + heatCyclesAdded +
                ", avgTrackTempC=" + avgTrackTempC +
                ", tireSetId=" + tireSetId +
                ", raceEntryId=" + raceEntryId
                + '}';
    }
}
