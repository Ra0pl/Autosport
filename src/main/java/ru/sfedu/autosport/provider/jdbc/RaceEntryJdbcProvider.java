package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.racing.RaceEntry;

/**
 * JDBC provider for {@link RaceEntry}; table {@code race_entries}.
 */
public class RaceEntryJdbcProvider extends GenericJdbcProvider<RaceEntry> {

    public RaceEntryJdbcProvider(Connection connection) {
        super(RaceEntry.class, "race_entries", connection);
    }

    /**
     * Returns entries of the specified race.
     *
     * @param raceId race identifier
     * @return race entries
     * @throws SQLException if the query fails
     */
    public List<RaceEntry> findByRaceId(long raceId) throws SQLException {
        return findByCondition("race_id = ?", raceId);
    }

    /**
     * Returns entries of the specified driver.
     *
     * @param driverId driver identifier
     * @return race entries
     * @throws SQLException if the query fails
     */
    public List<RaceEntry> findByDriverId(long driverId) throws SQLException {
        return findByCondition("driver_id = ?", driverId);
    }
}
