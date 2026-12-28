package ru.sfedu.autosport.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Reads key/value environment parameters from a configuration source.
 */
public interface ConfigReader {

    /**
     * Returns the format supported by this reader.
     *
     * @return configuration format
     */
    ConfigFormat getFormat();

    /**
     * Reads configuration entries from a stream. The caller owns the stream.
     *
     * @param inputStream configuration content
     * @return ordered map of configuration keys and values
     * @throws IOException if reading fails
     */
    Map<String, String> read(InputStream inputStream) throws IOException;

    /**
     * Reads configuration entries from a file.
     *
     * @param path path to configuration file
     * @return ordered map of configuration keys and values
     * @throws IOException if reading fails
     */
    default Map<String, String> read(Path path) throws IOException {
        try (InputStream inputStream = Files.newInputStream(path)) {
            return read(inputStream);
        }
    }
}
