package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.TestBase;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.fleet.Car;

/**
 * Tests for {@link DataProviderFactory}.
 */
class DataProviderFactoryTest extends TestBase {

    @TempDir
    private Path tempDir;

    @Test
    void createsProviderForEachFormat() {
        IDataProvider<Car> csv = DataProviderFactory.create(DataProviderType.CSV, Car.class, tempDir);
        IDataProvider<Car> xml = DataProviderFactory.create(DataProviderType.XML, Car.class, tempDir);

        assertInstanceOf(DataProviderCsv.class, csv);
        assertInstanceOf(DataProviderXml.class, xml);
        assertEquals(tempDir.resolve("csv").resolve("Car.csv").toAbsolutePath().normalize(),
                csv.getDataSourcePath());
        assertEquals(tempDir.resolve("xml").resolve("Car.xml").toAbsolutePath().normalize(),
                xml.getDataSourcePath());
    }

    @Test
    void rejectsInvalidFactoryArguments() {
        assertThrows(ValidationException.class, () -> DataProviderFactory.create(null, Car.class, tempDir));
        assertThrows(ValidationException.class, () -> DataProviderFactory.create(DataProviderType.CSV, null, tempDir));
        assertThrows(ValidationException.class,
                () -> DataProviderFactory.create(DataProviderType.XML, Car.class, null));
        assertThrows(ValidationException.class,
                () -> new DataProviderCsv<>(BrokenEntity.class, tempDir));
        assertThrows(ValidationException.class,
                () -> new DataProviderXml<>(BrokenEntity.class, tempDir));
    }

    @Test
    void initializesDataSourcesForAllConcreteEntitiesInBothFormats() {
        for (Class<?> entityClass : concreteEntityClasses()) {
            for (DataProviderType type : DataProviderType.values()) {
                IDataProvider<?> provider = DataProviderFactory.create(type, entityClass, tempDir);
                provider.initDataSource();
                assertTrue(Files.isRegularFile(provider.getDataSourcePath()),
                        "Missing data source: " + provider.getDataSourcePath());
                assertTrue(provider.getAllRecords().isEmpty());
            }
        }
        assertEquals(concreteEntityClasses().size() * DataProviderType.values().length,
                tempDir.resolve("csv").toFile().listFiles().length
                        + tempDir.resolve("xml").toFile().listFiles().length);
    }

    @Test
    void rejectsUnsupportedEntityClass() {
        Path dataDir = tempDir.resolve("invalid");
        assertThrows(ValidationException.class, () -> new DataProviderCsv<>(BrokenEntity.class, dataDir));
        assertThrows(ValidationException.class, () -> new DataProviderXml<>(BrokenEntity.class, dataDir));
    }

    public static class BrokenEntity {

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
