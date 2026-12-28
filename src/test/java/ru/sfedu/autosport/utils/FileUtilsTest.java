package ru.sfedu.autosport.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.AutosportClient;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * Positive and negative tests for error handling around file loading and content checks.
 */
class FileUtilsTest {

    @TempDir
    private Path tempDir;

    @Test
    void uploadsFileAndReadsLinesAndRecords() throws Exception {
        Path file = tempDir.resolve("data.csv");
        Files.writeString(file, "id,name\n1,Falcon\n\n2,Tornado\n", StandardCharsets.UTF_8);

        String content = FileUtils.uploadFile(file.toString());
        assertTrue(content.startsWith("id,name"));
        assertEquals(content, new AutosportClient().uploadFile(file.toString()));

        List<String> lines = FileUtils.readLines(file.toString());
        assertEquals(4, lines.size());
        assertEquals(3, FileUtils.countRecords(file.toString()));
        assertEquals("id,name", FileUtils.getLine(file.toString(), 1));
        assertEquals("2,Tornado", FileUtils.getLine(file.toString(), 4));
        assertTrue(FileUtils.exists(file.toString()));
        assertFalse(FileUtils.exists(tempDir.resolve("absent.csv").toString()));
    }

    @Test
    void rejectsMissingAndInvalidFiles() throws Exception {
        Path missing = tempDir.resolve("missing.txt");
        assertThrows(DataProviderException.class, () -> FileUtils.uploadFile(missing.toString()));
        assertThrows(DataProviderException.class, () -> FileUtils.readLines(missing.toString()));
        assertThrows(DataProviderException.class, () -> FileUtils.countRecords(missing.toString()));
        assertThrows(DataProviderException.class, () -> FileUtils.getLine(missing.toString(), 1));

        assertThrows(ValidationException.class, () -> FileUtils.uploadFile(null));
        assertThrows(ValidationException.class, () -> FileUtils.uploadFile("  "));
        assertThrows(DataProviderException.class, () -> FileUtils.uploadFile(tempDir.toString()));

        Path file = tempDir.resolve("sample.txt");
        Files.writeString(file, "one\ntwo\n", StandardCharsets.UTF_8);
        assertThrows(ValidationException.class, () -> FileUtils.getLine(file.toString(), 0));
        assertThrows(ValidationException.class, () -> FileUtils.getLine(file.toString(), -1));
        assertThrows(ValidationException.class, () -> FileUtils.getLine(file.toString(), 3));
    }

    @Test
    void clientUploadFileWrapsMissingFileError() {
        AutosportClient client = new AutosportClient();
        Path missing = tempDir.resolve("nowhere.txt");
        assertThrows(DataProviderException.class, () -> client.uploadFile(missing.toString()));
    }
}
