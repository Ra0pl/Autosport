package ru.sfedu.autosport.model.racing;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code Race} of the Autosport team management system.
 */
public class Race {

    private Long id;
    private String championshipName;
    private int roundNumber;
    private String name;
    private String country;
    private String trackLocation;
    private double trackLengthKm;
    private int lapsCount;
    private LocalDate raceDate;
    private double trackTempC;
    private int mandatoryPitStops;

    public Race() {
    }

    public Race(Long id, String championshipName, int roundNumber, String name, String country, String trackLocation, double trackLengthKm, int lapsCount, LocalDate raceDate, double trackTempC, int mandatoryPitStops) {
        this.id = id;
        this.championshipName = championshipName;
        this.roundNumber = roundNumber;
        this.name = name;
        this.country = country;
        this.trackLocation = trackLocation;
        this.trackLengthKm = trackLengthKm;
        this.lapsCount = lapsCount;
        this.raceDate = raceDate;
        this.trackTempC = trackTempC;
        this.mandatoryPitStops = mandatoryPitStops;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChampionshipName() {
        return championshipName;
    }

    public void setChampionshipName(String championshipName) {
        this.championshipName = championshipName;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(int roundNumber) {
        this.roundNumber = roundNumber;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getTrackLocation() {
        return trackLocation;
    }

    public void setTrackLocation(String trackLocation) {
        this.trackLocation = trackLocation;
    }

    public double getTrackLengthKm() {
        return trackLengthKm;
    }

    public void setTrackLengthKm(double trackLengthKm) {
        this.trackLengthKm = trackLengthKm;
    }

    public int getLapsCount() {
        return lapsCount;
    }

    public void setLapsCount(int lapsCount) {
        this.lapsCount = lapsCount;
    }

    public LocalDate getRaceDate() {
        return raceDate;
    }

    public void setRaceDate(LocalDate raceDate) {
        this.raceDate = raceDate;
    }

    public double getTrackTempC() {
        return trackTempC;
    }

    public void setTrackTempC(double trackTempC) {
        this.trackTempC = trackTempC;
    }

    public int getMandatoryPitStops() {
        return mandatoryPitStops;
    }

    public void setMandatoryPitStops(int mandatoryPitStops) {
        this.mandatoryPitStops = mandatoryPitStops;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Race that = (Race) o;
        return Objects.equals(id, that.id) && Objects.equals(championshipName, that.championshipName) && roundNumber == that.roundNumber && Objects.equals(name, that.name) && Objects.equals(country, that.country) && Objects.equals(trackLocation, that.trackLocation) && trackLengthKm == that.trackLengthKm && lapsCount == that.lapsCount && Objects.equals(raceDate, that.raceDate) && trackTempC == that.trackTempC && mandatoryPitStops == that.mandatoryPitStops;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, championshipName, roundNumber, name, country, trackLocation, trackLengthKm, lapsCount, raceDate, trackTempC, mandatoryPitStops);
    }

    @Override
    public String toString() {
        return "Race{" +
                "id=" + id +
                ", championshipName=" + championshipName +
                ", roundNumber=" + roundNumber +
                ", name=" + name +
                ", country=" + country +
                ", trackLocation=" + trackLocation +
                ", trackLengthKm=" + trackLengthKm +
                ", lapsCount=" + lapsCount +
                ", raceDate=" + raceDate +
                ", trackTempC=" + trackTempC +
                ", mandatoryPitStops=" + mandatoryPitStops
                + '}';
    }
}
