package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.logistics.SupplyOrder;

/**
 * JDBC provider for {@link SupplyOrder}; table {@code supply_orders}.
 */
public class SupplyOrderJdbcProvider extends GenericJdbcProvider<SupplyOrder> {

    public SupplyOrderJdbcProvider(Connection connection) {
        super(SupplyOrder.class, "supply_orders", connection);
    }

    /**
     * Returns supply orders of the specified team.
     *
     * @param teamId team identifier
     * @return supply orders
     * @throws SQLException if the query fails
     */
    public List<SupplyOrder> findByTeamId(long teamId) throws SQLException {
        return findByCondition("team_id = ?", teamId);
    }

    /**
     * Returns supply orders of the specified supplier.
     *
     * @param supplierId supplier identifier
     * @return supply orders
     * @throws SQLException if the query fails
     */
    public List<SupplyOrder> findBySupplierId(long supplierId) throws SQLException {
        return findByCondition("supplier_id = ?", supplierId);
    }
}
