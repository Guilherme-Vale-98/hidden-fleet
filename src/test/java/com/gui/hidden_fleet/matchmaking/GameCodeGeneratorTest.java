package com.gui.hidden_fleet.matchmaking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GameCodeGeneratorTest {

    private static final String ALLOWED = "ABCDEFGHJKMNPQRSTUVWXYZ23456789-";

    @Test
    void generatesCodesOnlyFromTheUnambiguousAlphabet() {
        GameCodeGenerator generator = new GameCodeGenerator();
        for (int i = 0; i < 1000; i++) {
            String code = generator.generate();
            for (char c : code.toCharArray()) {
                assertTrue(ALLOWED.indexOf(c) >= 0, "Unexpected character '" + c + "' in code " + code);
            }
        }
    }

    @Test
    void generatesTheExpectedGroupedShape() {
        String code = new GameCodeGenerator().generate();
        assertTrue(code.matches("[A-Z2-9]{4}-[A-Z2-9]{4}"), "Unexpected shape: " + code);
    }
}
