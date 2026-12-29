package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.racing.Race;

/**
 * JDBC provider for {@link Race}; table {@code races}.
 */
public class RaceJdbcProvider extends GenericJdbcProvider<Race> {

    public RaceJdbcProvider(Connection connection) {
        super(Race.class, "races", connection);
    }

    /**
     * Finds races by name fragment (case-insensitive).
     *
     * @param nameFragment name fragment
     * @return matching races
     * @throws SQLException if the query fails
     */
    public List<Race> findByNameContaining(String nameFragment) throws SQLException {
        return findByCondition("LOWER(name) LIKE ?", "%" + nameFragment.toLowerCase() + "%");
    }
}
