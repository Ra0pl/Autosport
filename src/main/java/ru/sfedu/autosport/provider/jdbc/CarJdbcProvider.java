package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.fleet.Car;

/**
 * JDBC provider for {@link Car}; table {@code cars}.
 */
public class CarJdbcProvider extends GenericJdbcProvider<Car> {

    public CarJdbcProvider(Connection connection) {
        super(Car.class, "cars", connection);
    }

    /**
     * Returns cars of the specified team.
     *
     * @param teamId team identifier
     * @return team cars
     * @throws SQLException if the query fails
     */
    public List<Car> findByTeamId(long teamId) throws SQLException {
        return findByCondition("team_id = ?", teamId);
    }

    /**
     * Finds a car by chassis number.
     *
     * @param chassisNumber chassis number
     * @return matching cars (normally zero or one)
     * @throws SQLException if the query fails
     */
    public List<Car> findByChassisNumber(String chassisNumber) throws SQLException {
        return findByCondition("chassis_number = ?", chassisNumber);
    }
}
