package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.ConsoleAppender;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.junit.jupiter.api.Test;

class LoggingConfigTest {

    @Test
    void loggerHasConsoleAndRollingFileAppenders() {
        new AutosportClient();
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();

        Appender console = configuration.getAppender("STDOUT");
        Appender file = configuration.getAppender("FILE");
        assertNotNull(console, "Console appender must be configured");
        assertNotNull(file, "File appender must be configured");
        assertInstanceOf(ConsoleAppender.class, console);
        assertInstanceOf(RollingFileAppender.class, file);
        assertEquals(Level.DEBUG, configuration.getLoggerConfig("ru.sfedu.autosport").getLevel());
    }

    @Test
    void messagesAreWrittenToLogFile() throws Exception {
        new AutosportClient();
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();
        RollingFileAppender appender = (RollingFileAppender) configuration.getAppender("FILE");
        assertNotNull(appender);

        String marker = "autosport-log-marker-" + UUID.randomUUID();
        LogManager.getLogger(LoggingConfigTest.class).info(marker);

        Path logFile = Path.of(appender.getFileName());
        assertTrue(Files.exists(logFile), "Log file must exist: " + logFile.toAbsolutePath());
        String content = Files.readString(logFile, StandardCharsets.UTF_8);
        assertTrue(content.contains(marker), "Log file must contain the emitted message");
    }
}
