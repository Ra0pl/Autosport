package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void helpAndConfigCommandsCompleteWithoutErrors() {
        assertDoesNotThrow(() -> Main.main(new String[]{"help"}));
        assertDoesNotThrow(() -> Main.main(new String[]{"config"}));
        assertDoesNotThrow(() -> Main.main(new String[]{"history"}));
        assertDoesNotThrow(() -> Main.main(new String[]{"unknown-command"}));
    }

    @Test
    void demoCommandRunsEndToEndScenario() {
        assertDoesNotThrow(() -> Main.main(new String[]{"demo"}));
    }

    @Test
    void interactiveMenuLoopShowsMenuAndExitsOnZero() {
        InputStream original = System.in;
        try {
            System.setIn(new ByteArrayInputStream("1\n0\n".getBytes(StandardCharsets.UTF_8)));
            assertDoesNotThrow(() -> Main.main(new String[0]));
        } finally {
            System.setIn(original);
        }
    }
}
