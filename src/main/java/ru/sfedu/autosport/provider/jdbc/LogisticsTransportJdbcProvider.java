package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;

/**
 * JDBC provider for {@link LogisticsTransport}; table {@code logistics_transports}.
 */
public class LogisticsTransportJdbcProvider extends GenericJdbcProvider<LogisticsTransport> {

    public LogisticsTransportJdbcProvider(Connection connection) {
        super(LogisticsTransport.class, "logistics_transports", connection);
    }

    /**
     * Returns transports of the specified team.
     *
     * @param teamId team identifier
     * @return transports
     * @throws SQLException if the query fails
     */
    public List<LogisticsTransport> findByTeamId(long teamId) throws SQLException {
        return findByCondition("team_id = ?", teamId);
    }

    /**
     * Returns transports of the specified race.
     *
     * @param raceId race identifier
     * @return transports
     * @throws SQLException if the query fails
     */
    public List<LogisticsTransport> findByRaceId(long raceId) throws SQLException {
        return findByCondition("race_id = ?", raceId);
    }
}
