package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;

/**
 * JDBC provider for {@link TireUsageRecord}; table {@code tire_usage_records}.
 */
public class TireUsageRecordJdbcProvider extends GenericJdbcProvider<TireUsageRecord> {

    public TireUsageRecordJdbcProvider(Connection connection) {
        super(TireUsageRecord.class, "tire_usage_records", connection);
    }

    /**
     * Returns usage records of a tire set.
     *
     * @param tireSetId tire set identifier
     * @return tire usage records
     * @throws SQLException if the query fails
     */
    public List<TireUsageRecord> findByTireSetId(long tireSetId) throws SQLException {
        return findByCondition("tire_set_id = ?", tireSetId);
    }
}
