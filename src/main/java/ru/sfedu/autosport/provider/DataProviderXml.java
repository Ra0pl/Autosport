package ru.sfedu.autosport.provider;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.simpleframework.xml.Attribute;
import org.simpleframework.xml.ElementList;
import org.simpleframework.xml.Root;
import org.simpleframework.xml.Text;
import org.simpleframework.xml.core.Persister;

/**
 * XML implementation of {@link IDataProvider} backed by Simple XML.
 * Each entity is stored as a {@code <record>} containing {@code <field name="...">value</field>}
 * elements, where the field names match the entity properties.
 * Files are stored at {@code <data.dir>/xml/<EntitySimpleName>.xml}.
 * Empty fields are read as {@code null} values.
 *
 * @param <T> domain entity type managed by the provider
 */
public class DataProviderXml<T> extends AbstractFileDataProvider<T> {

    private final Persister persister = new Persister();

    /**
     * Creates an XML data provider for the entity class.
     *
     * @param entityClass   entity class
     * @param dataDirectory root data directory
     */
    public DataProviderXml(Class<T> entityClass, Path dataDirectory) {
        super(entityClass, DataProviderType.XML, dataDirectory);
    }

    @Override
    protected List<T> readRecords(Path file) throws Exception {
        XmlTable table;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            table = persister.read(XmlTable.class, reader);
        }
        List<T> records = new ArrayList<>();
        if (table == null || table.records == null) {
            return records;
        }
        for (XmlRecord xmlRecord : table.records) {
            Map<String, String> values = new LinkedHashMap<>();
            if (xmlRecord.fields != null) {
                for (XmlField field : xmlRecord.fields) {
                    if (field.name != null && !field.name.isBlank()) {
                        values.put(field.name.trim(), field.value);
                    }
                }
            }
            if (values.isEmpty() || values.values().stream().allMatch(value -> value == null || value.isEmpty())) {
                continue;
            }
            records.add(fromStringMap(values));
        }
        return records;
    }

    @Override
    protected void writeRecords(Path file, List<T> records) throws Exception {
        XmlTable table = new XmlTable();
        for (T record : records) {
            Map<String, Object> map = toMap(record);
            XmlRecord xmlRecord = new XmlRecord();
            for (String fieldName : getFieldNames()) {
                XmlField field = new XmlField();
                field.name = fieldName;
                field.value = valueToString(map.get(fieldName));
                xmlRecord.fields.add(field);
            }
            table.records.add(xmlRecord);
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            persister.write(table, writer);
        }
    }

    @Root(name = "records", strict = false)
    public static class XmlTable {

        @ElementList(name = "record", inline = true, entry = "record", required = false)
        public List<XmlRecord> records = new ArrayList<>();
    }

    @Root(name = "record", strict = false)
    public static class XmlRecord {

        @ElementList(name = "field", inline = true, entry = "field", required = false)
        public List<XmlField> fields = new ArrayList<>();
    }

    public static class XmlField {

        @Attribute(name = "name")
        public String name;

        @Text(required = false)
        public String value;
    }
}
