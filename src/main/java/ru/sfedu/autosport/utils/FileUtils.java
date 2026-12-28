package ru.sfedu.autosport.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * File loading and content inspection helpers demonstrating error handling
 * (positive and negative scenarios are covered by unit tests).
 */
public final class FileUtils {

    private static final Logger log = LogManager.getLogger(FileUtils.class);

    private FileUtils() {
    }

    /**
     * Loads the entire content of a file as UTF-8 text.
     *
     * @param fileName path to the file
     * @return file content
     * @throws ValidationException if the file name is blank
     * @throws DataProviderException if the file does not exist, is not a regular file or cannot be read
     */
    public static String uploadFile(String fileName) {
        log.debug("uploadFile[0]: loading file={}", fileName);
        Path path = resolveFile(fileName);
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            log.info("uploadFile[1]: loaded {} characters from {}", content.length(), path);
            return content;
        } catch (IOException ex) {
            log.error("uploadFile[err]: failed to read {}: {}", path, ex.getMessage(), ex);
            throw new DataProviderException("Failed to read file " + path + ": " + ex.getMessage(), ex);
        } finally {
            log.debug("uploadFile[2]: finished loading file={}", path);
        }
    }

    /**
     * Loads file lines using the Stream API.
     *
     * @param fileName path to the file
     * @return immutable list of lines
     * @throws ValidationException if the file name is blank
     * @throws DataProviderException if the file is missing or cannot be read
     */
    public static List<String> readLines(String fileName) {
        log.debug("readLines[0]: reading lines from file={}", fileName);
        Path path = resolveFile(fileName);
        try (Stream<String> lines = Files.lines(path, StandardCharsets.UTF_8)) {
            List<String> result = lines.toList();
            log.debug("readLines[1]: read {} lines from {}", result.size(), path);
            return result;
        } catch (IOException ex) {
            log.error("readLines[err]: failed to read {}: {}", path, ex.getMessage(), ex);
            throw new DataProviderException("Failed to read file " + path + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Counts non-blank lines in a file.
     *
     * @param fileName path to the file
     * @return number of non-blank lines
     * @throws ValidationException if the file name is blank
     * @throws DataProviderException if the file is missing or cannot be read
     */
    public static long countRecords(String fileName) {
        log.debug("countRecords[0]: counting records in file={}", fileName);
        try {
            long count = readLines(fileName).stream()
                    .filter(line -> line != null && !line.isBlank())
                    .count();
            log.debug("countRecords[1]: file {} contains {} records", fileName, count);
            return count;
        } catch (ValidationException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("countRecords[err]: failed to count records in {}: {}", fileName, ex.getMessage(), ex);
            throw new DataProviderException("Failed to count records in " + fileName + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns a 1-based line from a file.
     *
     * @param fileName   path to the file
     * @param lineNumber line number starting from 1
     * @return line content
     * @throws ValidationException if the line number is invalid or out of range
     * @throws DataProviderException if the file is missing or cannot be read
     */
    public static String getLine(String fileName, int lineNumber) {
        log.debug("getLine[0]: reading line {} from file={}", lineNumber, fileName);
        if (lineNumber < 1) {
            throw new ValidationException("Line number must be greater than zero: " + lineNumber);
        }
        List<String> lines = readLines(fileName);
        if (lineNumber > lines.size()) {
            throw new ValidationException("Line " + lineNumber + " is out of range for " + fileName
                    + " (total lines: " + lines.size() + ")");
        }
        String line = lines.get(lineNumber - 1);
        log.debug("getLine[1]: line {} has {} characters", lineNumber, line.length());
        return line;
    }

    /**
     * Checks whether a file exists and is a regular file.
     *
     * @param fileName path to the file
     * @return {@code true} when the file exists
     * @throws ValidationException if the file name is blank
     */
    public static boolean exists(String fileName) {
        return Files.isRegularFile(resolvePath(fileName));
    }

    private static Path resolvePath(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new ValidationException("File name must not be blank");
        }
        try {
            return Path.of(fileName.trim()).toAbsolutePath().normalize();
        } catch (InvalidPathException ex) {
            throw new ValidationException("Invalid file path: " + fileName, ex);
        }
    }

    private static Path resolveFile(String fileName) {
        Path path = resolvePath(fileName);
        if (!Files.exists(path)) {
            log.error("resolveFile[err]: file not found: {}", path);
            throw new DataProviderException("File not found: " + path);
        }
        if (!Files.isRegularFile(path)) {
            log.error("resolveFile[err]: path is not a regular file: {}", path);
            throw new DataProviderException("Path is not a regular file: " + path);
        }
        return path;
    }
}
