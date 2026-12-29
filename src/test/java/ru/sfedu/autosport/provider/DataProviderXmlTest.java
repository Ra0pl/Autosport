package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.team.Team;

/**
 * XML-specific tests for {@link DataProviderXml}.
 */
@Tag("crud")
class DataProviderXmlTest extends AbstractFileDataProviderTest {

    @Override
    protected <T> IDataProvider<T> createProvider(Class<T> entityClass, Path dataDirectory) {
        return new DataProviderXml<>(entityClass, dataDirectory);
    }

    @Override
    protected DataProviderType expectedType() {
        return DataProviderType.XML;
    }

    @Override
    protected String corruptedContent() {
        return "<records><record><field name=\"id\">1</field>";
    }

    @Test
    void writesEscapedXmlAndReadsSpecialCharactersBack() throws Exception {
        DataProviderXml<ru.sfedu.autosport.model.fleet.CarSetup> provider =
                new DataProviderXml<>(ru.sfedu.autosport.model.fleet.CarSetup.class, tempDir);
        provider.saveRecord(createCarSetup());

        String content = Files.readString(provider.getDataSourcePath(), StandardCharsets.UTF_8);
        assertTrue(content.startsWith("<records>"));
        assertTrue(content.contains("&amp;"));
        assertTrue(content.contains("&lt;low downforce&gt;"));
        assertTrue(content.contains("&quot;high speed&quot;"));

        var restored = provider.getRecordById(1L).orElseThrow();
        assertEquals(createCarSetup().getTrackType(), restored.getTrackType());
        assertEquals(createCarSetup().getCreatedAt(), restored.getCreatedAt());
    }

    @Test
    void emptyRecordsRootIsReadAsEmptyList() throws Exception {
        DataProviderXml<Team> provider = new DataProviderXml<>(Team.class, tempDir);
        Files.createDirectories(provider.getDataSourcePath().getParent());
        Files.writeString(provider.getDataSourcePath(), "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<records/>",
                StandardCharsets.UTF_8);

        assertTrue(provider.getAllRecords().isEmpty());
        assertTrue(Files.size(provider.getDataSourcePath()) > 0);
    }

    @Test
    void deleteAllWritesEmptyRoot() throws Exception {
        DataProviderXml<Team> provider = new DataProviderXml<>(Team.class, tempDir);
        provider.saveRecord(createTeam());
        assertFalse(provider.getAllRecords().isEmpty());

        provider.deleteAll();

        assertTrue(provider.getAllRecords().isEmpty());
        String content = Files.readString(provider.getDataSourcePath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("<records"));
    }

    @Test
    void rejectsNullEntityClassAndNullDataDirectory() {
        assertThrows(ValidationException.class, () -> new DataProviderXml<>(null, tempDir));
        assertThrows(ValidationException.class, () -> new DataProviderXml<>(Team.class, null));
    }
}
