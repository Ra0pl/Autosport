package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.fleet.TireSet;

/**
 * JDBC provider for {@link TireSet}; table {@code tire_sets}.
 */
public class TireSetJdbcProvider extends GenericJdbcProvider<TireSet> {

    public TireSetJdbcProvider(Connection connection) {
        super(TireSet.class, "tire_sets", connection);
    }

    /**
     * Returns tire sets assigned to the given car.
     *
     * @param carId car identifier
     * @return tire sets
     * @throws SQLException if the query fails
     */
    public List<TireSet> findByCarId(long carId) throws SQLException {
        return findByCondition("car_id = ?", carId);
    }

    /**
     * Finds tire sets by supply order.
     *
     * @param supplyOrderId supply order identifier
     * @return tire sets
     * @throws SQLException if the query fails
     */
    public List<TireSet> findBySupplyOrderId(long supplyOrderId) throws SQLException {
        return findByCondition("supply_order_id = ?", supplyOrderId);
    }
}
