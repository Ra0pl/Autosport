package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.team.Team;

/**
 * CSV-specific tests for {@link DataProviderCsv}.
 */
@Tag("crud")
class DataProviderCsvTest extends AbstractFileDataProviderTest {

    @Override
    protected <T> IDataProvider<T> createProvider(Class<T> entityClass, Path dataDirectory) {
        return new DataProviderCsv<>(entityClass, dataDirectory);
    }

    @Override
    protected DataProviderType expectedType() {
        return DataProviderType.CSV;
    }

    @Override
    protected String corruptedContent() {
        return "id,chassisNumber,horsePower\n1,AUT-BAD,invalid-number\n";
    }

    @Test
    void writesHeaderAndQuotesSpecialCharacters() throws Exception {
        DataProviderCsv<FinancialTransaction> provider =
                new DataProviderCsv<>(FinancialTransaction.class, tempDir);
        provider.saveRecord(createFinancialTransaction());

        String content = Files.readString(provider.getDataSourcePath(), StandardCharsets.UTF_8);
        String header = content.substring(0, content.indexOf('\n'));
        assertEquals(String.join(",", provider.getFieldNames()), header);
        assertTrue(content.contains("\"Brake pads, \"\"front\"\" & <rear>; note"));
        assertTrue(content.endsWith("\n"));

        FinancialTransaction restored = provider.getRecordById(1L).orElseThrow();
        assertEquals(createFinancialTransaction().getDescription(), restored.getDescription());
    }

    @Test
    void initializesEmptyExistingFileBeforeSaving() throws Exception {
        DataProviderCsv<Team> provider = new DataProviderCsv<>(Team.class, tempDir);
        Files.createDirectories(provider.getDataSourcePath().getParent());
        Files.createFile(provider.getDataSourcePath());

        provider.saveRecord(createTeam());

        assertEquals(1, provider.getAllRecords().size());
        String content = Files.readString(provider.getDataSourcePath(), StandardCharsets.UTF_8);
        assertTrue(content.startsWith("id,name,baseLocation,"));
    }

    @Test
    void rejectsNullEntityClassAndNullDataDirectory() {
        assertThrows(ValidationException.class, () -> new DataProviderCsv<>(null, tempDir));
        assertThrows(ValidationException.class, () -> new DataProviderCsv<>(Team.class, null));
    }

    @Test
    void throwsDataProviderExceptionWhenDirectoryPathIsNotWritable() throws Exception {
        Path blocker = tempDir.resolve("blocked");
        Files.writeString(blocker, "not a directory");
        DataProviderCsv<Team> provider = new DataProviderCsv<>(Team.class, blocker);

        assertThrows(DataProviderException.class, () -> provider.saveRecord(createTeam()));
    }
}
