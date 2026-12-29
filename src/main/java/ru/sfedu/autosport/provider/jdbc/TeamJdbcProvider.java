package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.team.Team;

/**
 * JDBC provider for {@link Team}; table {@code teams}.
 */
public class TeamJdbcProvider extends GenericJdbcProvider<Team> {

    public TeamJdbcProvider(Connection connection) {
        super(Team.class, "teams", connection);
    }

    /**
     * Finds teams by championship category.
     *
     * @param category championship category
     * @return matching teams
     * @throws SQLException if the query fails
     */
    public List<Team> findByChampionshipCategory(String category) throws SQLException {
        return findByCondition("championship_category = ?", category);
    }

    /**
     * Finds teams whose name contains the given fragment (case-insensitive).
     *
     * @param nameFragment name fragment
     * @return matching teams
     * @throws SQLException if the query fails
     */
    public List<Team> findByNameContaining(String nameFragment) throws SQLException {
        return findByCondition("LOWER(name) LIKE ?", "%" + nameFragment.toLowerCase() + "%");
    }

    /**
     * Returns the number of teams.
     *
     * @return team count
     * @throws SQLException if the query fails
     */
    public long count() throws SQLException {
        return getAllRecords().size();
    }
}
