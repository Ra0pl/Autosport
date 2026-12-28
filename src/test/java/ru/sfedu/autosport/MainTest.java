package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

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
}
