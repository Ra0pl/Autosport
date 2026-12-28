package ru.sfedu.autosport.model.team;

import java.util.Objects;

/**
 * Domain entity {@code Team} of the Autosport team management system.
 */
public class Team {

    private Long id;
    private String name;
    private String baseLocation;
    private int foundedYear;
    private String championshipCategory;
    private String baseCurrency;
    private double seasonBudgetLimit;
    private double currentBalance;

    public Team() {
    }

    public Team(Long id, String name, String baseLocation, int foundedYear, String championshipCategory, String baseCurrency, double seasonBudgetLimit, double currentBalance) {
        this.id = id;
        this.name = name;
        this.baseLocation = baseLocation;
        this.foundedYear = foundedYear;
        this.championshipCategory = championshipCategory;
        this.baseCurrency = baseCurrency;
        this.seasonBudgetLimit = seasonBudgetLimit;
        this.currentBalance = currentBalance;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBaseLocation() {
        return baseLocation;
    }

    public void setBaseLocation(String baseLocation) {
        this.baseLocation = baseLocation;
    }

    public int getFoundedYear() {
        return foundedYear;
    }

    public void setFoundedYear(int foundedYear) {
        this.foundedYear = foundedYear;
    }

    public String getChampionshipCategory() {
        return championshipCategory;
    }

    public void setChampionshipCategory(String championshipCategory) {
        this.championshipCategory = championshipCategory;
    }

    public String getBaseCurrency() {
        return baseCurrency;
    }

    public void setBaseCurrency(String baseCurrency) {
        this.baseCurrency = baseCurrency;
    }

    public double getSeasonBudgetLimit() {
        return seasonBudgetLimit;
    }

    public void setSeasonBudgetLimit(double seasonBudgetLimit) {
        this.seasonBudgetLimit = seasonBudgetLimit;
    }

    public double getCurrentBalance() {
        return currentBalance;
    }

    public void setCurrentBalance(double currentBalance) {
        this.currentBalance = currentBalance;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Team that = (Team) o;
        return Objects.equals(id, that.id) && Objects.equals(name, that.name) && Objects.equals(baseLocation, that.baseLocation) && foundedYear == that.foundedYear && Objects.equals(championshipCategory, that.championshipCategory) && Objects.equals(baseCurrency, that.baseCurrency) && seasonBudgetLimit == that.seasonBudgetLimit && currentBalance == that.currentBalance;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, baseLocation, foundedYear, championshipCategory, baseCurrency, seasonBudgetLimit, currentBalance);
    }

    @Override
    public String toString() {
        return "Team{" +
                "id=" + id +
                ", name=" + name +
                ", baseLocation=" + baseLocation +
                ", foundedYear=" + foundedYear +
                ", championshipCategory=" + championshipCategory +
                ", baseCurrency=" + baseCurrency +
                ", seasonBudgetLimit=" + seasonBudgetLimit +
                ", currentBalance=" + currentBalance
                + '}';
    }
}
