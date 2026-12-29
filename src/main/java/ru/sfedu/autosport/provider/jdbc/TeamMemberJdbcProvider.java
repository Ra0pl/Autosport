package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ru.sfedu.autosport.exception.DatabaseIntegrityException;
import ru.sfedu.autosport.model.team.AdminStaff;
import ru.sfedu.autosport.model.team.Coach;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.MedicalStaff;
import ru.sfedu.autosport.model.team.TeamMember;

/**
 * JDBC provider for all {@link TeamMember} subtypes stored in the single table
 * {@code team_members} with the {@code member_type} discriminator column.
 */
public class TeamMemberJdbcProvider extends GenericJdbcProvider<TeamMember> {

    public TeamMemberJdbcProvider(Connection connection) {
        super(TeamMember.class, "team_members", connection,
                TeamMember.class, AdminStaff.class, Coach.class, Driver.class,
                Engineer.class, Mechanic.class, MedicalStaff.class);
    }

    @Override
    protected List<String> extraColumns() {
        return List.of("member_type");
    }

    @Override
    protected void putExtraValues(Map<String, Object> values, TeamMember record) {
        values.put("member_type", record.getClass().getSimpleName().toUpperCase(Locale.ROOT));
    }

    @Override
    protected TeamMember newEntity(ResultSet rs) throws SQLException {
        String type = rs.getString("member_type");
        if (type == null || type.isBlank()) {
            throw new DatabaseIntegrityException("team_members row has empty member_type");
        }
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "ADMINSTAFF" -> new AdminStaff();
            case "COACH" -> new Coach();
            case "DRIVER" -> new Driver();
            case "ENGINEER" -> new Engineer();
            case "MECHANIC" -> new Mechanic();
            case "MEDICALSTAFF" -> new MedicalStaff();
            default -> throw new DatabaseIntegrityException("Unknown team member type: " + type);
        };
    }

    /**
     * Returns all members of a team.
     *
     * @param teamId team identifier
     * @return team members
     * @throws SQLException if the query fails
     */
    public List<TeamMember> findByTeamId(long teamId) throws SQLException {
        return findByCondition("team_id = ?", teamId);
    }

    /**
     * Returns members of a concrete subtype.
     *
     * @param memberClass entity class, for example {@code Driver.class}
     * @return matching members
     * @throws SQLException if the query fails
     */
    public List<TeamMember> findByType(Class<? extends TeamMember> memberClass) throws SQLException {
        return findByCondition("member_type = ?", memberClass.getSimpleName().toUpperCase(Locale.ROOT));
    }
}
