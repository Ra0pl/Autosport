package ru.sfedu.autosport.model.logistics;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity {@code LogisticsTransport} of the Autosport team management system.
 */
public class LogisticsTransport {

    private Long id;
    private TransportType transportType;
    private String departureLocation;
    private String destinationLocation;
    private LocalDate departureDate;
    private LocalDate arrivalDate;
    private String cargoDescription;
    private int passengersCount;
    private DeliveryStatus status;
    private Long teamId;
    private Long raceId;

    public LogisticsTransport() {
    }

    public LogisticsTransport(Long id, TransportType transportType, String departureLocation, String destinationLocation, LocalDate departureDate, LocalDate arrivalDate, String cargoDescription, int passengersCount, DeliveryStatus status, Long teamId, Long raceId) {
        this.id = id;
        this.transportType = transportType;
        this.departureLocation = departureLocation;
        this.destinationLocation = destinationLocation;
        this.departureDate = departureDate;
        this.arrivalDate = arrivalDate;
        this.cargoDescription = cargoDescription;
        this.passengersCount = passengersCount;
        this.status = status;
        this.teamId = teamId;
        this.raceId = raceId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TransportType getTransportType() {
        return transportType;
    }

    public void setTransportType(TransportType transportType) {
        this.transportType = transportType;
    }

    public String getDepartureLocation() {
        return departureLocation;
    }

    public void setDepartureLocation(String departureLocation) {
        this.departureLocation = departureLocation;
    }

    public String getDestinationLocation() {
        return destinationLocation;
    }

    public void setDestinationLocation(String destinationLocation) {
        this.destinationLocation = destinationLocation;
    }

    public LocalDate getDepartureDate() {
        return departureDate;
    }

    public void setDepartureDate(LocalDate departureDate) {
        this.departureDate = departureDate;
    }

    public LocalDate getArrivalDate() {
        return arrivalDate;
    }

    public void setArrivalDate(LocalDate arrivalDate) {
        this.arrivalDate = arrivalDate;
    }

    public String getCargoDescription() {
        return cargoDescription;
    }

    public void setCargoDescription(String cargoDescription) {
        this.cargoDescription = cargoDescription;
    }

    public int getPassengersCount() {
        return passengersCount;
    }

    public void setPassengersCount(int passengersCount) {
        this.passengersCount = passengersCount;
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

    public Long getRaceId() {
        return raceId;
    }

    public void setRaceId(Long raceId) {
        this.raceId = raceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        LogisticsTransport that = (LogisticsTransport) o;
        return Objects.equals(id, that.id) && Objects.equals(transportType, that.transportType) && Objects.equals(departureLocation, that.departureLocation) && Objects.equals(destinationLocation, that.destinationLocation) && Objects.equals(departureDate, that.departureDate) && Objects.equals(arrivalDate, that.arrivalDate) && Objects.equals(cargoDescription, that.cargoDescription) && passengersCount == that.passengersCount && Objects.equals(status, that.status) && Objects.equals(teamId, that.teamId) && Objects.equals(raceId, that.raceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, transportType, departureLocation, destinationLocation, departureDate, arrivalDate, cargoDescription, passengersCount, status, teamId, raceId);
    }

    @Override
    public String toString() {
        return "LogisticsTransport{" +
                "id=" + id +
                ", transportType=" + transportType +
                ", departureLocation=" + departureLocation +
                ", destinationLocation=" + destinationLocation +
                ", departureDate=" + departureDate +
                ", arrivalDate=" + arrivalDate +
                ", cargoDescription=" + cargoDescription +
                ", passengersCount=" + passengersCount +
                ", status=" + status +
                ", teamId=" + teamId +
                ", raceId=" + raceId
                + '}';
    }
}
