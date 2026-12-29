package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.fleet.CarSetup;

/**
 * JDBC provider for {@link CarSetup}; table {@code car_setups}.
 */
public class CarSetupJdbcProvider extends GenericJdbcProvider<CarSetup> {

    public CarSetupJdbcProvider(Connection connection) {
        super(CarSetup.class, "car_setups", connection);
    }

    /**
     * Returns setup versions of a car ordered by identifier.
     *
     * @param carId car identifier
     * @return car setups
     * @throws SQLException if the query fails
     */
    public List<CarSetup> findByCarId(long carId) throws SQLException {
        return findByCondition("car_id = ?", carId);
    }
}
