package ru.sfedu.autosport.provider;

/**
 * Supported file data source formats.
 */
public enum DataProviderType {

    /** Comma-separated values file handled with OpenCSV. */
    CSV("csv", "csv"),

    /** XML file handled with Simple XML. */
    XML("xml", "xml");

    private final String folderName;
    private final String extension;

    DataProviderType(String folderName, String extension) {
        this.folderName = folderName;
        this.extension = extension;
    }

    /**
     * Returns the subdirectory name under the common data directory.
     *
     * @return folder name, for example {@code csv}
     */
    public String getFolderName() {
        return folderName;
    }

    /**
     * Returns the file extension without a leading dot.
     *
     * @return file extension, for example {@code csv}
     */
    public String getExtension() {
        return extension;
    }
}
