package ru.sfedu.autosport.provider;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CSV implementation of {@link IDataProvider} backed by OpenCSV.
 * The first row contains field names; each following row contains one entity.
 * Files are stored at {@code <data.dir>/csv/<EntitySimpleName>.csv}.
 * Empty cells are read as {@code null} values.
 *
 * @param <T> domain entity type managed by the provider
 */
public class DataProviderCsv<T> extends AbstractFileDataProvider<T> {

    private static final char SEPARATOR = ',';
    private static final char QUOTE_CHARACTER = '"';

    /**
     * Creates a CSV data provider for the entity class.
     *
     * @param entityClass   entity class
     * @param dataDirectory root data directory
     */
    public DataProviderCsv(Class<T> entityClass, Path dataDirectory) {
        super(entityClass, DataProviderType.CSV, dataDirectory);
    }

    @Override
    protected List<T> readRecords(Path file) throws Exception {
        List<T> records = new ArrayList<>();
        CSVParser parser = new CSVParserBuilder()
                .withSeparator(SEPARATOR)
                .withQuoteChar(QUOTE_CHARACTER)
                .build();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                     .withCSVParser(parser)
                     .build()) {
            String[] header = csvReader.readNext();
            if (header == null) {
                return records;
            }
            String[] row;
            while ((row = csvReader.readNext()) != null) {
                Map<String, String> values = new LinkedHashMap<>();
                for (int i = 0; i < header.length; i++) {
                    String key = header[i] == null ? null : header[i].trim();
                    if (key == null || key.isEmpty()) {
                        continue;
                    }
                    String value = i < row.length ? row[i] : null;
                    values.put(key, value == null || value.isEmpty() ? null : value);
                }
                if (values.values().stream().allMatch(value -> value == null)) {
                    continue;
                }
                records.add(fromStringMap(values));
            }
        }
        return records;
    }

    @Override
    protected void writeRecords(Path file, List<T> records) throws Exception {
        List<String> fields = getFieldNames();
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             ICSVWriter csvWriter = new CSVWriterBuilder(writer)
                     .withSeparator(SEPARATOR)
                     .withQuoteChar(QUOTE_CHARACTER)
                     .withLineEnd("\n")
                     .build()) {
            csvWriter.writeNext(fields.toArray(String[]::new), false);
            for (T record : records) {
                Map<String, Object> map = toMap(record);
                String[] row = new String[fields.size()];
                for (int i = 0; i < fields.size(); i++) {
                    String value = valueToString(map.get(fields.get(i)));
                    row[i] = value == null ? "" : value;
                }
                csvWriter.writeNext(row, false);
            }
        }
    }
}
