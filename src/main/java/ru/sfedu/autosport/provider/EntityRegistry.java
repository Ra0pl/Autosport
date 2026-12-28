package ru.sfedu.autosport.provider;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.AdminStaff;
import ru.sfedu.autosport.model.team.Coach;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.MedicalStaff;
import ru.sfedu.autosport.model.team.Team;

/**
 * Registry of concrete domain entity classes addressable by name from the CLI and providers.
 */
public final class EntityRegistry {

    private static final Map<String, Class<?>> TYPES;

    static {
        Map<String, Class<?>> map = new LinkedHashMap<>();
        register(map, Team.class);
        register(map, Driver.class);
        register(map, Engineer.class);
        register(map, Mechanic.class);
        register(map, Coach.class);
        register(map, MedicalStaff.class);
        register(map, AdminStaff.class);
        register(map, FinancialTransaction.class);
        register(map, Supplier.class);
        register(map, SupplyOrder.class);
        register(map, LogisticsTransport.class);
        register(map, Car.class);
        register(map, CarSetup.class);
        register(map, MaintenanceRecord.class);
        register(map, TireSet.class);
        register(map, TireUsageRecord.class);
        register(map, Race.class);
        register(map, RaceEntry.class);
        TYPES = Collections.unmodifiableMap(map);
    }

    private EntityRegistry() {
    }

    private static void register(Map<String, Class<?>> map, Class<?> entityClass) {
        map.put(entityClass.getSimpleName().toLowerCase(Locale.ROOT), entityClass);
    }

    /**
     * Resolves an entity class by simple name, case-insensitive.
     *
     * @param entityName simple class name, for example {@code Team} or {@code CarSetup}
     * @return entity class
     * @throws ValidationException if the name is blank or unknown
     */
    public static Class<?> resolve(String entityName) {
        if (entityName == null || entityName.isBlank()) {
            throw new ValidationException("Entity name must not be blank. Available: " + availableNames());
        }
        Class<?> type = TYPES.get(entityName.trim().toLowerCase(Locale.ROOT));
        if (type == null) {
            throw new ValidationException("Unknown entity '" + entityName + "'. Available: " + availableNames());
        }
        return type;
    }

    /**
     * Returns all supported entity classes.
     *
     * @return immutable list of entity classes
     */
    public static List<Class<?>> allClasses() {
        return List.copyOf(TYPES.values());
    }

    /**
     * Returns supported entity names in registration order.
     *
     * @return immutable list of simple class names
     */
    public static List<String> availableNames() {
        return TYPES.values().stream()
                .map(Class::getSimpleName)
                .toList();
    }
}
