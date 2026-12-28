package ru.sfedu.autosport.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.TireCompound;
import ru.sfedu.autosport.model.team.Team;

class JsonUtilsTest {

    @Test
    void objectToMapAndMapToObjectRoundTripPreservesFields() {
        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setId(7L);
        transaction.setTransactionDate(LocalDate.of(2026, 3, 15));
        transaction.setType(TransactionType.INCOME);
        transaction.setCategory(FinanceCategory.SPONSORSHIP);
        transaction.setAmount(123456.75);
        transaction.setCurrency("RUB");
        transaction.setInvoiceNumber("INV-42");
        transaction.setDescription("Season sponsor payment");
        transaction.setTeamId(3L);

        Map<String, Object> map = JsonUtils.objectToMap(transaction);

        assertEquals(7, ((Number) map.get("id")).intValue());
        assertEquals("2026-03-15", map.get("transactionDate"));
        assertEquals("INCOME", map.get("type"));
        assertEquals("SPONSORSHIP", map.get("category"));
        assertEquals("RUB", map.get("currency"));

        FinancialTransaction restored = JsonUtils.mapToObject(map, FinancialTransaction.class);
        assertEquals(transaction, restored);
        assertEquals(LocalDate.of(2026, 3, 15), restored.getTransactionDate());
        assertEquals(TransactionType.INCOME, restored.getType());
        assertEquals(FinanceCategory.SPONSORSHIP, restored.getCategory());
    }

    @Test
    void jsonToObjectAndArrayConversionSupportJavaTimeAndEnums() {
        CarSetup setup = new CarSetup();
        setup.setId(11L);
        setup.setVersionTag("monza-low-downforce");
        setup.setTrackType("Low downforce");
        setup.setTireCompound(TireCompound.SOFT);
        setup.setFrontTirePressurePsi(22.5);
        setup.setRearWingAngle(17.0);
        setup.setRideHeightMm(70.0);
        setup.setCreatedAt(LocalDateTime.of(2026, 5, 1, 12, 30, 15));

        String json = JsonUtils.objectToJson(setup);
        assertTrue(json.contains("2026-05-01T12:30:15"));
        assertTrue(json.contains("\"tireCompound\":\"SOFT\""));

        CarSetup fromJson = JsonUtils.jsonToObject(json, CarSetup.class);
        assertEquals(setup.getCreatedAt(), fromJson.getCreatedAt());
        assertEquals(TireCompound.SOFT, fromJson.getTireCompound());

        Team first = new Team(1L, "Alpha Racing", "Rostov", 2010, "Touring", "RUB", 100.0, 10.0);
        Team second = new Team(2L, "Bravo Racing", "Kazan", 2015, "Touring", "RUB", 200.0, 20.0);
        List<Map<String, Object>> maps = List.of(JsonUtils.objectToMap(first), JsonUtils.objectToMap(second));

        List<Team> restored = JsonUtils.jsonArrayToObjectList(maps, Team.class);
        assertEquals(List.of(first, second), restored);
        assertInstanceOf(Team.class, restored.get(0));
    }

    @Test
    void conversionRejectsInvalidArguments() {
        assertThrows(ValidationException.class, () -> JsonUtils.objectToMap(null));
        assertThrows(ValidationException.class, () -> JsonUtils.objectToJson(null));
        assertThrows(ValidationException.class, () -> JsonUtils.mapToObject(null, Team.class));
        assertThrows(ValidationException.class, () -> JsonUtils.mapToObject(Map.of(), null));
        assertThrows(ValidationException.class, () -> JsonUtils.jsonToObject("  ", Team.class));
        assertThrows(ValidationException.class, () -> JsonUtils.jsonArrayToObjectList(null, Team.class));
        assertThrows(ValidationException.class, () -> JsonUtils.jsonArrayToObjectList(List.of(), null));
    }
}
