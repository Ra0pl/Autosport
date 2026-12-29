package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ru.sfedu.autosport.model.finance.FinancialTransaction;

/**
 * JDBC provider for {@link FinancialTransaction}; table {@code financial_transactions}.
 */
public class FinancialTransactionJdbcProvider extends GenericJdbcProvider<FinancialTransaction> {

    public FinancialTransactionJdbcProvider(Connection connection) {
        super(FinancialTransaction.class, "financial_transactions", connection);
    }

    /**
     * Returns financial transactions of the specified team.
     *
     * @param teamId team identifier
     * @return transactions
     * @throws SQLException if the query fails
     */
    public List<FinancialTransaction> findByTeamId(long teamId) throws SQLException {
        return findByCondition("team_id = ?", teamId);
    }
}
