package ru.sfedu.autosport.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Utility that reads environment parameters from an XML file without external XML libraries.
 * The expected format is:
 * <pre>{@code
 * <configuration>
 *     <property name="app.currency">RUB</property>
 * </configuration>
 * }</pre>
 */
public class XmlConfigReader implements ConfigReader {

    private static final Logger log = LogManager.getLogger(XmlConfigReader.class);

    @Override
    public ConfigFormat getFormat() {
        return ConfigFormat.XML;
    }

    /**
     * Reads XML properties from a stream.
     *
     * @param inputStream XML content
     * @return ordered key/value map
     * @throws IOException if reading fails
     */
    @Override
    public Map<String, String> read(InputStream inputStream) throws IOException {
        log.debug("read[0]: reading XML configuration");
        try {
            if (inputStream == null) {
                throw new ConfigurationException("XML input stream must not be null");
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            factory.setXIncludeAware(false);
            Document document = factory.newDocumentBuilder().parse(inputStream);
            Element root = document.getDocumentElement();
            if (root == null) {
                throw new ConfigurationException("XML configuration has no root element");
            }
            Map<String, String> result = new LinkedHashMap<>();
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element element = (Element) node;
                if (!"property".equals(element.getTagName())) {
                    throw new ConfigurationException("Unexpected XML element: " + element.getTagName());
                }
                String key = element.getAttribute("name").trim();
                if (key.isEmpty()) {
                    throw new ConfigurationException("XML property has no name attribute");
                }
                result.put(key, element.getTextContent().trim());
            }
            log.debug("read[1]: loaded {} XML properties", result.size());
            return result;
        } catch (ConfigurationException ex) {
            log.error("read[2]: {}", ex.getMessage(), ex);
            throw ex;
        } catch (ParserConfigurationException | SAXException ex) {
            log.error("read[3]: failed to parse XML configuration: {}", ex.getMessage(), ex);
            throw new ConfigurationException("Failed to parse XML configuration", ex);
        }
    }
}
