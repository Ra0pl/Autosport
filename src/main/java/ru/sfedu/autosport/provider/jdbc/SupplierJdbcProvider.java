package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.logistics.Supplier;

/**
 * JDBC provider for {@link Supplier}; table {@code suppliers}.
 */
public class SupplierJdbcProvider extends GenericJdbcProvider<Supplier> {

    public SupplierJdbcProvider(Connection connection) {
        super(Supplier.class, "suppliers", connection);
    }

    /**
     * Finds suppliers by company name fragment (case-insensitive).
     *
     * @param nameFragment name fragment
     * @return matching suppliers
     * @throws SQLException if the query fails
     */
    public List<Supplier> findByCompanyNameContaining(String nameFragment) throws SQLException {
        return findByCondition("LOWER(company_name) LIKE ?", "%" + nameFragment.toLowerCase() + "%");
    }
}
