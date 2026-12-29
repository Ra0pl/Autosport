package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;

/**
 * JDBC provider for {@link MaintenanceRecord}; table {@code maintenance_records}.
 */
public class MaintenanceRecordJdbcProvider extends GenericJdbcProvider<MaintenanceRecord> {

    public MaintenanceRecordJdbcProvider(Connection connection) {
        super(MaintenanceRecord.class, "maintenance_records", connection);
    }

    /**
     * Returns maintenance records for the given car.
     *
     * @param carId car identifier
     * @return maintenance records
     * @throws SQLException if the query fails
     */
    public List<MaintenanceRecord> findByCarId(long carId) throws SQLException {
        return findByCondition("car_id = ?", carId);
    }
}
